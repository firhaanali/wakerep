package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.PoseLandmark
import kotlin.math.cos
import kotlin.math.sin

/** Synthetic squat frames: legs built from knee angles, body scaled to a fraction of the image. */
object PoseFixtures {

    const val IMAGE_HEIGHT = 640

    fun squatFrame(
        kneeDeg: Float,
        leftKneeDeg: Float = kneeDeg,
        bodyFraction: Float = 0.8f,
        imageHeight: Int = IMAGE_HEIGHT,
        likelihood: Float = 0.95f,
    ): PoseFrame {
        // Standing: shank L + thigh L + torso 1.2L = 3.2L = bodyFraction × imageHeight.
        val l = bodyFraction * imageHeight / 3.2f
        val ankleY = imageHeight * 0.95f
        val centre = 240f
        val landmarks = mutableListOf<PoseLandmark>()
        for ((left, angle) in listOf(true to leftKneeDeg, false to kneeDeg)) {
            val x = if (left) centre - 40f else centre + 40f
            val rad = Math.toRadians(angle.toDouble())
            val kneeY = ankleY - l
            val hipX = x + (l * sin(rad)).toFloat()
            val hipY = kneeY + (l * cos(rad)).toFloat()
            fun lm(joint: Joint, px: Float, py: Float) = PoseLandmark(joint, px, py, likelihood)
            landmarks += lm(if (left) Joint.LEFT_ANKLE else Joint.RIGHT_ANKLE, x, ankleY)
            landmarks += lm(if (left) Joint.LEFT_KNEE else Joint.RIGHT_KNEE, x, kneeY)
            landmarks += lm(if (left) Joint.LEFT_HIP else Joint.RIGHT_HIP, hipX, hipY)
            landmarks += lm(if (left) Joint.LEFT_SHOULDER else Joint.RIGHT_SHOULDER, hipX, hipY - 1.2f * l)
        }
        return landmarks.associateBy { it.joint }
    }

    /**
     * Seated side view, close to the camera: thighs horizontal on the seat, shanks at
     * [kneeDeg] from the thigh (90° = feet on the floor, 180° = legs kicked straight out).
     * Large enough (shoulder-to-ankle ≥ 50 % of the image) to pass the body-size gate.
     */
    fun sittingFrame(kneeDeg: Float, imageHeight: Int = IMAGE_HEIGHT): PoseFrame {
        val l = 0.45f * imageHeight
        val hipY = imageHeight * 0.4f
        val rad = Math.toRadians(kneeDeg.toDouble())
        val landmarks = mutableListOf<PoseLandmark>()
        for ((left, hipX) in listOf(true to 40f, false to 60f)) {
            val kneeX = hipX + l
            val ankleX = kneeX - (l * cos(rad)).toFloat()
            val ankleY = hipY + (l * sin(rad)).toFloat()
            fun lm(joint: Joint, px: Float, py: Float) = PoseLandmark(joint, px, py, 0.95f)
            landmarks += lm(if (left) Joint.LEFT_HIP else Joint.RIGHT_HIP, hipX, hipY)
            landmarks += lm(if (left) Joint.LEFT_KNEE else Joint.RIGHT_KNEE, kneeX, hipY)
            landmarks += lm(if (left) Joint.LEFT_ANKLE else Joint.RIGHT_ANKLE, ankleX, ankleY)
            landmarks += lm(if (left) Joint.LEFT_SHOULDER else Joint.RIGHT_SHOULDER, hipX, hipY - 1.2f * l)
        }
        return landmarks.associateBy { it.joint }
    }

    /** Knee angle interpolated linearly between (angleDeg, atMs) points, sampled at [fps]. */
    fun timeline(
        vararg points: Pair<Float, Long>,
        fps: Int = 30,
        frame: (Float) -> PoseFrame = { squatFrame(it) },
    ): List<Pair<PoseFrame, Long>> {
        val out = mutableListOf<Pair<PoseFrame, Long>>()
        val step = 1000.0 / fps
        var t = points.first().second.toDouble()
        val end = points.last().second
        while (t <= end) {
            val i = points.indexOfLast { it.second <= t }.coerceAtMost(points.size - 2)
            val (a0, t0) = points[i]
            val (a1, t1) = points[i + 1]
            val f = if (t1 == t0) 1.0 else (t - t0) / (t1 - t0)
            out += frame((a0 + (a1 - a0) * f).toFloat()) to t.toLong()
            t += step
        }
        return out
    }

    /** One full squat starting at [startMs]: stand, go down, stand, over [durationMs]. */
    fun squatRep(startMs: Long, durationMs: Long = 2000, bottomDeg: Float = 80f) = listOf(
        175f to startMs,
        bottomDeg to startMs + durationMs / 2,
        175f to startMs + durationMs,
    )
}

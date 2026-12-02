package fr.arichard.upupup.mission.pose

import fr.arichard.upupup.mission.pose.Joint.*
import kotlin.math.acos
import kotlin.math.sqrt

object PoseMath {

    /** A joint counts as visible only at or above this ML Kit in-frame likelihood. */
    const val MIN_LIKELIHOOD = 0.8f

    val SQUAT_JOINTS: Set<Joint> = setOf(
        LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_HIP, RIGHT_HIP,
        LEFT_KNEE, RIGHT_KNEE, LEFT_ANKLE, RIGHT_ANKLE,
    )

    val JUMPING_JACK_JOINTS: Set<Joint> = setOf(
        LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_WRIST, RIGHT_WRIST,
        LEFT_HIP, RIGHT_HIP, LEFT_ANKLE, RIGHT_ANKLE,
    )

    val SKELETON: List<Pair<Joint, Joint>> = listOf(
        LEFT_SHOULDER to RIGHT_SHOULDER,
        LEFT_SHOULDER to LEFT_ELBOW, LEFT_ELBOW to LEFT_WRIST,
        RIGHT_SHOULDER to RIGHT_ELBOW, RIGHT_ELBOW to RIGHT_WRIST,
        LEFT_SHOULDER to LEFT_HIP, RIGHT_SHOULDER to RIGHT_HIP,
        LEFT_HIP to RIGHT_HIP,
        LEFT_HIP to LEFT_KNEE, LEFT_KNEE to LEFT_ANKLE,
        RIGHT_HIP to RIGHT_KNEE, RIGHT_KNEE to RIGHT_ANKLE,
    )

    /** Angle at [b] between b→a and b→c, in degrees; null when a segment has no length. */
    fun angle(a: PoseLandmark, b: PoseLandmark, c: PoseLandmark): Float? {
        val ux = a.x - b.x
        val uy = a.y - b.y
        val vx = c.x - b.x
        val vy = c.y - b.y
        val lu = sqrt(ux * ux + uy * uy)
        val lv = sqrt(vx * vx + vy * vy)
        if (lu < 1e-3f || lv < 1e-3f) return null
        val cos = ((ux * vx + uy * vy) / (lu * lv)).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cos).toDouble()).toFloat()
    }

    /** Hip–knee–ankle angle of one leg, or null unless all three joints are visible. */
    fun kneeAngle(frame: PoseFrame, left: Boolean): Float? {
        val joints = if (left) listOf(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE)
        else listOf(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE)
        val (hip, knee, ankle) = joints.map { joint ->
            frame[joint]?.takeIf { it.inFrameLikelihood >= MIN_LIKELIHOOD } ?: return null
        }
        return angle(hip, knee, ankle)
    }

    /** Joints of [required] that are absent or below [MIN_LIKELIHOOD]. */
    fun missingJoints(frame: PoseFrame, required: Set<Joint>): Set<Joint> =
        required.filterTo(LinkedHashSet()) { joint ->
            (frame[joint]?.inFrameLikelihood ?: 0f) < MIN_LIKELIHOOD
        }
}

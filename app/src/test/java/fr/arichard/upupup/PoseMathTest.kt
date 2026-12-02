package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.Joint.*
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.PoseLandmark
import fr.arichard.upupup.mission.pose.PoseMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PoseMathTest {

    private fun lm(x: Float, y: Float, joint: Joint = LEFT_KNEE, likelihood: Float = 0.9f) =
        PoseLandmark(joint, x, y, likelihood)

    private fun frame(vararg landmarks: PoseLandmark): PoseFrame = landmarks.associateBy { it.joint }

    private fun fullSquatFrame(): Map<Joint, PoseLandmark> =
        PoseMath.SQUAT_JOINTS.associateWith { lm(1f, 1f, it) }

    @Test
    fun rightAngleIs90() =
        assertEquals(90f, PoseMath.angle(lm(0f, 0f), lm(0f, 10f), lm(10f, 10f))!!, 0.5f)

    @Test
    fun straightLegIs180() =
        assertEquals(180f, PoseMath.angle(lm(0f, 0f), lm(0f, 10f), lm(0f, 20f))!!, 0.5f)

    @Test
    fun angleOfCoincidentPointsIsNull() =
        assertNull(PoseMath.angle(lm(5f, 5f), lm(5f, 5f), lm(9f, 9f)))

    @Test
    fun kneeAngleOfStraightLeg() {
        val f = frame(lm(0f, 0f, LEFT_HIP), lm(0f, 10f, LEFT_KNEE), lm(0f, 20f, LEFT_ANKLE))
        assertEquals(180f, PoseMath.kneeAngle(f, left = true)!!, 0.5f)
    }

    @Test
    fun kneeAngleNullWhenAnkleMissing() {
        val f = frame(lm(0f, 0f, LEFT_HIP), lm(0f, 10f, LEFT_KNEE))
        assertNull(PoseMath.kneeAngle(f, left = true))
    }

    @Test
    fun kneeAngleNullWhenLikelihoodBelow08() {
        val f = frame(
            lm(0f, 0f, LEFT_HIP), lm(0f, 10f, LEFT_KNEE, likelihood = 0.79f), lm(0f, 20f, LEFT_ANKLE)
        )
        assertNull(PoseMath.kneeAngle(f, left = true))
    }

    @Test
    fun missingJointsListsAbsentAndLowLikelihood() {
        val f = fullSquatFrame().toMutableMap()
        f[LEFT_KNEE] = lm(1f, 1f, LEFT_KNEE, likelihood = 0.5f)
        f.remove(RIGHT_ANKLE)
        assertEquals(setOf(LEFT_KNEE, RIGHT_ANKLE), PoseMath.missingJoints(f, PoseMath.SQUAT_JOINTS))
    }

    @Test
    fun noMissingJointsWhenAllVisible() =
        assertEquals(emptySet<Joint>(), PoseMath.missingJoints(fullSquatFrame(), PoseMath.SQUAT_JOINTS))

    @Test
    fun squatJointsMatchPrd() = assertEquals(
        setOf(LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_HIP, RIGHT_HIP, LEFT_KNEE, RIGHT_KNEE, LEFT_ANKLE, RIGHT_ANKLE),
        PoseMath.SQUAT_JOINTS
    )

    @Test
    fun jumpingJackJointsMatchPrd() = assertEquals(
        setOf(LEFT_SHOULDER, RIGHT_SHOULDER, LEFT_WRIST, RIGHT_WRIST, LEFT_HIP, RIGHT_HIP, LEFT_ANKLE, RIGHT_ANKLE),
        PoseMath.JUMPING_JACK_JOINTS
    )
}

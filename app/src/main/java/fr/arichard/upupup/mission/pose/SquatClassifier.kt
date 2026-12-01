package fr.arichard.upupup.mission.pose

/**
 * Squat: both knees bent below [DOWN_MAX_DEG] is DOWN; both straighter than [UP_MIN_DEG]
 * with both legs upright is UP. The upright check stops a seated user kicking straight
 * legs out from passing as standing.
 */
class SquatClassifier : PoseClassifier {

    override val requiredJoints: Set<Joint> = PoseMath.SQUAT_JOINTS

    private var left: Float? = null
    private var right: Float? = null

    override fun classify(frame: PoseFrame): Position? {
        val l = smooth(left, PoseMath.kneeAngle(frame, left = true) ?: return null).also { left = it }
        val r = smooth(right, PoseMath.kneeAngle(frame, left = false) ?: return null).also { right = it }
        return when {
            l < DOWN_MAX_DEG && r < DOWN_MAX_DEG -> Position.DOWN
            l > UP_MIN_DEG && r > UP_MIN_DEG && legsUpright(frame) -> Position.UP
            else -> null
        }
    }

    override fun reset() {
        left = null
        right = null
    }

    /** Hip above knee above ankle, and hip-to-ankle at least [LEG_TO_TORSO_MIN] × the torso, on both sides. */
    private fun legsUpright(frame: PoseFrame): Boolean = SIDES.all { (shoulder, hip, knee, ankle) ->
        val s = frame[shoulder] ?: return false
        val h = frame[hip] ?: return false
        val k = frame[knee] ?: return false
        val a = frame[ankle] ?: return false
        h.y < k.y && k.y < a.y && a.y - h.y >= LEG_TO_TORSO_MIN * (h.y - s.y)
    }

    private fun smooth(previous: Float?, value: Float) =
        if (previous == null) value else EMA_ALPHA * value + (1 - EMA_ALPHA) * previous

    companion object {
        const val DOWN_MAX_DEG = 100f
        const val UP_MIN_DEG = 160f
        const val EMA_ALPHA = 0.5f

        /** Standing legs are ~1.6× the torso; legs stretched out in front are near 0. */
        const val LEG_TO_TORSO_MIN = 1.0f

        private val SIDES = listOf(
            listOf(Joint.LEFT_SHOULDER, Joint.LEFT_HIP, Joint.LEFT_KNEE, Joint.LEFT_ANKLE),
            listOf(Joint.RIGHT_SHOULDER, Joint.RIGHT_HIP, Joint.RIGHT_KNEE, Joint.RIGHT_ANKLE),
        )
    }
}

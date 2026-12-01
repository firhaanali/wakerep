package fr.arichard.upupup.mission.pose

/** Squat: both knees bent below [DOWN_MAX_DEG] is DOWN, both straighter than [UP_MIN_DEG] is UP. */
class SquatClassifier : PoseClassifier {

    override val requiredJoints: Set<Joint> = PoseMath.SQUAT_JOINTS

    private var left: Float? = null
    private var right: Float? = null

    override fun classify(frame: PoseFrame): Position? {
        val l = smooth(left, PoseMath.kneeAngle(frame, left = true) ?: return null).also { left = it }
        val r = smooth(right, PoseMath.kneeAngle(frame, left = false) ?: return null).also { right = it }
        return when {
            l < DOWN_MAX_DEG && r < DOWN_MAX_DEG -> Position.DOWN
            l > UP_MIN_DEG && r > UP_MIN_DEG -> Position.UP
            else -> null
        }
    }

    override fun reset() {
        left = null
        right = null
    }

    private fun smooth(previous: Float?, value: Float) =
        if (previous == null) value else EMA_ALPHA * value + (1 - EMA_ALPHA) * previous

    companion object {
        const val DOWN_MAX_DEG = 100f
        const val UP_MIN_DEG = 160f
        const val EMA_ALPHA = 0.5f
    }
}

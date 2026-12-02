package fr.arichard.upupup.mission.pose

/** The two ends of a repetition. */
enum class Position { UP, DOWN }

/**
 * Labels pose frames for one exercise. Stateful (it smooths its signal); returns null
 * while the pose sits in the hysteresis gap between [Position.UP] and [Position.DOWN].
 */
interface PoseClassifier {
    val requiredJoints: Set<Joint>
    fun classify(frame: PoseFrame): Position?
    fun reset()
}

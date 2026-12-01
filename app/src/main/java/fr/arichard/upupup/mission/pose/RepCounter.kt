package fr.arichard.upupup.mission.pose

/** What one frame did to the count, also driving the on-screen hints (PRD F7). */
enum class FrameStatus { COUNTED, OK, BODY_NOT_VISIBLE, TOO_FAR }

/**
 * Counts UP → DOWN → UP repetitions from [classifier] labels, with PRD §5's guards:
 * required joints visible, body at least half the image tall when standing, and at
 * least [MIN_REP_MS] per repetition.
 */
class RepCounter(private val classifier: PoseClassifier) {

    var reps = 0
        private set

    /** null until the user has been seen standing (UP): a rep can only start from UP. */
    private var state: Position? = null
    private var lastUpMs = 0L

    fun onFrame(frame: PoseFrame, imageHeight: Int, timeMs: Long): FrameStatus {
        if (PoseMath.missingJoints(frame, classifier.requiredJoints).isNotEmpty()) {
            classifier.reset()
            return FrameStatus.BODY_NOT_VISIBLE
        }
        val position = classifier.classify(frame)
        // Only the standing ends are size-checked: a deep squat legitimately shrinks the body.
        if (position == Position.UP && bodyFraction(frame, imageHeight) < MIN_BODY_FRACTION) {
            return FrameStatus.TOO_FAR
        }
        when (position) {
            Position.UP -> {
                val completed = state == Position.DOWN && timeMs - lastUpMs >= MIN_REP_MS
                state = Position.UP
                lastUpMs = timeMs
                if (completed) {
                    reps++
                    return FrameStatus.COUNTED
                }
            }
            Position.DOWN -> if (state == Position.UP) state = Position.DOWN
            null -> Unit
        }
        return FrameStatus.OK
    }

    fun reset() {
        reps = 0
        state = null
        lastUpMs = 0L
        classifier.reset()
    }

    private fun bodyFraction(frame: PoseFrame, imageHeight: Int): Float {
        val top = SHOULDERS.mapNotNull { frame[it]?.y }.minOrNull() ?: return 0f
        val bottom = ANKLES.mapNotNull { frame[it]?.y }.maxOrNull() ?: return 0f
        return (bottom - top) / imageHeight
    }

    companion object {
        const val MIN_REP_MS = 600L
        const val MIN_BODY_FRACTION = 0.5f
        private val SHOULDERS = listOf(Joint.LEFT_SHOULDER, Joint.RIGHT_SHOULDER)
        private val ANKLES = listOf(Joint.LEFT_ANKLE, Joint.RIGHT_ANKLE)
    }
}

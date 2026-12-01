package fr.arichard.upupup.mission.pose

/** Frames per second over a sliding time window. */
class FpsMeter(private val windowMs: Long = 1000) {

    private val frames = ArrayDeque<Long>()

    fun onFrame(nowMs: Long) {
        frames.addLast(nowMs)
        while (frames.size > 1 && nowMs - frames.first() > windowMs) frames.removeFirst()
    }

    val fps: Float
        get() {
            if (frames.size < 2) return 0f
            val span = frames.last() - frames.first()
            return if (span <= 0) 0f else (frames.size - 1) * 1000f / span
        }
}

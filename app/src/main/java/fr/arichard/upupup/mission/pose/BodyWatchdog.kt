package fr.arichard.upupup.mission.pose

/**
 * Gives up on a camera mission when no body has been seen for [timeoutMs] of active
 * (not paused) time, so the alarm can fall back to another mission (PRD F5).
 */
class BodyWatchdog(private val timeoutMs: Long = 60_000L) {

    private var lastSeenMs = 0L
    private var pausedAtMs: Long? = null

    fun start(nowMs: Long) {
        lastSeenMs = nowMs
        pausedAtMs = null
    }

    fun onBodySeen(nowMs: Long) {
        if (pausedAtMs == null) lastSeenMs = nowMs
    }

    fun pause(nowMs: Long) {
        if (pausedAtMs == null) pausedAtMs = nowMs
    }

    /** Paused time does not count against the user. */
    fun resume(nowMs: Long) {
        val pausedAt = pausedAtMs ?: return
        lastSeenMs += nowMs - pausedAt
        pausedAtMs = null
    }

    fun expired(nowMs: Long): Boolean = (pausedAtMs ?: nowMs) - lastSeenMs >= timeoutMs
}

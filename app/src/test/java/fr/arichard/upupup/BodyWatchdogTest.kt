package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.BodyWatchdog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyWatchdogTest {

    private val watchdog = BodyWatchdog()

    @Test
    fun notExpiredBefore60s() {
        watchdog.start(0)
        assertFalse(watchdog.expired(59_999))
    }

    @Test
    fun expiresAfter60sWithoutBody() {
        watchdog.start(0)
        assertTrue(watchdog.expired(60_000))
    }

    @Test
    fun bodySeenRestartsTheClock() {
        watchdog.start(0)
        watchdog.onBodySeen(50_000)
        assertFalse(watchdog.expired(100_000))
        assertTrue(watchdog.expired(110_000))
    }

    @Test
    fun pauseDoesNotExpire() {
        watchdog.start(0)
        watchdog.pause(30_000)
        assertFalse(watchdog.expired(150_000))
        watchdog.resume(200_000)
        assertFalse(watchdog.expired(229_999))
        assertTrue(watchdog.expired(230_000))
    }

    @Test
    fun customTimeoutIsHonoured() {
        val noProgress = BodyWatchdog(timeoutMs = 120_000L)
        noProgress.start(0)
        noProgress.onBodySeen(100_000)
        assertFalse(noProgress.expired(219_999))
        assertTrue(noProgress.expired(220_000))
    }
}

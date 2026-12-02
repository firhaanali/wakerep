package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.FpsMeter
import org.junit.Assert.assertEquals
import org.junit.Test

class FpsMeterTest {

    @Test
    fun thirtyFramesInOneSecondIs30() {
        val meter = FpsMeter()
        repeat(31) { meter.onFrame(it * 1000L / 30) }
        assertEquals(30f, meter.fps, 1f)
    }

    @Test
    fun oldFramesLeaveTheWindow() {
        val meter = FpsMeter()
        repeat(31) { meter.onFrame(it * 1000L / 30) }
        repeat(11) { meter.onFrame(5000L + it * 100L) }
        assertEquals(10f, meter.fps, 0.5f)
    }

    @Test
    fun noFramesIsZero() = assertEquals(0f, FpsMeter().fps, 0f)

    @Test
    fun oneFrameIsZero() {
        val meter = FpsMeter()
        meter.onFrame(100L)
        assertEquals(0f, meter.fps, 0f)
    }
}

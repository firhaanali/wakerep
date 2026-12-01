package fr.arichard.upupup

import fr.arichard.upupup.PoseFixtures.IMAGE_HEIGHT
import fr.arichard.upupup.PoseFixtures.squatFrame
import fr.arichard.upupup.PoseFixtures.squatRep
import fr.arichard.upupup.PoseFixtures.timeline
import fr.arichard.upupup.mission.pose.FrameStatus
import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.PoseFrame
import fr.arichard.upupup.mission.pose.RepCounter
import fr.arichard.upupup.mission.pose.SquatClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepCounterTest {

    private val counter = RepCounter(SquatClassifier())

    private fun feed(frames: List<Pair<PoseFrame, Long>>): List<FrameStatus> =
        frames.map { (frame, t) -> counter.onFrame(frame, IMAGE_HEIGHT, t) }

    private fun reps(count: Int, bottomDeg: Float = 80f, startMs: Long = 0, durationMs: Long = 2000) =
        (0 until count).flatMap { i ->
            timeline(*squatRep(startMs + i * durationMs, durationMs, bottomDeg).toTypedArray())
        }

    @Test
    fun tenFullSquatsCountTen() {
        feed(reps(10))
        assertEquals(10, counter.reps)
    }

    @Test
    fun halfSquatsCountZero() {
        feed(reps(10, bottomDeg = 125f))
        assertEquals(0, counter.reps)
    }

    @Test
    fun standingStillCountsZero() {
        feed(timeline(175f to 0L, 175f to 10_000L))
        assertEquals(0, counter.reps)
    }

    @Test
    fun fastBobUnder600msNotCounted() {
        feed(timeline(175f to 0L, 175f to 500L, 80f to 700L, 175f to 900L, 175f to 1500L))
        assertEquals(0, counter.reps)
        feed(reps(1, startMs = 2000))
        assertEquals(1, counter.reps)
    }

    @Test
    fun bounceInsideDeadbandCountsOnce() {
        feed(timeline(175f to 0L, 85f to 800L, 110f to 1200L, 85f to 1600L, 175f to 2400L))
        assertEquals(1, counter.reps)
    }

    @Test
    fun startingInDownCountsNothingUntilUp() {
        feed(timeline(80f to 0L, 80f to 1000L, 175f to 1800L, 175f to 2000L))
        assertEquals(0, counter.reps)
        feed(reps(1, startMs = 2000))
        assertEquals(1, counter.reps)
    }

    @Test
    fun occlusionMidRepStillCountsOnce() {
        feed(timeline(175f to 0L, 80f to 1000L))
        val hidden = (1..10).map { i ->
            squatFrame(80f).minus(Joint.LEFT_ANKLE) to 1000L + i * 33
        }
        assertTrue(feed(hidden).all { it == FrameStatus.BODY_NOT_VISIBLE })
        feed(timeline(80f to 1400L, 80f to 1600L, 175f to 2400L))
        assertEquals(1, counter.reps)
    }

    @Test
    fun missingJointFrameIsBodyNotVisible() {
        assertEquals(
            FrameStatus.BODY_NOT_VISIBLE,
            counter.onFrame(squatFrame(175f).minus(Joint.RIGHT_KNEE), IMAGE_HEIGHT, 0L)
        )
        assertEquals(0, counter.reps)
    }

    @Test
    fun lowLikelihoodIsBodyNotVisible() = assertEquals(
        FrameStatus.BODY_NOT_VISIBLE,
        counter.onFrame(squatFrame(175f, likelihood = 0.7f), IMAGE_HEIGHT, 0L)
    )

    @Test
    fun smallBodyNeverCounts() {
        val statuses = feed(
            (0 until 5).flatMap { i ->
                timeline(*squatRep(i * 2000L).toTypedArray()) { squatFrame(it, bodyFraction = 0.4f) }
            }
        )
        assertEquals(0, counter.reps)
        assertTrue(FrameStatus.TOO_FAR in statuses)
    }

    @Test
    fun smallBodyAtTheBottomStillCounts() {
        feed(timeline(*squatRep(0L).toTypedArray()) { squatFrame(it, bodyFraction = 0.7f) })
        assertEquals(1, counter.reps)
    }

    @Test
    fun countedFrameReportsCounted() {
        val statuses = feed(reps(3))
        assertEquals(3, statuses.count { it == FrameStatus.COUNTED })
    }

    @Test
    fun nonIncreasingTimestampsNeverCount() {
        feed(reps(1).map { (frame, _) -> frame to 1000L })
        assertEquals(0, counter.reps)
    }

    @Test
    fun resetClearsRepsAndState() {
        feed(reps(2))
        counter.reset()
        assertEquals(0, counter.reps)
        feed(timeline(80f to 10_000L, 80f to 10_500L, 175f to 11_300L, 175f to 11_500L))
        assertEquals(0, counter.reps)
        feed(reps(1, startMs = 12_000))
        assertEquals(1, counter.reps)
    }

    @Test
    fun sittingKicksNeverCount() {
        // Seen standing first, then sits close to the camera and kicks straight legs out.
        feed(timeline(175f to 0L, 175f to 1000L))
        val kicks = (0 until 10).flatMap { i ->
            timeline(
                90f to 1000L + i * 2000, 175f to 2000L + i * 2000, 90f to 3000L + i * 2000,
            ) { PoseFixtures.sittingFrame(it) }
        }
        feed(kicks)
        assertEquals(0, counter.reps)
    }
}

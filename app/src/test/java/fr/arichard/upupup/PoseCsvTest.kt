package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.Joint
import fr.arichard.upupup.mission.pose.PoseCsv
import fr.arichard.upupup.mission.pose.PoseLandmark
import fr.arichard.upupup.mission.pose.RecordedFrame
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PoseCsvTest {

    private fun sample(): List<RecordedFrame> = listOf(
        RecordedFrame(0L, 480, 640, PoseFixtures.squatFrame(175f)),
        RecordedFrame(33L, 480, 640, PoseFixtures.squatFrame(120.5f).minus(Joint.LEFT_ANKLE)),
        RecordedFrame(
            66L, 480, 640,
            mapOf(Joint.LEFT_WRIST to PoseLandmark(Joint.LEFT_WRIST, 12.25f, 300.5f, 0.42f))
        ),
    )

    @Test
    fun roundTripKeepsEveryValue() = assertEquals(sample(), PoseCsv.parse(PoseCsv.format(sample())))

    @Test
    fun headerIsFirstLine() = assertEquals(PoseCsv.HEADER, PoseCsv.format(sample()).lines().first())

    @Test
    fun parseIgnoresBlankLines() =
        assertEquals(3, PoseCsv.parse(PoseCsv.format(sample()) + "\n\n").size)

    @Test
    fun parseIsLocaleIndependent() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            assertEquals(sample(), PoseCsv.parse(PoseCsv.format(sample())))
        } finally {
            Locale.setDefault(saved)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseRejectsWrongColumnCount() {
        PoseCsv.parse(PoseCsv.HEADER + "\n0,480,640,1,2\n")
    }
}

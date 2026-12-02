package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.PoseCsv
import fr.arichard.upupup.mission.pose.RepCounter
import fr.arichard.upupup.mission.pose.SquatClassifier
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Replays real recordings from the debug pose spike (see resources/pose/README.txt). */
class RecordedSquatTest {

    @Test
    fun recordedFixturesCountExpectedReps() {
        val dir = javaClass.classLoader!!.getResource("pose")?.let { File(it.toURI()) }
        val name = Regex("""squat_(\d+)reps_.+\.csv""")
        val files = dir?.listFiles { f -> name.matches(f.name) }?.sortedBy { it.name }.orEmpty()
        assumeTrue("no squat recordings yet", files.isNotEmpty())

        val mismatches = files.mapNotNull { file ->
            val expected = name.matchEntire(file.name)!!.groupValues[1].toInt()
            val counter = RepCounter(SquatClassifier())
            PoseCsv.parse(file.readText()).forEach { counter.onFrame(it.frame, it.imageHeight, it.timeMs) }
            if (counter.reps == expected) null else "${file.name}: expected $expected got ${counter.reps}"
        }
        assertEquals(emptyList<String>(), mismatches)
    }
}

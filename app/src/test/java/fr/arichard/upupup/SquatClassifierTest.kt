package fr.arichard.upupup

import fr.arichard.upupup.PoseFixtures.squatFrame
import fr.arichard.upupup.mission.pose.Position
import fr.arichard.upupup.mission.pose.SquatClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SquatClassifierTest {

    private val classifier = SquatClassifier()

    private fun feed(kneeDeg: Float, times: Int = 5, leftKneeDeg: Float = kneeDeg): Position? {
        var last: Position? = null
        repeat(times) { last = classifier.classify(squatFrame(kneeDeg, leftKneeDeg)) }
        return last
    }

    @Test
    fun standingIsUp() = assertEquals(Position.UP, feed(175f))

    @Test
    fun deepSquatIsDown() = assertEquals(Position.DOWN, feed(80f))

    @Test
    fun halfSquatIsNeither() = assertNull(feed(125f))

    @Test
    fun oneLegBentIsNotDown() =
        assertNotEquals(Position.DOWN, feed(175f, leftKneeDeg = 80f))

    @Test
    fun emaDelaysASingleSpike() {
        feed(175f)
        assertNotEquals(Position.DOWN, feed(80f, times = 1))
    }

    @Test
    fun resetDropsSmoothing() {
        feed(175f)
        classifier.reset()
        assertEquals(Position.DOWN, feed(80f, times = 1))
    }

    @Test
    fun sittingWithLegsStraightIsNotUp() {
        var last: Position? = null
        repeat(5) { last = classifier.classify(PoseFixtures.sittingFrame(175f)) }
        assertNotEquals(Position.UP, last)
    }
}

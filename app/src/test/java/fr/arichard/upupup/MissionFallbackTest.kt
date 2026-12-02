package fr.arichard.upupup

import fr.arichard.upupup.core.Mission
import fr.arichard.upupup.mission.MissionFallback
import org.junit.Assert.assertEquals
import org.junit.Test

class MissionFallbackTest {

    @Test
    fun permissionGrantedKeepsSquat() = assertEquals(Mission.SQUAT, MissionFallback.forSquat(true))

    @Test
    fun permissionMissingFallsBackToMath() =
        assertEquals(Mission.MATH, MissionFallback.forSquat(false))
}

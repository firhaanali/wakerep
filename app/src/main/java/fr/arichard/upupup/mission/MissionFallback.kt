package fr.arichard.upupup.mission

import fr.arichard.upupup.core.Mission

/** Camera missions never soften the alarm: without the camera they become Math (PRD F5). */
object MissionFallback {

    const val MATH_LEVEL = 2

    fun forSquat(cameraGranted: Boolean): Mission = if (cameraGranted) Mission.SQUAT else Mission.MATH
}

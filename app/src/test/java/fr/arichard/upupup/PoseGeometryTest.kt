package fr.arichard.upupup

import fr.arichard.upupup.mission.pose.PoseGeometry
import org.junit.Assert.assertEquals
import org.junit.Test

class PoseGeometryTest {

    @Test
    fun centreMapsToCentre() =
        assertEquals(540f to 720f, PoseGeometry.toView(240f, 320f, 480, 640, 1080, 1440, mirror = false))

    @Test
    fun scalesUniformly() =
        assertEquals(22.5f to 45f, PoseGeometry.toView(10f, 20f, 480, 640, 1080, 1440, mirror = false))

    @Test
    fun mirrorFlipsX() = assertEquals(
        1080f - 22.5f,
        PoseGeometry.toView(10f, 0f, 480, 640, 1080, 1440, mirror = true).first,
        0.01f
    )

    @Test
    fun fillCenterCropsWiderView() {
        // scale = max(1080/480, 1080/640) = 2.25 -> image 1080x1440, cropped 180px top and bottom.
        val (x, y) = PoseGeometry.toView(0f, 0f, 480, 640, 1080, 1080, mirror = false)
        assertEquals(0f, x, 0.01f)
        assertEquals(-180f, y, 0.01f)
    }

    @Test
    fun uprightSizeKeepsLandscapeAt0And180() {
        assertEquals(640 to 480, PoseGeometry.uprightSize(640, 480, 0))
        assertEquals(640 to 480, PoseGeometry.uprightSize(640, 480, 180))
    }

    @Test
    fun uprightSizeSwapsAt90And270() {
        assertEquals(480 to 640, PoseGeometry.uprightSize(640, 480, 90))
        assertEquals(480 to 640, PoseGeometry.uprightSize(640, 480, 270))
    }
}

package fr.arichard.upupup

import fr.arichard.upupup.core.AppVersion
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {

    @Test
    fun `newer versions are detected`() {
        assertTrue(AppVersion.isNewer("1.1", "1.0"))
        assertTrue(AppVersion.isNewer("1.10", "1.9"))
        assertTrue(AppVersion.isNewer("2.0", "1.99"))
        assertTrue(AppVersion.isNewer("1.0.1", "1.0"))
    }

    @Test
    fun `equal or older versions are not newer`() {
        assertFalse(AppVersion.isNewer("1.0", "1.0"))
        assertFalse(AppVersion.isNewer("1.0", "1.1"))
        assertFalse(AppVersion.isNewer("0.9", "1.0"))
    }

    @Test
    fun `garbage version parts count as zero`() {
        assertTrue(AppVersion.isNewer("1.1", "1.beta"))
        assertFalse(AppVersion.isNewer("abc", "1.0"))
    }

    @Test
    fun `suffixed segments use their first digit run only`() {
        assertFalse(AppVersion.isNewer("1.7-rc1", "1.8"))
        assertTrue(AppVersion.isNewer("1.8", "1.7-beta2"))
        assertTrue(AppVersion.isNewer("v1.8", "v1.7"))
    }
}

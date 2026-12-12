package app.florsent.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The setup guide closes itself when this says Florsent's service was switched on. */
class SystemSettingsTest {

    private val pkg = "app.florsent"
    private val cls = "app.florsent.service.FlorsentAccessibilityService"

    @Test
    fun `finds the service in the enabled list`() {
        assertTrue(SystemSettings.isServiceListed("$pkg/$cls", pkg, cls))
        assertTrue(SystemSettings.isServiceListed("com.other/.Svc:$pkg/$cls", pkg, cls))
        assertTrue("short class names count", SystemSettings.isServiceListed("$pkg/.service.FlorsentAccessibilityService", pkg, cls))
    }

    @Test
    fun `empty or other services do not count`() {
        assertFalse(SystemSettings.isServiceListed(null, pkg, cls))
        assertFalse(SystemSettings.isServiceListed("", pkg, cls))
        assertFalse(SystemSettings.isServiceListed("com.other/.Svc", pkg, cls))
        assertFalse("same class in another package", SystemSettings.isServiceListed("app.florsent.fake/$cls", pkg, cls))
        assertFalse(SystemSettings.isServiceListed("garbage", pkg, cls))
    }
}

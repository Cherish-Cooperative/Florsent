package app.florsent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundPolicyTest {

    private val self = "app.florsent"
    private val ime = setOf("com.google.android.inputmethod.latin")

    private fun resolve(pkg: String?, cls: String? = "$pkg.MainActivity") =
        ForegroundPolicy.resolve(pkg, cls, self, ime)

    @Test
    fun `regular apps become the foreground`() {
        assertEquals("com.instagram.android", resolve("com.instagram.android"))
        assertEquals("com.instagram.android", resolve("com.instagram.android", "android.widget.FrameLayout"))
    }

    @Test
    fun `system ui and keyboards do not replace the foreground app`() {
        assertNull(resolve("com.android.systemui"))
        assertNull(resolve("com.google.android.permissioncontroller"))
        assertNull("share sheet", resolve("com.android.intentresolver"))
        assertNull("resolver dialog", resolve("android"))
        assertNull(resolve("com.google.android.inputmethod.latin"))
        assertNull(resolve(null))
        assertNull(resolve(""))
    }

    @Test
    fun `only our activities count, not our overlay windows`() {
        assertEquals(self, resolve(self, "app.florsent.MainActivity"))
        assertNull(resolve(self, "android.widget.FrameLayout"))
        assertNull(resolve(self, null))
    }

    @Test
    fun `only an activity coming to the front is an app switch`() {
        assertTrue("an activity of a visible app", ForegroundPolicy.isAppSwitch("com.facebook.katana.LoginActivity", isActivity = true))
        assertTrue("a NativeActivity game", ForegroundPolicy.isAppSwitch("android.app.NativeActivity", isActivity = true))
        assertFalse("a visible app's popup or chat head", ForegroundPolicy.isAppSwitch("com.facebook.orca.ChatHeadView", isActivity = false))
        assertFalse(ForegroundPolicy.isAppSwitch(null, isActivity = false))
    }

    @Test
    fun `for packages Florsent cannot see, framework windows are not app switches`() {
        // Autofill and suggestion popups while typing, keyboards outside the enabled list.
        assertFalse(ForegroundPolicy.isAppSwitch("android.widget.FrameLayout", isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch("android.widget.PopupWindow\$PopupDecorView", isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch("android.inputmethodservice.SoftInputWindow", isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch("androidx.compose.ui.window.PopupLayout", isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch("com.google.android.material.bottomsheet.BottomSheetDialog", isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch(null, isActivity = null))
        assertFalse(ForegroundPolicy.isAppSwitch("", isActivity = null))
        // The launcher may be invisible to Florsent; going home must still count.
        assertTrue(ForegroundPolicy.isAppSwitch("com.google.android.apps.nexuslauncher.NexusLauncherActivity", isActivity = null))
    }

    @Test
    fun `packages without solid evidence are not ignored but left to the leave grace`() {
        // Edge panels also have full-screen settings; the launcher hosts the gesture preview.
        assertEquals(
            "com.samsung.android.app.cocktailbarservice",
            resolve("com.samsung.android.app.cocktailbarservice"),
        )
        assertEquals("com.sec.android.app.launcher", resolve("com.sec.android.app.launcher"))
        assertNull("Samsung's shade is SystemUI", resolve("com.android.systemui", "android.widget.FrameLayout"))
        assertFalse(
            "a panel drawn over the app is no switch either way",
            ForegroundPolicy.isAppSwitch("android.widget.FrameLayout", isActivity = false),
        )
    }

    @Test
    fun `a late event from the app just left is ignored for two seconds only`() {
        val yt = "com.google.android.youtube"
        assertTrue(ForegroundPolicy.isHandoffEcho(yt, yt, leftAtMs = 1_000, nowMs = 1_000))
        assertTrue(ForegroundPolicy.isHandoffEcho(yt, yt, 1_000, 2_999))
        assertFalse("really going back counts", ForegroundPolicy.isHandoffEcho(yt, yt, 1_000, 3_000))
        assertFalse("other apps always count", ForegroundPolicy.isHandoffEcho("com.android.chrome", yt, 1_000, 1_500))
        assertFalse(ForegroundPolicy.isHandoffEcho(yt, null, 1_000, 1_500))
        assertFalse("clock went back", ForegroundPolicy.isHandoffEcho(yt, yt, 1_000, 500))
    }

    @Test
    fun `an unlock is recognised from a window event even without USER_PRESENT`() {
        // Android 17: SCREEN_ON arrives on the lock screen, USER_PRESENT may never arrive.
        assertFalse("still on the lock screen", ScreenPolicy.unlockNotYetSeen(engineScreenOn = false, interactive = true, keyguardLocked = true))
        assertTrue("first app or launcher event after unlocking", ScreenPolicy.unlockNotYetSeen(false, interactive = true, keyguardLocked = false))
        assertFalse("already known", ScreenPolicy.unlockNotYetSeen(true, true, false))
        assertFalse("screen off", ScreenPolicy.unlockNotYetSeen(false, interactive = false, keyguardLocked = false))
    }
}

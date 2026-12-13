package app.florsent.ui.guide

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import app.florsent.MainActivity
import app.florsent.R
import app.florsent.data.AppLocales
import app.florsent.util.DebugLog
import app.florsent.util.SystemSettings
import java.lang.ref.WeakReference
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The floating walkthrough card, shown in picture-in-picture over a system settings page.
 *
 * It is started right after the settings page (see [PermissionGuide.open]) and shrinks into PiP as
 * soon as it resumes, so Settings fills the screen and stays fully usable; only the card's corner is
 * covered, and the user can drag it away. It closes itself when the permission is granted (and then
 * brings Florsent back so setup can continue), when the user returns to Florsent, after [TIMEOUT_MS],
 * from its "Close" action, or when the user flicks it away.
 */
class GuideActivity : ComponentActivity() {

    private var kind by mutableStateOf(GuideKind.Accessibility)
    private var startedAtMs by mutableLongStateOf(SystemClock.elapsedRealtime())
    private var granted by mutableStateOf(false)
    private var watcher: Job? = null
    private var pipRequested = false

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra(EXTRA_CLOSE, false)) {
            finish()
            return
        }
        active = WeakReference(this)
        accept(intent)
        setContent {
            GuideCard(
                kind = kind,
                isSamsung = SystemSettings.isSamsung,
                startedAtMs = startedAtMs,
                timeoutMs = TIMEOUT_MS,
                granted = granted,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_CLOSE, false)) {
            finish()
            return
        }
        setIntent(intent)
        accept(intent)
    }

    override fun onResume() {
        super.onResume()
        if (!isInPictureInPictureMode && !pipRequested) enterPip()
    }

    private fun accept(intent: Intent) {
        kind = intent.getStringExtra(EXTRA_KIND)?.let { name -> GuideKind.entries.firstOrNull { it.name == name } }
            ?: GuideKind.Accessibility
        startedAtMs = SystemClock.elapsedRealtime()
        granted = false
        // A new request while already floating (e.g. another permission) may need the other shape.
        if (isInPictureInPictureMode) runCatching { setPictureInPictureParams(pipParams()) }
        watch()
    }

    private fun enterPip() {
        pipRequested = true
        val entered = runCatching { enterPictureInPictureMode(pipParams()) }
            .onFailure { DebugLog.d { "guide: PiP refused: $it" } }
            .getOrDefault(false)
        // Without PiP the card would cover Settings; the settings page underneath is still open.
        if (!entered) finish()
    }

    private fun pipParams(): PictureInPictureParams {
        val close = RemoteAction(
            Icon.createWithResource(this, R.drawable.ic_guide_close),
            getString(R.string.guide_close),
            getString(R.string.guide_close),
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, GuideActivity::class.java).putExtra(EXTRA_CLOSE, true),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        return PictureInPictureParams.Builder()
            .setAspectRatio(cardShape(kind).let { Rational(it.aspectW, it.aspectH) })
            .apply {
                // Android 13+ lets the system ✕ run our close; older versions get it as an action.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setCloseAction(close) else setActions(listOf(close))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setSeamlessResizeEnabled(false)
            }
            .build()
    }

    /** Polls the permission (there is no callback for either) and enforces the timeout. */
    private fun watch() {
        watcher?.cancel()
        watcher = lifecycleScope.launch {
            val initiallyGranted = PermissionGuide.isGranted(this@GuideActivity, kind) == true
            while (true) {
                delay(POLL_MS)
                val now = PermissionGuide.isGranted(this@GuideActivity, kind) == true
                if (now && !initiallyGranted) {
                    granted = true
                    delay(DONE_HOLD_MS)
                    returnToApp()
                    finish()
                    return@launch
                }
                if (SystemClock.elapsedRealtime() - startedAtMs > TIMEOUT_MS) {
                    finish()
                    return@launch
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) return
        // Leaving PiP while still started means the user tapped "expand": they want Florsent, not a
        // full-screen card. Flicking it away stops the activity first, so that just closes it.
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && !isFinishing) returnToApp()
        finish()
    }

    private fun returnToApp() {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
                ),
            )
        }.onFailure { DebugLog.d { "guide: cannot return to app: $it" } }
    }

    override fun onDestroy() {
        if (active?.get() === this) active = null
        super.onDestroy()
    }

    companion object {
        /** Long enough to find a switch in an unfamiliar Settings; short enough not to linger. */
        const val TIMEOUT_MS = 120_000L
        private const val POLL_MS = 600L
        private const val DONE_HOLD_MS = 1_400L
        private const val EXTRA_KIND = "app.florsent.guide.KIND"
        private const val EXTRA_CLOSE = "app.florsent.guide.CLOSE"

        @Volatile private var active: WeakReference<GuideActivity>? = null

        fun intent(context: Context, kind: GuideKind): Intent =
            Intent(context, GuideActivity::class.java)
                .putExtra(EXTRA_KIND, kind.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)

        fun closeActive() {
            active?.get()?.takeUnless { it.isFinishing }?.finish()
        }
    }
}

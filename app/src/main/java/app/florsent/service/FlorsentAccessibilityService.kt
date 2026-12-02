package app.florsent.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import app.florsent.MainActivity
import app.florsent.appContainer
import app.florsent.data.AppLocales
import app.florsent.domain.ForegroundPolicy
import app.florsent.domain.GuidanceContext
import app.florsent.domain.GuidanceEvent
import app.florsent.domain.ScreenPolicy
import app.florsent.service.audio.DelayScheduler
import app.florsent.service.audio.FadeSoundController
import app.florsent.service.audio.FadeSoundscape
import app.florsent.service.effect.CompositeVisualEffectController
import app.florsent.service.effect.DimOverlayController
import app.florsent.service.effect.PlatformZenRuleGateway
import app.florsent.service.effect.ShizukuSaturationController
import app.florsent.service.effect.VisualEffect
import app.florsent.service.effect.VisualEffectController
import app.florsent.service.effect.ZenGrayscale
import app.florsent.service.effect.ZenGrayscaleController
import app.florsent.util.DebugLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Only listens to TYPE_WINDOW_STATE_CHANGED (see res/xml/accessibility_service_config.xml) to learn
 * which app is in front. It never reads window content. It also hosts the overlay windows, because
 * TYPE_ACCESSIBILITY_OVERLAY requires an accessibility service context.
 */
class FlorsentAccessibilityService : AccessibilityService() {

    private val scope = MainScope()
    private val coordinator get() = appContainer.guidance

    private var effects: VisualEffectController? = null
    private var nudge: NudgeOverlay? = null
    private var fadeSound: FadeSoundController? = null
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val mainScheduler = DelayScheduler { delayMs, action ->
        val runnable = Runnable(action)
        mainHandler.postDelayed(runnable, delayMs)
        ({ mainHandler.removeCallbacks(runnable) })
    }
    private var renderJob: Job? = null
    private var ignoredPackages: Set<String> = emptySet()
    /**
     * The last app reported to the engine; only filters window events. The app that counts as being in
     * front is the engine's foregroundPackage, which stays on the watched app during the leave grace.
     */
    private var lastForeground: String? = null
    private var handoffFrom: String? = null
    private var handoffAtMs = 0L
    private var receiverRegistered = false
    private var isShutDown = true
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = coordinator.now()
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    DebugLog.d { "screen off" }
                    coordinator.dispatch(GuidanceEvent.ScreenChanged(false, now))
                }
                // Still listened to (prompt on older releases), but not required: see ScreenPolicy.
                Intent.ACTION_USER_PRESENT -> coordinator.dispatch(GuidanceEvent.ScreenChanged(true, now))
                Intent.ACTION_SCREEN_ON -> {
                    if (keyguard?.isKeyguardLocked != true) {
                        coordinator.dispatch(GuidanceEvent.ScreenChanged(true, now))
                    }
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrap(newBase))
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        DebugLog.d { "service connected" }
        ignoredPackages = getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            ?.mapTo(mutableSetOf()) { it.packageName }
            .orEmpty()

        val container = appContainer
        val audioManager = getSystemService(AudioManager::class.java)
        val fadeSound = FadeSoundController(
            player = FadeSoundscape(
                this,
                onFocusLost = { this.fadeSound?.onFocusLost() },
                onFocusGained = { this.fadeSound?.onFocusGained() },
            ),
            isEnabled = { container.currentSettings.value.fadeSound },
            inCall = { audioManager?.mode in CALL_MODES },
            scheduler = mainScheduler,
            nowMs = SystemClock::uptimeMillis,
        )
        this.fadeSound = fadeSound
        effects = CompositeVisualEffectController(
            listOfNotNull(
                DimOverlayController(this),
                if (ZenGrayscale.isSupported) {
                    ZenGrayscaleController(PlatformZenRuleGateway(this)) {
                        container.currentSettings.value.zenGrayscaleFinish
                    }
                } else {
                    null
                },
                ShizukuSaturationController(container.shizuku) { container.currentSettings.value.shizukuSaturation },
                fadeSound,
            ),
        )
        nudge = NudgeOverlay(
            service = this,
            onAccept = ::onNudgeAccepted,
            onDismiss = { coordinator.dispatch(GuidanceEvent.NudgeDismissed(coordinator.now())) },
        )

        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true

        // Seed the screen state: after a process restart no broadcast tells us it is already on.
        val usable = power?.isInteractive != false && keyguard?.isKeyguardLocked != true
        coordinator.dispatch(GuidanceEvent.ScreenChanged(usable, coordinator.now()))

        isShutDown = false
        connected = this
        coordinator.setServiceRunning(true)
        renderJob = scope.launch {
            // Layer toggles are part of the key so switching one applies even at a steady level.
            val toggles = container.currentSettings
                .map { Triple(it.zenGrayscaleFinish, it.shizukuSaturation, it.fadeSound) }
                .distinctUntilChanged()
            combine(coordinator.effect, toggles) { effect, _ -> effect }.collect { effect ->
                DebugLog.d { "effect level=${"%.3f".format(effect.level)} nudge=${effect.showNudge} preview=${effect.isPreview} target=${effect.targetPackage} mode=${coordinator.state.value.mode} previewStart=${coordinator.state.value.previewStartedAtMs}" }
                effects?.render(VisualEffect(effect.level, effect.targetPackage))
                nudge?.setVisible(effect.showNudge, bedtime = effect.context == GuidanceContext.Bedtime)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        markScreenInUseIfUnlocked()
        // The keyboard opening is announced by the keyboard app's own window. Florsent ignores it as
        // a foreground app, but moves the reminder out of the way of typing.
        if (event.packageName?.toString() in ignoredPackages) nudge?.onKeyboardShown()
        val pkg = ForegroundPolicy.resolve(event.packageName, event.className, packageName, ignoredPackages)
        if (pkg == null) {
            DebugLog.d { "window event ignored by policy: pkg=${event.packageName} class=${event.className}" }
            return
        }
        DebugLog.d { "window event pkg=${event.packageName} class=${event.className} -> $pkg" }
        if (ForegroundPolicy.isHandoffEcho(pkg, handoffFrom, handoffAtMs, coordinator.now())) {
            DebugLog.d { "window event ignored as handoff echo: pkg=$pkg class=${event.className}" }
            return
        }
        if (pkg == lastForeground) return
        // A window another app draws over the current one is not a switch (see isAppSwitch). With
        // nothing known yet (service just connected), any app's window is the best guess.
        if (lastForeground != null && pkg != packageName &&
            !ForegroundPolicy.isAppSwitch(event.className, isActivity(pkg, event.className))
        ) {
            DebugLog.d { "window over $lastForeground ignored: pkg=$pkg class=${event.className}" }
            return
        }
        lastForeground = pkg
        coordinator.dispatch(GuidanceEvent.ForegroundChanged(pkg, coordinator.now()))
    }

    /** (package/class) -> isActivity answers; window classes repeat, so each is looked up once. */
    private val activityLookups = HashMap<String, Boolean?>()

    /**
     * True when [className] is one of [pkg]'s activities, false when it is some other window of a
     * package Florsent can see, null when the package is not visible to Florsent.
     */
    private fun isActivity(pkg: String, className: CharSequence?): Boolean? {
        val cls = className?.toString()?.takeIf { it.isNotEmpty() } ?: return null
        val key = "$pkg/$cls"
        if (activityLookups.containsKey(key)) return activityLookups[key]
        val pm = packageManager
        val answer: Boolean? = try {
            @Suppress("DEPRECATION") pm.getActivityInfo(ComponentName(pkg, cls), 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            try {
                @Suppress("DEPRECATION") pm.getPackageInfo(pkg, 0)
                false
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
        if (activityLookups.size >= MAX_ACTIVITY_LOOKUPS) activityLookups.clear()
        activityLookups[key] = answer
        return answer
    }

    /**
     * The unlock may never be announced (see [ScreenPolicy]); every window event re-checks it. Cheap:
     * two system-service reads, and only while the engine still believes the screen is locked.
     */
    private fun markScreenInUseIfUnlocked() {
        if (coordinator.state.value.screenOn) return
        val interactive = power?.isInteractive != false
        val locked = keyguard?.isKeyguardLocked == true
        if (ScreenPolicy.unlockNotYetSeen(engineScreenOn = false, interactive = interactive, keyguardLocked = locked)) {
            DebugLog.d { "screen in use (unlock seen through a window event)" }
            coordinator.dispatch(GuidanceEvent.ScreenChanged(true, coordinator.now()))
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        shutdown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        shutdown()
        scope.cancel()
        super.onDestroy()
    }

    private fun onNudgeAccepted() {
        // Not lastForeground: during the leave grace that is already the next app, while the reminder
        // (and any late window event) still belongs to the watched one.
        handoffFrom = coordinator.state.value.foregroundPackage
        handoffAtMs = coordinator.now()
        fadeSound?.handOffToBreathing()
        coordinator.dispatch(GuidanceEvent.NudgeAccepted(handoffAtMs))
        startActivity(MainActivity.breatheIntent(this))
    }

    /** Called from both onUnbind and onDestroy; only the first call does anything. */
    private fun shutdown() {
        if (isShutDown) return
        DebugLog.d { "service shutdown (overlays released)" }
        isShutDown = true
        if (connected === this) connected = null
        renderJob?.cancel()
        renderJob = null
        effects?.release()
        effects = null
        nudge?.release()
        nudge = null
        fadeSound = null
        if (receiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            receiverRegistered = false
        }
        lastForeground = null
        coordinator.dispatch(GuidanceEvent.ForegroundChanged(null, coordinator.now()))
        coordinator.setServiceRunning(false)
    }

    companion object {
        /** The connected service, so "Back to life" can turn the screen off; null when it is off. */
        @Volatile private var connected: FlorsentAccessibilityService? = null

        /**
         * Turns the screen off (the same as a press of the power button), Android 9 and later. The
         * user asked for it by tapping "Back to life"; false when the service is not running.
         */
        fun lockScreen(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return connected?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
        }

        private const val MAX_ACTIVITY_LOOKUPS = 256

        /** No sound during calls or while the phone is ringing. */
        val CALL_MODES = setOf(AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION, AudioManager.MODE_RINGTONE)
    }
}

package app.florsent.ui.guide

import android.app.Activity
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import app.florsent.util.DebugLog
import app.florsent.util.SystemSettings

/** The system settings pages Florsent sends people to, each with its own floating walkthrough. */
enum class GuideKind {
    /** Turning on Florsent's accessibility service (required). */
    Accessibility,

    /** Do Not Disturb access for the optional true-grayscale finish. */
    ZenAccess,

    /** App info › ⋮ › Allow restricted settings, for APK installs on Android 13+. */
    RestrictedSettings,
}

/**
 * Opens a settings page with a small floating card that shows where to tap next.
 *
 * The card is [GuideActivity] in picture-in-picture mode. PiP is the one floating window an app may
 * show over another app without SYSTEM_ALERT_WINDOW (which Florsent does not have), it is not hidden
 * by the "hide non-system overlays" flag that Settings sets on accessibility pages, it stays on top
 * while Settings moves between sub-pages, and the user can drag it aside or flick it away. When PiP
 * is unavailable (low-RAM phones, or the user turned it off for Florsent) the settings page opens on
 * its own and the in-app steps text is the guide, as before.
 */
object PermissionGuide {

    fun open(context: Context, kind: GuideKind): Boolean {
        val targets = targets(context, kind)
        val activity = context.findActivity()
        // Already on (e.g. the user is checking the setting): just open the page, no walkthrough.
        val needsGuide = isGranted(context, kind) != true
        if (activity != null && needsGuide && isPipAllowed(activity)) {
            val guide = GuideActivity.intent(activity, kind)
            for (target in targets) {
                // Settings first, the guide on top of it: the guide then shrinks into PiP right away
                // and Settings is what fills the screen. Florsent itself is never resumed in between.
                // Settings opens in Florsent's own task, as it always has: with NEW_TASK an existing
                // Settings task would just come back on whatever page it was left on.
                try {
                    activity.startActivities(arrayOf(Intent(target), guide))
                    return true
                } catch (_: ActivityNotFoundException) {
                } catch (e: SecurityException) {
                    DebugLog.d { "guide: cannot open ${target.action}: $e" }
                }
            }
        }
        return SystemSettings.launch(context, *targets.toTypedArray())
    }

    /** Closes the floating guide, e.g. because the user came back to Florsent. */
    fun dismiss() {
        GuideActivity.closeActive()
    }

    /** Whether the permission the guide is about is already granted; null when it cannot be read. */
    fun isGranted(context: Context, kind: GuideKind): Boolean? = when (kind) {
        GuideKind.Accessibility -> SystemSettings.isAccessibilityServiceOn(context)
        GuideKind.ZenAccess -> runCatching {
            context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        }.getOrNull()
        GuideKind.RestrictedSettings -> null
    }

    private fun targets(context: Context, kind: GuideKind): List<Intent> = when (kind) {
        GuideKind.Accessibility -> SystemSettings.accessibilityIntents(context)
        GuideKind.ZenAccess -> SystemSettings.zenAccessIntents()
        GuideKind.RestrictedSettings -> SystemSettings.appInfoIntents(context)
    }

    /** PiP needs the system feature and the per-app "Picture-in-picture" special access left on. */
    fun isPipAllowed(context: Context): Boolean {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return true
        val mode = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                ops.checkOpNoThrow(AppOpsManager.OPSTR_PICTURE_IN_PICTURE, Process.myUid(), context.packageName)
            }
        }.getOrDefault(AppOpsManager.MODE_ALLOWED)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

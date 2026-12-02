package app.florsent.domain

import app.florsent.domain.GuidanceEvent.BreathingCancelled
import app.florsent.domain.GuidanceEvent.BreathingCompleted
import app.florsent.domain.GuidanceEvent.ForegroundChanged
import app.florsent.domain.GuidanceEvent.NudgeAccepted
import app.florsent.domain.GuidanceEvent.NudgeDismissed
import app.florsent.domain.GuidanceEvent.PreviewStarted
import app.florsent.domain.GuidanceEvent.PreviewStopped
import app.florsent.domain.GuidanceEvent.ScreenChanged
import app.florsent.domain.GuidanceEvent.Tick
import java.time.Instant
import java.time.ZoneId

/**
 * Pure state machine for budget tracking and gradual guidance. Every call is deterministic given
 * (state, event, config), which keeps the Android side a thin adapter.
 *
 * @param zone read on every use, so a time-zone change (travel) moves the day boundary right away.
 */
class GuidanceEngine(private val zone: () -> ZoneId = ZoneId::systemDefault) {

    fun reduce(state: GuidanceState, event: GuidanceEvent, config: GuidanceConfig): GuidanceState {
        val now = event.nowMs
        // A departure whose grace has run out happened before this event, even if its tick is late.
        val settled = state.expirePendingForeground(now, config)
        val wasCounting = settled.isCounting(config)

        // Account for the time since the previous event under the *previous* foreground app (and the
        // previous day), then roll over the day.
        var s = settled.rollBedtime(now, config).accumulate(now, config).rollDay(now).expireTimers(now, config)

        s = when (event) {
            is ForegroundChanged -> {
                if (s.isTentativeLeave(event.packageName, config)) {
                    // Hopping between unwatched apps keeps the first deadline.
                    s.copy(pendingForeground = event.packageName, pendingSinceMs = s.pendingSinceMs ?: now)
                } else {
                    val moved = s.resumeEntryRamp(now)
                        .copy(foregroundPackage = event.packageName, pendingForeground = null, pendingSinceMs = null)
                    // Going back to a watched app abandons an unfinished breathing session.
                    if (moved.mode == GuidanceMode.Breathing && moved.isWatched(config)) moved.toTracking(now) else moved
                }
            }
            is ScreenChanged -> (if (event.on) s else s.commitPendingForeground()).copy(screenOn = event.on)
            is Tick -> s
            is NudgeAccepted -> s.copy(
                mode = GuidanceMode.Breathing,
                modeSinceMs = now,
                breathingFromPreview = s.previewStartedAtMs != null,
                previewStartedAtMs = null,
            )
            is NudgeDismissed ->
                if (s.previewStartedAtMs != null) s.copy(previewStartedAtMs = null)
                else s.copy(nudgeSnoozedUntilMs = now + config.nudgeSnoozeMs)
            is BreathingCompleted -> when {
                s.mode == GuidanceMode.Breathing && s.breathingFromPreview -> s.toTracking(now)
                s.mode == GuidanceMode.Breathing -> s.startCooldown(now, config)
                // Breathing started from the home screen while already over budget also earns a rest.
                s.mode == GuidanceMode.Tracking && s.overBudgetMs > 0 -> s.startCooldown(now, config)
                else -> s
            }
            is BreathingCancelled -> if (s.mode == GuidanceMode.Breathing) s.toTracking(now) else s
            is PreviewStarted -> s.copy(previewStartedAtMs = now)
            is PreviewStopped -> s.copy(previewStartedAtMs = null)
        }

        val counting = s.isCounting(config)
        if (!wasCounting && counting) {
            s = s.resetSessionIfStale(now, config).copy(lastWatchedAtMs = now, countingSinceMs = now)
        } else if (!counting && s.countingSinceMs != null) {
            s = s.copy(countingSinceMs = null)
        }
        return s
    }

    fun effect(state: GuidanceState, config: GuidanceConfig, nowMs: Long): GuidanceEffect {
        state.previewStartedAtMs?.let { start ->
            val elapsed = (nowMs - start).coerceAtLeast(0)
            if (elapsed >= config.preview.durationMs) return GuidanceEffect.None
            return GuidanceEffect(
                level = Easing.smoothstep(elapsed.toFloat() / config.preview.fadeMs),
                showNudge = elapsed >= config.preview.nudgeAtMs,
                // Whatever is in front (usually the launcher), so per-app layers can be previewed too.
                targetPackage = state.foregroundPackage,
                isPreview = true,
            )
        }
        if (state.mode != GuidanceMode.Tracking || !state.isCounting(config) || state.overBudgetMs <= 0) {
            return GuidanceEffect.None
        }
        // "✕" means "not now": the screen clears completely (tint, pill and rain) until the pause ends.
        // While a departure is pending the screen stays exactly as it was when the app was left.
        val at = state.pendingSinceMs ?: nowMs
        if (at < state.nudgeSnoozedUntilMs) return GuidanceEffect.None
        val progress = fadeProgress(state, config)
        val entry = entryRamp(state, config, at)
        return GuidanceEffect(
            level = Easing.smoothstep(progress) * entry,
            showNudge = entry >= 1f && progress >= config.nudgeAtProgress,
            targetPackage = state.foregroundPackage,
            isPreview = false,
            context = state.context,
        )
    }

    fun status(state: GuidanceState, config: GuidanceConfig, nowMs: Long): GuidanceStatus {
        val preview = state.previewStartedAtMs
        return when {
            preview != null && nowMs - preview < config.preview.durationMs -> GuidanceStatus.Preview
            state.mode == GuidanceMode.Breathing -> GuidanceStatus.Breathing
            state.mode == GuidanceMode.Cooldown && nowMs < state.cooldownUntilMs ->
                GuidanceStatus.Cooldown(state.cooldownUntilMs)
            state.mode == GuidanceMode.Tracking && state.overBudgetMs > 0 -> GuidanceStatus.Guiding
            else -> GuidanceStatus.Idle
        }
    }

    /** Whether the runtime should send [Tick] events at all. */
    fun needsTick(state: GuidanceState, config: GuidanceConfig): Boolean =
        state.previewStartedAtMs != null || state.pendingSinceMs != null || state.isCounting(config)

    /**
     * How long the runtime may sleep before the next [Tick], or null when nothing is time-dependent
     * (screen off, unwatched app once the leave grace is over). Ticks run every second only while
     * something visibly changes (the fade or the preview); otherwise the runtime sleeps until the next
     * deadline (budget reached, snooze, cooldown or leave grace over), capped at [GuidanceConfig.maxTickIntervalMs]. Usage accounting is
     * exact either way because each tick adds the real elapsed time.
     */
    fun nextTickDelayMs(state: GuidanceState, config: GuidanceConfig, nowMs: Long): Long? {
        if (!needsTick(state, config)) return null
        val toLeave = state.pendingSinceMs?.let {
            (it + config.leaveGraceMs - nowMs).coerceIn(1L, maxOf(1L, config.leaveGraceMs))
        }
        if (state.previewStartedAtMs != null) return minOf(FAST_TICK_MS, toLeave ?: FAST_TICK_MS)
        // Nothing accumulates or moves while a departure is pending; only its deadline matters.
        if (toLeave != null) return toLeave
        val untilDeadline = when (state.mode) {
            GuidanceMode.Cooldown -> state.cooldownUntilMs - nowMs
            GuidanceMode.Breathing -> config.maxTickIntervalMs
            GuidanceMode.Tracking -> when {
                state.overBudgetMs <= 0 -> {
                    val toSession = config.sessionBudgetMs - state.sessionUsedMs
                    val toDaily = maxOf(
                        config.dailyBudgetMs - dailyUsedMs(state, nowMs),
                        config.dailyGraceMs - state.sessionUsedMs,
                    )
                    val toBedtime = config.bedtime?.let { bedtime ->
                        if (state.bedtimeWindowStartMs != null) state.bedtimeThreshold(bedtime) - state.bedtimeUsedMs
                        else BedtimeWindows.next(nowMs, bedtime, zone()).startMs - nowMs
                    } ?: Long.MAX_VALUE
                    minOf(toSession, toDaily, toBedtime)
                }
                // Nothing shows while a dismissed reminder waits, so sleep until it comes back.
                nowMs < state.nudgeSnoozedUntilMs -> state.nudgeSnoozedUntilMs - nowMs
                fadeProgress(state, config) < 1f || entryRamp(state, config, nowMs) < 1f -> return FAST_TICK_MS
                else -> config.maxTickIntervalMs
            }
        }
        return untilDeadline.coerceIn(FAST_TICK_MS, config.maxTickIntervalMs)
    }

    /** Whether a [BreathingCompleted] right now would start a cooldown (mirrors [reduce]). */
    fun completionStartsCooldown(state: GuidanceState): Boolean = when (state.mode) {
        GuidanceMode.Breathing -> !state.breathingFromPreview
        GuidanceMode.Tracking -> state.overBudgetMs > 0
        GuidanceMode.Cooldown -> false
    }

    /**
     * 0..1 build-up since the watched app came back to the front. Leaving the app clears the screen,
     * so coming back starts from a clear screen too and the accumulated level returns over
     * [GuidanceConfig.entryRampMs] rather than appearing at once. A reminder dismissed with "✕"
     * comes back the same way when its pause ends. 1 when the time is unknown.
     */
    fun entryRamp(state: GuidanceState, config: GuidanceConfig, nowMs: Long): Float {
        val since = state.countingSinceMs ?: return 1f
        if (config.entryRampMs <= 0) return 1f
        val start = maxOf(since, state.nudgeSnoozedUntilMs)
        return Easing.smoothstep((nowMs - start).toFloat() / config.entryRampMs)
    }

    fun dailyUsedMs(state: GuidanceState, nowMs: Long): Long =
        if (state.epochDay == epochDay(nowMs)) state.dailyUsedMs else 0

    fun fadeProgress(state: GuidanceState, config: GuidanceConfig): Float =
        if (config.fadeDurationMs <= 0) 1f
        else (state.overBudgetMs.toFloat() / config.fadeDurationMs).coerceIn(0f, 1f)

    /** Tonight's window if [nowMs] is inside one (for the UI). */
    fun bedtimeWindowAt(nowMs: Long, config: GuidanceConfig): BedtimeWindow? =
        config.bedtime?.let { BedtimeWindows.at(nowMs, it, zone()) }

    /** The next window to start after [nowMs] (for the home-screen hint). */
    fun nextBedtimeWindow(nowMs: Long, config: GuidanceConfig): BedtimeWindow? =
        config.bedtime?.let { BedtimeWindows.next(nowMs, it, zone()) }

    private fun epochDay(nowMs: Long): Long =
        Instant.ofEpochMilli(nowMs).atZone(zone()).toLocalDate().toEpochDay()

    /**
     * Rolls forward only. Flying west across midnight (or a small clock correction) briefly shows
     * "yesterday" again; resetting then would hand out a second daily budget. A jump back of more
     * than a day is treated as a real clock reset.
     */
    private fun GuidanceState.rollDay(now: Long): GuidanceState {
        val today = epochDay(now)
        val reset = today > epochDay || today < epochDay - 1
        return if (reset) copy(epochDay = today, dailyUsedMs = 0) else this
    }

    private fun GuidanceState.accumulate(now: Long, config: GuidanceConfig): GuidanceState {
        val last = lastTickAtMs
        val base = copy(lastTickAtMs = now)
        if (last == null || pendingSinceMs != null || !isCounting(config)) return base
        val delta = (now - last).coerceIn(0, config.maxTickGapMs)
        if (delta == 0L) return base

        val daily = dailyUsedMs + delta
        if (mode != GuidanceMode.Tracking) return base.copy(dailyUsedMs = daily, lastWatchedAtMs = now)

        val session = sessionUsedMs + delta
        // Over budget when the session budget is used up, or when the daily budget is used up and
        // this session has had its grace period. Both terms grow 1:1 with usage once positive, so
        // clamping to [0, delta] yields exactly the over-budget share of this step.
        val sessionOver = session - config.sessionBudgetMs
        val dailyOver = minOf(daily - config.dailyBudgetMs, session - config.dailyGraceMs)
        // Bedtime: cumulative use inside tonight's window, counted from the last bedtime quiet time.
        val bedtime = config.bedtime
        val inWindow = bedtime != null && bedtimeWindowStartMs != null
        val bedtimeUsed = if (inWindow) bedtimeUsedMs + delta else bedtimeUsedMs
        val bedtimeOver = if (inWindow) bedtimeUsed - bedtimeThreshold(bedtime) else Long.MIN_VALUE
        val overPortion = maxOf(sessionOver, dailyOver, bedtimeOver).coerceIn(0, delta)
        val next = base.copy(
            dailyUsedMs = daily,
            sessionUsedMs = session,
            overBudgetMs = overBudgetMs + overPortion,
            lastWatchedAtMs = now,
            bedtimeUsedMs = bedtimeUsed,
        )
        return if (overBudgetMs <= 0 && overPortion > 0) next.startFade(inWindow, bedtime) else next
    }

    /**
     * Freezes the context of a fade that just began. Every fade, however many tonight, offers the
     * nudge: a screen that keeps fading with no way into breathing felt broken to testers.
     */
    private fun GuidanceState.startFade(inWindow: Boolean, bedtime: BedtimeConfig?): GuidanceState =
        if (inWindow && bedtime != null) {
            copy(context = GuidanceContext.Bedtime, bedtimeFades = bedtimeFades + 1)
        } else {
            copy(context = GuidanceContext.Day)
        }

    private fun GuidanceState.bedtimeThreshold(bedtime: BedtimeConfig): Long =
        if (bedtimeFades == 0) bedtime.thresholdMs else bedtime.secondThresholdMs

    /** Enters or leaves tonight's window; a new window starts with fresh counters. */
    private fun GuidanceState.rollBedtime(now: Long, config: GuidanceConfig): GuidanceState {
        val key = config.bedtime?.let { BedtimeWindows.at(now, it, zone()) }?.startMs
        return if (key == bedtimeWindowStartMs) this
        else copy(bedtimeWindowStartMs = key, bedtimeUsedMs = 0, bedtimeFades = 0)
    }

    private fun GuidanceState.expireTimers(now: Long, config: GuidanceConfig): GuidanceState {
        var s = sanitizeClock(now, config)
        if (s.mode == GuidanceMode.Cooldown && now >= s.cooldownUntilMs) {
            s = s.copy(mode = GuidanceMode.Tracking, modeSinceMs = now).clearSession()
        }
        if (s.mode == GuidanceMode.Breathing && now - s.modeSinceMs >= config.breathingTimeoutMs) {
            s = s.toTracking(now)
        }
        val preview = s.previewStartedAtMs
        if (preview != null && now - preview >= config.preview.durationMs) {
            s = s.copy(previewStartedAtMs = null)
        }
        return s
    }

    /**
     * Wall-clock deadlines can be stretched by a user moving the clock back. Clamp every deadline to
     * its natural maximum and drop timestamps that lie in the future.
     */
    private fun GuidanceState.sanitizeClock(now: Long, config: GuidanceConfig): GuidanceState {
        var s = this
        val maxCooldown = maxOf(config.cooldownMs, config.bedtime?.cooldownMs ?: 0)
        if (s.cooldownUntilMs > now + maxCooldown) s = s.copy(cooldownUntilMs = now + maxCooldown)
        if (s.nudgeSnoozedUntilMs > now + config.nudgeSnoozeMs) {
            s = s.copy(nudgeSnoozedUntilMs = now + config.nudgeSnoozeMs)
        }
        if (s.modeSinceMs > now) s = s.copy(modeSinceMs = now)
        s.previewStartedAtMs?.let { if (it > now) s = s.copy(previewStartedAtMs = null) }
        return s
    }

    /**
     * Whether [packageName] coming to the front is only a possible departure from the watched app.
     * Another watched app, Florsent itself, and "unknown" (the service stopping) take effect at once.
     */
    private fun GuidanceState.isTentativeLeave(packageName: String?, config: GuidanceConfig): Boolean =
        config.leaveGraceMs > 0 && isCounting(config) && packageName != null &&
            packageName != config.ownPackage && packageName !in config.watchedPackages

    private fun GuidanceState.commitPendingForeground(): GuidanceState =
        if (pendingSinceMs == null) this
        else copy(foregroundPackage = pendingForeground, pendingForeground = null, pendingSinceMs = null)

    /** Also commits when the clock went back, or the app stopped being watched meanwhile. */
    private fun GuidanceState.expirePendingForeground(now: Long, config: GuidanceConfig): GuidanceState {
        val since = pendingSinceMs ?: return this
        val waiting = isCounting(config) && now - since in 0 until config.leaveGraceMs
        return if (waiting) this else commitPendingForeground()
    }

    /** Coming back within the grace: the build-up continues from where it was held, with no jump. */
    private fun GuidanceState.resumeEntryRamp(now: Long): GuidanceState {
        val left = pendingSinceMs ?: return this
        val since = countingSinceMs ?: return this
        val rampStart = maxOf(since, nudgeSnoozedUntilMs)
        return if (rampStart <= left) copy(countingSinceMs = rampStart + (now - left)) else this
    }

    private fun GuidanceState.resetSessionIfStale(now: Long, config: GuidanceConfig): GuidanceState {
        val lastWatched = lastWatchedAtMs ?: return this
        // A last-watched time in the future means the clock went back; treat it as stale.
        val stale = mode == GuidanceMode.Tracking &&
            (now - lastWatched >= config.sessionGapMs || lastWatched > now)
        return if (stale) clearSession() else this
    }

    private fun GuidanceState.clearSession() =
        copy(sessionUsedMs = 0, overBudgetMs = 0, nudgeSnoozedUntilMs = 0)

    private fun GuidanceState.toTracking(now: Long) =
        copy(mode = GuidanceMode.Tracking, modeSinceMs = now, breathingFromPreview = false)

    /** Quiet time; a bedtime fade gets the bedtime length and restarts tonight's counter. */
    private fun GuidanceState.startCooldown(now: Long, config: GuidanceConfig): GuidanceState {
        val bedtime = config.bedtime
        val isBedtime = context == GuidanceContext.Bedtime && bedtime != null
        val length = if (isBedtime) bedtime.cooldownMs else config.cooldownMs
        return clearSession().copy(
            mode = GuidanceMode.Cooldown,
            modeSinceMs = now,
            cooldownUntilMs = now + length,
            breathingFromPreview = false,
            bedtimeUsedMs = if (isBedtime) 0 else bedtimeUsedMs,
        )
    }

    private companion object {
        const val FAST_TICK_MS = 1_000L
    }
}

package app.florsent.service

import app.florsent.data.GuidanceStatePersistence
import app.florsent.domain.GuidanceConfig
import app.florsent.domain.GuidanceEngine
import app.florsent.domain.GuidanceEvent
import app.florsent.domain.GuidanceState
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The coordinator on virtual time: real engine, real tick scheduling, fake persistence. Verifies
 * the battery and storage promises (no polling, throttled writes) as well as restore-on-start.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GuidanceCoordinatorTest {

    private val social = "com.instagram.android"
    private val launcher = "com.sec.android.app.launcher"
    private val config = GuidanceConfig(
        watchedPackages = setOf(social),
        sessionBudgetMs = 5 * MIN,
        dailyBudgetMs = 60 * MIN,
        fadeDurationMs = 2 * MIN,
    )

    private class FakePersistence(var stored: GuidanceState = GuidanceState()) : GuidanceStatePersistence {
        val saves = mutableListOf<GuidanceState>()
        override suspend fun load() = stored
        override suspend fun save(state: GuidanceState) {
            saves += state
            stored = state
        }
    }

    private fun TestScope.coordinator(persistence: FakePersistence = FakePersistence()) = GuidanceCoordinator(
        scope = backgroundScope,
        engine = GuidanceEngine { ZoneOffset.UTC },
        configFlow = MutableStateFlow(config),
        store = persistence,
        clock = { T0 + testScheduler.currentTime },
    )

    private fun TestScope.countStateChanges(c: GuidanceCoordinator): () -> Int {
        var count = 0
        backgroundScope.launch { c.state.collect { count++ } }
        runCurrent()
        val base = count
        return { count - base }
    }

    @Test
    fun `restores persisted usage and replays events sent before loading`() = runTest {
        val persisted = GuidanceState(epochDay = DAY_INDEX, dailyUsedMs = 7 * MIN)
        val c = coordinator(FakePersistence(persisted))
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now())) // before the load completes
        runCurrent()

        assertEquals(7 * MIN, c.state.value.dailyUsedMs)
        assertEquals(social, c.state.value.foregroundPackage)
    }

    @Test
    fun `under budget it sleeps in long intervals instead of ticking every second`() = runTest {
        val c = coordinator()
        runCurrent()
        val changes = countStateChanges(c)
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(4 * MIN)
        runCurrent()

        assertTrue("about 4 min / 15 s, got ${changes()}", changes() in 10..25)
        val used = c.state.value.sessionUsedMs
        assertTrue("usage still counted exactly up to the last tick, got $used", used in (4 * MIN - 15_000)..(4 * MIN))
    }

    @Test
    fun `while fading it ticks every second and reaches full guidance with the nudge`() = runTest {
        val c = coordinator()
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(5 * MIN + 10_000)
        runCurrent()
        val changes = countStateChanges(c)
        advanceTimeBy(30_000)
        runCurrent()
        assertTrue("about 30 ticks in 30 s, got ${changes()}", changes() in 25..35)
        assertTrue(c.effect.value.level > 0f)

        advanceTimeBy(2 * MIN)
        runCurrent()
        assertEquals(1f, c.effect.value.level, 0.0001f)
        assertTrue(c.effect.value.showNudge)
        assertEquals(social, c.effect.value.targetPackage)
    }

    @Test
    fun `with the screen off nothing runs at all`() = runTest {
        val persistence = FakePersistence()
        val c = coordinator(persistence)
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(1 * MIN)
        c.dispatch(GuidanceEvent.ScreenChanged(false, c.now()))
        runCurrent()
        val state = c.state.value
        val saves = persistence.saves.size
        val changes = countStateChanges(c)

        advanceTimeBy(60 * MIN)
        runCurrent()

        assertEquals(0, changes())
        assertEquals(state, c.state.value)
        assertEquals("no writes while idle", saves, persistence.saves.size)
    }

    @Test
    fun `writes are throttled while counting but immediate when counting stops`() = runTest {
        val persistence = FakePersistence()
        val c = coordinator(persistence)
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(10 * MIN)
        runCurrent()
        assertTrue("at most one routine write per 30 s, got ${persistence.saves.size}", persistence.saves.size <= 22)

        c.dispatch(GuidanceEvent.ScreenChanged(false, c.now()))
        runCurrent()
        assertEquals("screen-off is saved right away", c.state.value.dailyUsedMs, persistence.saves.last().dailyUsedMs)
        assertEquals("transient fields are not persisted", null, persistence.saves.last().foregroundPackage)
    }

    @Test
    fun `mode changes are saved immediately`() = runTest {
        val persistence = FakePersistence()
        val c = coordinator(persistence)
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(6 * MIN)
        c.dispatch(GuidanceEvent.NudgeAccepted(c.now()))
        runCurrent()
        assertEquals(app.florsent.domain.GuidanceMode.Breathing, persistence.saves.last().mode)
    }

    @Test
    fun `the leave grace runs one tick, then nothing at all`() = runTest {
        val c = coordinator()
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(6 * MIN)
        runCurrent()
        val effect = c.effect.value
        assertTrue(effect.level > 0f)

        c.dispatch(GuidanceEvent.ForegroundChanged(launcher, c.now()))
        advanceTimeBy(1_999)
        runCurrent()
        assertEquals("unchanged during the grace", effect, c.effect.value)
        assertEquals(social, c.state.value.foregroundPackage)

        advanceTimeBy(1)
        runCurrent()
        assertEquals(launcher, c.state.value.foregroundPackage)
        assertEquals(0f, c.effect.value.level, 0f)

        val changes = countStateChanges(c)
        advanceTimeBy(60 * MIN)
        runCurrent()
        assertEquals("zero polling afterwards", 0, changes())
    }

    @Test
    fun `coming back within the grace keeps one unbroken usage record and an unbroken effect`() = runTest {
        val c = coordinator()
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(7 * MIN)
        runCurrent()
        // What the usage log and the effect layers see.
        val recorded = mutableListOf<String?>()
        val levels = mutableListOf<Float>()
        backgroundScope.launch {
            c.state.collect { recorded += if (it.isCounting(config)) it.foregroundPackage else null }
        }
        backgroundScope.launch { c.effect.collect { levels += it.level } }
        runCurrent()

        c.dispatch(GuidanceEvent.ForegroundChanged(launcher, c.now()))
        advanceTimeBy(1_500)
        runCurrent()
        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(5_000)
        runCurrent()

        assertEquals(setOf<String?>(social), recorded.toSet())
        assertEquals(setOf(1f), levels.toSet())
    }

    @Test
    fun `a pending departure is neither saved nor restored`() = runTest {
        val persistence = FakePersistence(
            GuidanceState(epochDay = DAY_INDEX, pendingForeground = launcher, pendingSinceMs = T0),
        )
        val c = coordinator(persistence)
        runCurrent()
        assertEquals(null, c.state.value.pendingForeground)
        assertEquals(null, c.state.value.pendingSinceMs)

        c.dispatch(GuidanceEvent.ForegroundChanged(social, c.now()))
        advanceTimeBy(6 * MIN)
        c.dispatch(GuidanceEvent.ForegroundChanged(launcher, c.now()))
        // A mode change saves immediately, in the middle of the grace.
        c.dispatch(GuidanceEvent.NudgeAccepted(c.now()))
        runCurrent()
        assertEquals(launcher, c.state.value.pendingForeground)
        assertEquals(app.florsent.domain.GuidanceMode.Breathing, persistence.saves.last().mode)
        assertTrue(persistence.saves.all { it.pendingForeground == null && it.pendingSinceMs == null })
    }

    @Test
    fun `service running flag`() = runTest {
        val c = coordinator()
        assertFalse(c.serviceRunning.value)
        c.setServiceRunning(true)
        assertTrue(c.serviceRunning.value)
    }

    private companion object {
        const val MIN = 60_000L
        const val DAY_INDEX = 20454L
        const val T0 = DAY_INDEX * 86_400_000L + 9 * 60 * MIN
    }
}

package io.github.grapedjuice.ytmrs.ui.ayana

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AyanaPomodoroStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clear() {
        context.getSharedPreferences("ayana_pomodoro", Context.MODE_PRIVATE).edit().clear().commit()
        AyanaPomodoroStore.resetForTest()
    }

    @Test
    fun persistsRunningCountdownAndCompletedSessionsAcrossReload() {
        val startWall = 1_700_000_000_000L
        val active = PomodoroState(
            preset = PomodoroPreset.Deep,
            phase = PomodoroPhase.Focus,
            remainingSec = 1200,
            running = true,
            completedSessions = 2,
            endElapsedMs = 50_000L + 1_200_000L,
        )
        AyanaPomodoroStore.update(context, active, nowWallMs = startWall)

        // Simulate overlay close + cold reload 10 seconds later
        AyanaPomodoroStore.resetForTest()
        AyanaPomodoroStore.init(context, nowElapsedMs = 80_000L, nowWallMs = startWall + 10_000L)
        val restored = AyanaPomodoroStore.state.value
        assertEquals(PomodoroPreset.Deep, restored.preset)
        assertEquals(PomodoroPhase.Focus, restored.phase)
        assertEquals(2, restored.completedSessions)
        assertTrue(restored.running)
        assertEquals(1190, restored.remainingSec)
    }

    @Test
    fun advancesToBreakPausedWhenFocusFinishedWhileClosed() {
        val startWall = 1_700_000_000_000L
        val finishing = PomodoroState(
            preset = PomodoroPreset.Sprint,
            phase = PomodoroPhase.Focus,
            remainingSec = 30,
            running = true,
            completedSessions = 1,
        )
        AyanaPomodoroStore.update(context, finishing, nowWallMs = startWall)

        AyanaPomodoroStore.resetForTest()
        AyanaPomodoroStore.init(context, nowElapsedMs = 100_000L, nowWallMs = startWall + 60_000L)
        val restored = AyanaPomodoroStore.state.value
        assertEquals(PomodoroPhase.Break, restored.phase)
        assertEquals(2, restored.completedSessions)
        assertFalse(restored.running)
        assertEquals(PomodoroPreset.Sprint.breakMin * 60, restored.remainingSec)
    }
}

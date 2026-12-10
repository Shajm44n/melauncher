package io.shah.spaceslauncher.control

import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.FakeEffects
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SpaceControllerTest {
    private val store = FakeConfigRepository(Presets.initialConfig(setOf("work", "focus"), ThemeId.MONO))
    private val effects = FakeEffects()
    private val controller = SpaceController(store, effects)

    @Test fun enterCurrentAppliesEffectsWithoutLeaving() = runTest {
        controller.enterCurrent()
        assertEquals(listOf("enter:work"), effects.log)
    }

    @Test fun logsVisitOnSwitch() = runTest {
        SpaceController(store, effects) { 5_000L }.select("focus")
        assertEquals(listOf(io.shah.spaceslauncher.model.SpaceVisit("focus", 5_000L)), store.config.value!!.visits)
    }

    @Test fun sameSpaceSwitchIsNoOp() = runTest {
        assertEquals(null, controller.select("work"))
        assertEquals(emptyList<String>(), effects.log)
    }

    @Test fun editMadeWhileLeavingIsKept() = runTest {
        effects.onLeaveHook = { store.update { it.copy(gestureHintShown = true) } }
        controller.select("focus")
        val c = store.config.value!!
        assertEquals("focus", c.currentId)
        assertEquals(true, c.gestureHintShown)
    }

    @Test fun timeInSpaceSurvivesALauncherRestart() = runTest {
        var now = 1_000_000L
        SpaceController(store, effects) { now }.select("focus")
        now += 80 * 60_000
        SpaceController(store, effects) { now }.select("work") // a new process: new controller
        assertEquals(1_000_000L, effects.enteredAts.last())
    }

    @Test fun switchRemembersWhereYouCameFrom() = runTest {
        val from = store.config.value!!.currentId
        controller.select("focus")
        assertEquals(from, store.config.value!!.previousId)
    }
}

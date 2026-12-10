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

    @Test fun sameSpaceSwitchIsNoOp() = runTest {
        assertEquals(null, controller.select("work"))
        assertEquals(emptyList<String>(), effects.log)
    }
}

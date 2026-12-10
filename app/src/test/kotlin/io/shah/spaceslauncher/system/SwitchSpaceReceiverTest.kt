package io.shah.spaceslauncher.system

import android.content.Intent
import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.FakeEffects
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SwitchSpaceReceiverTest {
    private val store = FakeConfigRepository(Presets.initialConfig(setOf("work", "family", "routine"), ThemeId.GLASS))
    private val effects = FakeEffects()
    private val controller = SpaceController(store, effects)

    private fun intent(id: String?) = Intent(SwitchSpaceReceiver.ACTION).apply { id?.let { putExtra(SwitchSpaceReceiver.EXTRA_ID, it) } }

    @Test fun receiverSwitchesToKnownSpace() = runTest {
        SwitchSpaceReceiver.handle(controller, intent("family"))
        assertEquals("family", store.config.first()!!.currentId)
        assertEquals(listOf("leave:work", "enter:family"), effects.log)
    }

    @Test fun receiverIgnoresUnknownId() = runTest {
        SwitchSpaceReceiver.handle(controller, intent("nope"))
        SwitchSpaceReceiver.handle(controller, intent(null))
        SwitchSpaceReceiver.handle(controller, Intent("other.ACTION").putExtra(SwitchSpaceReceiver.EXTRA_ID, "family"))
        assertEquals("work", store.config.first()!!.currentId)
        assertEquals(emptyList<String>(), effects.log)
    }
}

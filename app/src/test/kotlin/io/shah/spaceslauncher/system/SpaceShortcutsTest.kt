package io.shah.spaceslauncher.system

import android.content.Context
import android.content.pm.ShortcutManager
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SpaceShortcutsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun shortcutsPublishedForSpacesMaxFour() {
        val config = Presets.initialConfig(setOf("work", "family", "routine", "focus", "sleep"), ThemeId.GLASS).copy(currentId = "focus")
        SpaceShortcuts.publish(context, config)
        val shortcuts = context.getSystemService(ShortcutManager::class.java).dynamicShortcuts.sortedBy { it.rank }
        assertEquals(4, shortcuts.size)
        assertEquals("Focus", shortcuts.first().shortLabel)
        shortcuts.forEach {
            assertEquals(SwitchSpaceReceiver.ACTION, it.intent!!.action)
            assertEquals(it.id, it.intent!!.getStringExtra(SwitchSpaceReceiver.EXTRA_ID))
        }
    }
}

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
        SpaceShortcuts.publish(context, config, token = "t")
        val shortcuts = context.getSystemService(ShortcutManager::class.java).dynamicShortcuts.sortedBy { it.rank }
        assertEquals(4, shortcuts.size)
        assertEquals("Focus", shortcuts.first().shortLabel)
        shortcuts.forEach {
            assertEquals(SwitchSpaceReceiver.ACTION, it.intent!!.action)
            assertEquals(it.id, it.intent!!.getStringExtra(SwitchSpaceReceiver.EXTRA_ID))
        }
    }

    @Test fun shortcutIntentsCarryTokenAndOnlyTokenedIntentsSwitch() {
        val config = Presets.initialConfig(setOf("work", "focus"), ThemeId.GLASS)
        SpaceShortcuts.publish(context, config, token = "secret")
        val intent = context.getSystemService(ShortcutManager::class.java).dynamicShortcuts.first().intent!!
        assertEquals("secret", intent.getStringExtra(SpaceShortcuts.EXTRA_TOKEN))
        assertEquals("work", SpaceShortcuts.spaceIdFrom(intent, "secret"))
        // Another app can build the same intent but not the token.
        val forged = android.content.Intent(SwitchSpaceReceiver.ACTION).putExtra(SwitchSpaceReceiver.EXTRA_ID, "focus")
        assertEquals(null, SpaceShortcuts.spaceIdFrom(forged, "secret"))
        assertEquals(null, SpaceShortcuts.spaceIdFrom(android.content.Intent(forged).putExtra(SpaceShortcuts.EXTRA_TOKEN, "guess"), "secret"))
    }

    @Test fun publishSurvivesBadSpaceNames() {
        val config = Presets.initialConfig(setOf("work"), ThemeId.GLASS).let { c -> c.copy(spaces = c.spaces.map { it.copy(name = "") }) }
        SpaceShortcuts.publish(context, config, token = "t") // must not throw
    }

    @Test fun shortcutReopenedFromRecentsDoesNotSwitchAgain() {
        val intent = android.content.Intent(SwitchSpaceReceiver.ACTION).putExtra(SwitchSpaceReceiver.EXTRA_ID, "focus")
            .putExtra(SpaceShortcuts.EXTRA_TOKEN, "t").addFlags(android.content.Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertEquals(null, SpaceShortcuts.spaceIdFrom(intent, "t"))
    }
}

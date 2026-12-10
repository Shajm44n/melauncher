package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSpaceTest {
    private fun preset(id: String) = Presets.builtIn().first { it.id == id }

    /** "Family" reads badly to people without one; the Space is now Home, with a warm look of its own. */
    @Test fun familyPresetIsNowHomeInTheHearthLook() {
        val home = preset("family")
        assertEquals("Home", home.name)
        assertEquals(ThemeId.HEARTH, home.theme)
    }

    private val v2 = Presets.initialConfig(setOf("work", "family")).let { c ->
        c.copy(schema = 2, spaces = c.spaces.map { if (it.id == "family") it.copy(name = "Family", theme = ThemeId.GLASS) else it })
    }

    @Test fun upgradeRenamesFamilyAndGivesItTheHearthLook() {
        val home = Migrations.upgrade(v2).spaces.first { it.id == "family" }
        assertEquals("Home", home.name)
        assertEquals(ThemeId.HEARTH, home.theme)
    }

    @Test fun upgradeKeepsANameAndLookTheUserChose() {
        val mine = v2.copy(spaces = v2.spaces.map { if (it.id == "family") it.copy(name = "The Khans", theme = ThemeId.FROST) else it })
        val home = Migrations.upgrade(mine).spaces.first { it.id == "family" }
        assertEquals("The Khans", home.name)
        assertEquals(ThemeId.FROST, home.theme)
    }

    @Test fun widgetsShowInLivelyLooksNotInTheCalmOnes() {
        for (t in listOf(ThemeId.HEARTH, ThemeId.GLASS, ThemeId.FROST, ThemeId.MONO, ThemeId.ART)) {
            assertTrue(t.name, Space("x", "X", t).showsWidgets)
        }
        assertFalse(Space("x", "X", ThemeId.BLACK).showsWidgets)
        assertFalse(Space("x", "X", ThemeId.NIGHT).showsWidgets)
    }

    @Test fun photosAndWidgetsSurviveASaveAndLoad() {
        val c = Presets.initialConfig(setOf("family")).let { c ->
            c.copy(spaces = c.spaces.map { it.copy(photos = listOf("a.jpg", "b.jpg"), widgets = listOf(WidgetRef(7, "com.x/.Clock", 180))) })
        }
        val back = ConfigJson.format.decodeFromString(LauncherConfig.serializer(), ConfigJson.format.encodeToString(LauncherConfig.serializer(), c))
        assertEquals(listOf("a.jpg", "b.jpg"), back.spaces.first().photos)
        assertEquals(WidgetRef(7, "com.x/.Clock", 180), back.spaces.first().widgets.single())
    }
}

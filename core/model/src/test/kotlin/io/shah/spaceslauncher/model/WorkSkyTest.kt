package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home keeps its real photos for the time of day; Work gets Home's drawn sky, which follows the hour. */
class WorkSkyTest {
    private fun preset(id: String) = Presets.builtIn().first { it.id == id }

    @Test fun homeShowsRealPhotosForTheTimeOfDay() {
        assertTrue(preset("family").timePhotos)
        assertTrue(preset("family").showsTimePhotos)
    }

    @Test fun workShowsTheDrawnSkyNotPhotos() {
        assertFalse(preset("work").timePhotos)
        assertFalse(preset("work").showsTimePhotos)
        assertTrue(preset("work").showsDrawnSky)
    }

    @Test fun onlyTheHearthLookShowsTimePhotos() {
        for (t in ThemeId.entries) assertEquals(t.name, t == ThemeId.HEARTH, Space("x", "X", t, timePhotos = true).showsTimePhotos)
    }

    @Test fun onlyTheMonochromeLookTakesTheDrawnSky() {
        for (t in ThemeId.entries) assertEquals(t.name, t == ThemeId.MONO, Space("x", "X", t, drawnSky = true).showsDrawnSky)
    }

    @Test fun aNewSpaceStartsWithNeither() {
        assertFalse(Space("x", "X", ThemeId.MONO).showsDrawnSky)
        assertFalse(Space("x", "X", ThemeId.HEARTH).showsTimePhotos)
    }

    @Test fun yourOwnPhotosWin() = assertFalse(Space("x", "X", ThemeId.HEARTH, photos = listOf("a.jpg"), timePhotos = true).showsTimePhotos)

    /** Both the old config (schema 3) and the one that briefly moved the photos to Work (schema 4) end the same way. */
    @Test fun upgradeGivesHomeItsPhotosAndWorkTheSky() {
        for (schema in listOf(3, 4)) {
            val old = Presets.initialConfig(setOf("work", "family")).let { c ->
                c.copy(schema = schema, spaces = c.spaces.map { it.copy(timePhotos = (it.id == "work") == (schema == 4), drawnSky = false) })
            }
            val up = Migrations.upgrade(old).spaces.associateBy { it.id }
            assertTrue("$schema", up.getValue("family").timePhotos)
            assertFalse("$schema", up.getValue("work").timePhotos)
            assertTrue("$schema", up.getValue("work").drawnSky)
        }
    }

    @Test fun upgradeLeavesWorkAloneWhenTheUserGaveItAnotherLook() {
        val old = Presets.initialConfig(setOf("work")).let { c -> c.copy(schema = 3, spaces = c.spaces.map { it.copy(theme = ThemeId.BLACK, drawnSky = false) }) }
        assertFalse(Migrations.upgrade(old).spaces.single().drawnSky)
    }

    /** The file an older version wrote: no drawnSky key at all, schema 3. Read back, Work gets the sky. */
    @Test fun anOlderSavedFileGivesWorkTheSky() {
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), Presets.initialConfig(setOf("work", "family")))
            .replace(Regex("\"drawnSky\"\\s*:\\s*(true|false)\\s*,?"), "")
            .replace(Regex("\"schema\"\\s*:\\s*\\d+"), "\"schema\":3")
        assertFalse(json.contains("drawnSky"))
        val up = Migrations.upgrade(ConfigJson.format.decodeFromString(LauncherConfig.serializer(), json))
        assertTrue(up.spaces.first { it.id == "work" }.showsDrawnSky)
        assertEquals(LauncherConfig.SCHEMA, up.schema)
    }
}

package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Real photos for the time of day belong to Work now; Home keeps its drawn scene and your own photos. */
class WorkPhotosTest {
    private fun preset(id: String) = Presets.builtIn().first { it.id == id }

    @Test fun workShowsRealPhotosForTheTimeOfDay() {
        assertTrue(preset("work").timePhotos)
        assertTrue(preset("work").showsTimePhotos)
    }

    @Test fun homeNoLongerDoes() {
        assertFalse(preset("family").timePhotos)
        assertFalse(preset("family").showsTimePhotos)
    }

    @Test fun aNewSpaceStartsWithout() = assertFalse(Space("x", "X", ThemeId.MONO).timePhotos)

    @Test fun onlyTheMonochromeAndHearthLooksShowThem() {
        for (t in ThemeId.entries) {
            val shows = Space("x", "X", t, timePhotos = true).showsTimePhotos
            assertEquals(t.name, t == ThemeId.MONO || t == ThemeId.HEARTH, shows)
        }
    }

    @Test fun yourOwnPhotosWin() = assertFalse(Space("x", "X", ThemeId.HEARTH, photos = listOf("a.jpg"), timePhotos = true).showsTimePhotos)

    private val v3 = Presets.initialConfig(setOf("work", "family")).let { c ->
        c.copy(schema = 3, spaces = c.spaces.map { it.copy(timePhotos = it.id == "family") })
    }

    @Test fun upgradeMovesTheTimeOfDayPhotosFromHomeToWork() {
        val up = Migrations.upgrade(v3).spaces.associateBy { it.id }
        assertTrue(up.getValue("work").timePhotos)
        assertFalse(up.getValue("family").timePhotos)
    }

    @Test fun upgradeLeavesWorkAloneWhenTheUserGaveItAnotherLook() {
        val mine = v3.copy(spaces = v3.spaces.map { if (it.id == "work") it.copy(theme = ThemeId.BLACK) else it })
        assertFalse(Migrations.upgrade(mine).spaces.first { it.id == "work" }.timePhotos)
    }
}

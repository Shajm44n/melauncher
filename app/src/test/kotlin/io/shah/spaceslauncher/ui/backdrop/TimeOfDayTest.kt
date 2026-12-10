package io.shah.spaceslauncher.ui.backdrop

import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimeOfDayTest {
    @Test fun eachPartOfTheDayHasItsPhoto() {
        assertEquals(TimeOfDay.NIGHT, TimeOfDay.at(4.9f))
        assertEquals(TimeOfDay.MORNING, TimeOfDay.at(5f))
        assertEquals(TimeOfDay.MORNING, TimeOfDay.at(10.7f))
        assertEquals(TimeOfDay.AFTERNOON, TimeOfDay.at(11f))
        assertEquals(TimeOfDay.EVENING, TimeOfDay.at(16f))
        assertEquals(TimeOfDay.DUSK, TimeOfDay.at(18.5f))
        assertEquals(TimeOfDay.NIGHT, TimeOfDay.at(20.5f))
        assertEquals(TimeOfDay.NIGHT, TimeOfDay.at(23.9f))
    }

    @Test fun photosAreBundledAssets() {
        assertEquals("asset:hearth/dusk.jpg", TimeOfDay.DUSK.photo)
    }

    @Test fun homeGetsThePhotoForNowWorkDoesNot() {
        val home = Space("family", "Home", ThemeId.HEARTH, timePhotos = true)
        assertEquals("asset:hearth/afternoon.jpg", timePhotoFor(home, 14f))
        assertNull(timePhotoFor(home.copy(timePhotos = false), 14f))
        assertNull(timePhotoFor(Space("work", "Work", ThemeId.MONO, timePhotos = true), 14f))
    }
}

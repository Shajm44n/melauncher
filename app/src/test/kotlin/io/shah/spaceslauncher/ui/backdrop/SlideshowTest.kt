package io.shah.spaceslauncher.ui.backdrop

import org.junit.Assert.assertEquals
import org.junit.Test

class SlideshowTest {
    @Test fun eachPhotoHoldsThenFadesIntoTheNext() {
        val start = slideAt(0f, 3)
        assertEquals(0, start.current); assertEquals(1, start.next); assertEquals(0f, start.mix, 0f)
        val fading = slideAt(Slideshow.HOLD - Slideshow.FADE / 2, 3)
        assertEquals(0, fading.current); assertEquals(0.5f, fading.mix, 0.01f)
        assertEquals(1, slideAt(Slideshow.HOLD + 0.1f, 3).current)
    }

    @Test fun theLastPhotoFadesBackToTheFirst() {
        val last = slideAt(Slideshow.HOLD * 3 - 0.1f, 3)
        assertEquals(2, last.current); assertEquals(0, last.next)
        assertEquals(0, slideAt(Slideshow.HOLD * 3 + 0.1f, 3).current)
    }

    @Test fun oneLonePhotoNeverFades() {
        val s = slideAt(Slideshow.HOLD - 0.1f, 1)
        assertEquals(0, s.current); assertEquals(0f, s.mix, 0f)
    }

    @Test fun thePhotoSlowlyZoomsWhileItShows() {
        assertEquals(0f, slideAt(0f, 2).progress, 0f)
        assertEquals(0.5f, slideAt(Slideshow.HOLD / 2, 2).progress, 0.01f)
    }

    /** One photo breathes in and out slowly instead of snapping back to the start. */
    @Test fun oneLonePhotoZoomsSmoothlyWithoutJumping() {
        for (t in listOf(Slideshow.HOLD, 20f, 37.3f)) {
            assertEquals(slideAt(t - 0.05f, 1).progress, slideAt(t + 0.05f, 1).progress, 0.01f)
        }
        assertEquals(0f, slideAt(0f, 1).progress, 0.001f)
        assertEquals(1f, slideAt(Slideshow.BREATH / 2, 1).progress, 0.001f)
    }
}

package io.shah.spaceslauncher.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizesTest {
    /** Android's grid: n cells take 70n − 30 dp, so a widget asking for 110 dp needs 2 cells. */
    @Test fun cellsFollowAndroidsGrid() {
        assertEquals("2 × 1", WidgetSizes.cells(110, 40))
        assertEquals("4 × 2", WidgetSizes.cells(250, 110))
        assertEquals("1 × 1", WidgetSizes.cells(0, 0))
    }

    @Test fun startingHeightIsWhatTheWidgetAsksForWithinLimits() {
        assertEquals(WidgetSizes.SMALL, WidgetSizes.startHeight(40))
        assertEquals(180, WidgetSizes.startHeight(180))
        assertEquals(WidgetSizes.LARGE, WidgetSizes.startHeight(900))
    }

    @Test fun sizeStepsCycleSmallMediumLarge() {
        assertEquals(WidgetSizes.MEDIUM, WidgetSizes.next(WidgetSizes.SMALL))
        assertEquals(WidgetSizes.LARGE, WidgetSizes.next(WidgetSizes.MEDIUM))
        assertEquals(WidgetSizes.SMALL, WidgetSizes.next(WidgetSizes.LARGE))
        assertEquals(WidgetSizes.LARGE, WidgetSizes.next(200))
        assertEquals("Medium", WidgetSizes.name(WidgetSizes.MEDIUM))
    }
}

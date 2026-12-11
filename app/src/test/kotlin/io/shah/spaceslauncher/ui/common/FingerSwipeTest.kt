package io.shah.spaceslauncher.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FingerSwipeTest {
    @get:Rule val compose = createComposeRule()
    private var next = 0
    private var previous = 0

    private fun setUp(enabled: Boolean = true, fingers: Int = 3) = compose.setContent {
        Box(Modifier.fillMaxSize().testTag("home").fingerSwipe(fingers, enabled, onLeft = { next++ }, onRight = { previous++ }))
    }

    /** Puts [fingers] pointers down, moves each by (dxDp, dyDp) in 10 steps, lifts them. */
    private fun swipe(fingers: Int, dxDp: Float, dyDp: Float) = compose.onNodeWithTag("home").performTouchInput {
        val start = List(fingers) { Offset(centerX - 100f + it * 100f, centerY) }
        start.forEachIndexed { id, p -> down(id, p) }
        repeat(10) {
            for (id in 0 until fingers) updatePointerBy(id, Offset(dxDp.dp.toPx() / 10, dyDp.dp.toPx() / 10))
            move()
        }
        for (id in 0 until fingers) up(id)
    }

    @Test fun threeFingerLeftCallsNext() {
        setUp(); swipe(3, -120f, 0f)
        assertEquals(1, next); assertEquals(0, previous)
    }

    @Test fun threeFingerRightCallsPrevious() {
        setUp(); swipe(3, 120f, 10f)
        assertEquals(0, next); assertEquals(1, previous)
    }

    @Test fun twoFingersDoNothingWhenThreeAreSet() {
        setUp(); swipe(2, -120f, 0f)
        assertEquals(0, next + previous)
    }

    @Test fun twoFingerLeftCallsNext() {
        setUp(fingers = 2); swipe(2, -120f, 0f)
        assertEquals(1, next); assertEquals(0, previous)
    }

    @Test fun twoFingerRightCallsPrevious() {
        setUp(fingers = 2); swipe(2, 120f, 10f)
        assertEquals(1, previous)
    }

    @Test fun threeFingersDoNothingWhenTwoAreSet() {
        setUp(fingers = 2); swipe(3, -120f, 0f)
        assertEquals(0, next + previous)
    }

    @Test fun mostlyVerticalDoesNothing() {
        setUp(); swipe(3, -90f, -60f)
        assertEquals(0, next + previous)
    }

    @Test fun shortSwipeDoesNothing() {
        setUp(); swipe(3, -60f, 0f)
        assertEquals(0, next + previous)
    }

    @Test fun disabledDoesNothing() {
        setUp(enabled = false); swipe(3, -120f, 0f)
        assertEquals(0, next + previous)
    }
}

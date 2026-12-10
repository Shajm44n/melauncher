package io.shah.spaceslauncher.ui.firstrun

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class FirstRunTest {
    @get:Rule val compose = createComposeRule()
    private var homeRequests = 0
    private var finished: Set<String>? = null

    private fun show() = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
            FirstRunScreen(onRequestHome = { homeRequests++ }, onFinish = { s -> finished = s })
        }
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")

    @Test fun nextDisabledWithNoSpaces() {
        show()
        compose.onNodeWithText("Skip").performClick()
        listOf("Work", "Family", "Daily routine", "Focus", "Sleep").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test fun finishingSavesChosenSpaces() {
        show()
        shot("firstrun_1_home")
        compose.onNodeWithText("Make Spaces your Home").performClick()
        compose.onNodeWithText("Sleep").performClick()
        shot("firstrun_2_spaces")
        compose.onNodeWithText("Next").performClick()
        shot("firstrun_3_look")
        // Each chosen Space is shown in its own look; Sleep was unticked.
        compose.onNodeWithContentDescription("Work, Monochrome icons").assertExists()
        compose.onNodeWithContentDescription("Family, Glass").assertExists()
        compose.onNodeWithContentDescription("Sleep, Black text").assertDoesNotExist()
        compose.onNodeWithText("Start").performClick()
        assertEquals(setOf("work", "family", "routine", "focus"), finished)
    }

    @Test fun noPermissionIntentsLaunched() {
        show()
        compose.onNodeWithText("Make Spaces your Home").performClick()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Start").performClick()
        // The only thing first run asks the system for is the Home role, once.
        assertEquals(1, homeRequests)
        assertEquals(5, finished!!.size)
    }
}

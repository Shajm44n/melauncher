package io.shah.spaceslauncher.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.analytics.Event
import io.shah.spaceslauncher.ui.common.FormTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = io.shah.spaceslauncher.ui.S23)
class UsageSharingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun sharingAsksWithDisclosureFirstThenShowsWhatsWaiting() {
        var on by mutableStateOf(false)
        var resets = 0
        compose.setContent {
            FormTheme {
                androidx.compose.foundation.layout.Column {
                    UsageSharingSection(Sharing(on, configured = true, pending = { listOf(Event("app_opened", mapOf("surface" to "home", "style" to "list"))) }, setOn = { on = it }, resetId = { resets++ }))
                }
            }
        }
        compose.onNodeWithText("Share anonymous usage stats").performClick()
        compose.onNodeWithText("Never sent: which apps you have or open", substring = true).assertExists()
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        assertEquals(false, on)
        compose.onNodeWithText("Share anonymous usage stats").performClick()
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).onLast().captureRoboImage("build/outputs/roborazzi/settings_sharing_disclosure.png")
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()
        assertEquals(true, on)
        compose.onNodeWithText("See what's waiting to be sent").performClick()
        compose.onNodeWithText("app_opened · surface=home, style=list").assertExists()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("Reset my analytics ID").performClick()
        assertEquals(1, resets)
        compose.onNodeWithText("Share anonymous usage stats").performClick()
        compose.waitForIdle()
        assertEquals(false, on)
    }

    @Test fun buildWithoutKeySaysNothingLeaves() {
        compose.setContent { FormTheme { androidx.compose.foundation.layout.Column { UsageSharingSection(Sharing(true, configured = false, pending = { emptyList() }, setOn = {}, resetId = {})) } } }
        compose.onNodeWithText("Sending isn't set up in this build", substring = true).assertExists()
    }
}

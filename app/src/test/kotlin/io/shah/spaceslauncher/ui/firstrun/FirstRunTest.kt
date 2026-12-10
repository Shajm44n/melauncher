package io.shah.spaceslauncher.ui.firstrun

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.apps.FakeAppSource
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.AppRef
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
    private var usageRequests = 0
    private var finished: Pair<Set<String>, Map<String, List<AppRef>>>? = null
    private val slack = FakeAppSource.app("Slack", "com.slack")
    private val gmail = FakeAppSource.app("Gmail", "com.gmail")

    private fun show(access: Boolean = false, sorted: Map<String, List<InstalledApp>> = emptyMap()) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) {
            FirstRunScreen(
                onRequestHome = { homeRequests++ }, hasUsageAccess = { access }, onRequestUsage = { usageRequests++ },
                sortApps = { sorted }, onFinish = { s, p -> finished = s to p },
            )
        }
    }

    /** The sorted step loads off the main thread, which the test clock doesn't wait for. */
    private fun waitFor(text: String) = compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun shot(name: String) { compose.waitForIdle(); compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png") }

    @Test fun nextDisabledWithNoSpaces() {
        show()
        compose.onNodeWithText("Skip").performClick()
        listOf("Work", "Family", "Daily routine", "Focus", "Sleep").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Next").assertIsNotEnabled()
    }

    @Test fun skippingUsageStillFinishes() {
        show()
        shot("firstrun_1_home")
        compose.onNodeWithText("Make Spaces your Home").performClick()
        compose.onNodeWithText("Sleep").performClick()
        shot("firstrun_2_spaces")
        compose.onNodeWithText("Next").performClick()
        shot("firstrun_3_usage")
        compose.onNodeWithText("Skip").performClick()
        waitFor("Usual apps")
        assertEquals(4, compose.onAllNodesWithText("Usual apps").fetchSemanticsNodes().size)
        compose.onNodeWithText("Looks good").performClick()
        assertEquals(setOf("work", "family", "routine", "focus") to emptyMap<String, List<AppRef>>(), finished)
        assertEquals(1, homeRequests)
        assertEquals(0, usageRequests)
    }

    @Test fun allowOpensUsageSettings() {
        show()
        compose.onNodeWithText("Skip").performClick()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Allow usage access").performClick()
        assertEquals(1, usageRequests)
    }

    @Test fun sortedStepShowsPicks() {
        show(access = true, sorted = mapOf("work" to listOf(slack, gmail)))
        compose.onNodeWithText("Skip").performClick()
        compose.onNodeWithText("Next").performClick()
        compose.onNodeWithText("Your apps, sorted").assertExists()
        waitFor("Slack")
        shot("firstrun_4_sorted")
        compose.onNodeWithText("Looks good").performClick()
        assertEquals(mapOf("work" to listOf(slack.ref, gmail.ref)), finished!!.second)
    }
}

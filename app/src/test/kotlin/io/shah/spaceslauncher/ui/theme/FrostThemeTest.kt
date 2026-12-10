package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.common.dayPercent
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
class FrostThemeTest {
    @get:Rule val compose = createComposeRule()
    private val opened = mutableListOf<InstalledApp>()
    private var picker = 0; private var drawer = 0
    private val actions = object : HomeActions by NoActions {
        override fun onAppTap(app: InstalledApp) { opened += app }
        override fun onOpenPicker() { picker++ }
        override fun onOpenDrawer() { drawer++ }
    }

    private fun show(state: HomeUiState) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW) { HomeHost(state, actions) }
    }

    @Test fun dashboardOfFrostedCards() {
        val state = Sample.state("family", ThemeId.FROST).copy(
            nextAlarmMs = FIXED_NOW + 8 * 3_600_000L,
            notes = listOf(io.shah.spaceslauncher.notify.Note("k", "com.whatsapp", "Mum", "Dinner at 8", FIXED_NOW - 60_000)),
        )
        show(state)
        compose.onNodeWithText("Family").assertIsDisplayed()
        compose.onNodeWithText("${dayPercent(FIXED_NOW)}%").assertIsDisplayed()
        compose.onNodeWithText("of the day").assertIsDisplayed()
        compose.onNodeWithText("Mum").assertIsDisplayed()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/frost_home.png")
        compose.onNodeWithText("Photos").performClick()
        assertEquals(Sample.photos, opened.single())
        compose.onNodeWithText("Family").performClick()
        assertEquals(1, picker)
        compose.onNodeWithTag("frost").performTouchInput { swipeUp() }
        assertEquals(1, drawer)
    }

    @Test fun noPinnedAppsInvitesChoosing() {
        show(Sample.state("focus", ThemeId.FROST))
        compose.onNodeWithText("Choose up to 3 apps for Focus", substring = true).assertIsDisplayed()
    }

    @Test fun dayPercentCountsFromMidnight() {
        val zone = java.time.ZoneId.systemDefault()
        val noon = java.time.LocalDate.of(2026, 12, 10).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(50, dayPercent(noon))
    }
}

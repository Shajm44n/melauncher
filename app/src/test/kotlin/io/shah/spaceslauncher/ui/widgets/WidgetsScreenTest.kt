package io.shah.spaceslauncher.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.WidgetRef
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.FormTheme
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.common.LocalWidgetRenderer
import io.shah.spaceslauncher.ui.common.WidgetRenderer
import io.shah.spaceslauncher.ui.editor.SpaceEditorScreen
import io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Stands in for a real widget: a coloured card with the provider's name. */
private val fakeWidgets = WidgetRenderer { ref, modifier ->
    Box(modifier.background(Color(0xCC2B2140)), contentAlignment = Alignment.Center) {
        Text("Widget ${ref.provider.substringAfterLast('.')}", color = Color.White, fontSize = 22.sp)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class WidgetsScreenTest {
    @get:Rule val compose = createComposeRule()
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private val clock = WidgetRef(7, "com.clock/.Clock", 150)

    private fun home(theme: ThemeId) {
        val s = Sample.state("family", theme)
        compose.setContent {
            CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW, LocalWidgetRenderer provides fakeWidgets) {
                HomeHost(s.copy(space = s.space.copy(widgets = listOf(clock))), NoActions)
            }
        }
    }

    @Test fun widgetsShowOnHome() {
        home(ThemeId.HEARTH)
        compose.onNodeWithText("Widget Clock").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/hearth_widget.png")
    }

    private fun shows(t: ThemeId) { home(t); compose.onRoot().captureRoboImage("build/outputs/roborazzi/widget_${t.name.lowercase()}.png"); compose.onNodeWithText("Widget Clock").assertIsDisplayed() }
    @Test fun glassShowsWidgets() = shows(ThemeId.GLASS)
    @Test fun frostShowsWidgets() = shows(ThemeId.FROST)
    @Test fun monoShowsWidgets() = shows(ThemeId.MONO)
    @Test fun artShowsWidgets() = shows(ThemeId.ART)

    @Test fun calmLooksShowNoWidgets() {
        home(ThemeId.BLACK)
        compose.onNodeWithText("Widget Clock").assertDoesNotExist()
    }

    private fun editor(theme: ThemeId, onAdd: () -> Unit = {}, onRemoved: (Int) -> Unit = {}): FakeConfigRepository {
        val store = FakeConfigRepository(Presets.initialConfig(setOf("work", "family")).let { c ->
            c.copy(spaces = c.spaces.map { if (it.id == "family") it.copy(theme = theme, widgets = listOf(clock)) else it })
        })
        val vm = SpaceEditorViewModel(store, "family")
        compose.setContent {
            FormTheme {
                SpaceEditorScreen(
                    vm, Sample.all, { null }, quietAccess = true, onAllowQuiet = {}, onPickPhoto = {}, onClose = {},
                    onAddWidget = onAdd, onWidgetRemoved = onRemoved, widgetLabel = { "Clock" },
                )
            }
        }
        return store
    }

    @Test fun editorAddsResizesAndRemovesWidgets() {
        var added = 0; var freed = -1
        val store = editor(ThemeId.HEARTH, onAdd = { added++ }, onRemoved = { freed = it })
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Add a widget"))
        compose.onNodeWithText("Add a widget").performClick()
        assertEquals(1, added)
        compose.onNodeWithText("Small").performClick()
        assertEquals(io.shah.spaceslauncher.widgets.WidgetSizes.MEDIUM, store.config.value!!.spaces.first { it.id == "family" }.widgets.single().heightDp)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_widgets.png")
        compose.onNodeWithContentDescription("Remove widget Clock").performClick()
        assertEquals(7, freed)
        assertEquals(emptyList<WidgetRef>(), store.config.value!!.spaces.first { it.id == "family" }.widgets)
    }

    @Test fun editorSaysCalmLooksShowNoWidgets() {
        editor(ThemeId.BLACK)
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Not in this look"))
        compose.onNodeWithText("Add a widget").assertDoesNotExist()
    }

    @Test fun pickerListsWidgetsByApp() {
        var picked: WidgetChoice? = null
        val choices = listOf(
            WidgetChoice("com.clock/.Clock", "Digital clock", "Clock", "2 × 1", 110),
            WidgetChoice("com.weather/.Now", "Today", "Weather", "4 × 2", 180),
            WidgetChoice("com.clock/.World", "World clock", "Clock", "4 × 2", 180),
        )
        compose.setContent { FormTheme { WidgetPickerScreen(choices, onPick = { picked = it }, onClose = {}) } }
        compose.onNodeWithText("WEATHER").assertIsDisplayed()
        compose.onNodeWithText("World clock").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/widget_picker.png")
        compose.onNodeWithText("Today").performClick()
        assertEquals("com.weather/.Now", picked?.provider)
    }
}

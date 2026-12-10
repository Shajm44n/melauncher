package io.shah.spaceslauncher.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.github.takahirom.roborazzi.captureRoboImage
import io.shah.spaceslauncher.ui.FIXED_NOW
import io.shah.spaceslauncher.ui.HomeActions
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeUiState
import io.shah.spaceslauncher.ui.NoActions
import io.shah.spaceslauncher.ui.S23
import io.shah.spaceslauncher.ui.Sample
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalNow
import io.shah.spaceslauncher.ui.common.LocalPhotoLoader
import io.shah.spaceslauncher.ui.common.PhotoLoader
import io.shah.spaceslauncher.model.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Fake "photos": warm portraits drawn in code, so the screenshot shows how real ones sit behind home. */
object FakePhotos : PhotoLoader {
    override suspend fun load(name: String, thumb: Boolean): ImageBitmap {
        val w = if (thumb) 200 else 600; val h = if (thumb) 200 else 1300
        val img = ImageBitmap(w, h)
        val (a, b) = if (name.hashCode() % 2 == 0) Color(0xFF7FB2D9) to Color(0xFFE8C9A0) else Color(0xFFE59A6B) to Color(0xFF6B4A7A)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) {
            drawRect(Brush.verticalGradient(listOf(a, b)))
            drawCircle(Color(0xFFF2D3B8), w * 0.16f, Offset(w * 0.38f, h * 0.52f))
            drawCircle(Color(0xFFD9B08C), w * 0.13f, Offset(w * 0.64f, h * 0.55f))
            drawRect(Color(0xFF4A3A5A), Offset(w * 0.2f, h * 0.62f), Size(w * 0.6f, h * 0.4f))
        }
        return img
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = S23)
class HearthThemeTest {
    @get:Rule val compose = createComposeRule()

    private fun show(state: HomeUiState, actions: HomeActions = NoActions) = compose.setContent {
        CompositionLocalProvider(LocalIconLoader provides Sample.icons, LocalNow provides FIXED_NOW, LocalPhotoLoader provides FakePhotos) {
            HomeHost(state, actions)
        }
    }

    @Test fun homeSpaceUsesTheHearthLook() = assertEquals(ThemeId.HEARTH, Sample.state("family").space.theme)

    @Test fun withoutPhotosItInvitesYourPeople() {
        show(Sample.state("family"))
        compose.onNodeWithText("Good morning").assertIsDisplayed()
        compose.onNodeWithText("Add photos of your people").assertIsDisplayed()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/hearth_home.png")
    }

    @Test fun theInviteOpensThePhotoPicker() {
        var asked = 0
        show(Sample.state("family"), object : HomeActions by NoActions { override fun onAddPhotos() { asked++ } })
        compose.onNodeWithText("Add photos of your people").performClick()
        assertEquals(1, asked)
    }

    @Test fun photosFillTheScreen() {
        val s = Sample.state("family")
        show(s.copy(space = s.space.copy(photos = listOf("a.jpg", "b.jpg"))))
        compose.waitForIdle()
        compose.onNodeWithText("Add photos of your people").assertDoesNotExist()
        compose.onNodeWithText("Good morning").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/hearth_photos.png")
    }
}

package io.shah.spaceslauncher.apps

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import androidx.compose.ui.graphics.asAndroidBitmap
import io.shah.spaceslauncher.apps.FakeAppSource.Companion.app
import io.shah.spaceslauncher.model.Role
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconLoaderTest {
    private val red = ColorDrawable(Color.rgb(220, 30, 40))
    private val dialer = app("Phone", pkg = "com.dialer")
    private val insta = app("Instagram")

    private fun loader() = IconLoader(
        drawables = { red },
        roleOf = { if (it == dialer) Role.PHONE else null },
    )

    @Test fun monoUsesRoleGlyphForRoleApp() = runBlocking {
        val icon = loader().load(dialer, IconStyle.MONO_LINE, 96)
        assertEquals(AppIcon.Glyph(roleGlyph(Role.PHONE)), icon)
    }

    @Test fun monoFallsBackToGreyscaleWhenNoMonochromeLayer() = runBlocking {
        val icon = loader().load(insta, IconStyle.MONO_LINE, 48) as AppIcon.Image
        val bmp = icon.bitmap.asAndroidBitmap()
        var checked = 0
        for (x in 0 until bmp.width step 7) for (y in 0 until bmp.height step 7) {
            val p = bmp.getPixel(x, y)
            if (Color.alpha(p) == 0) continue
            assertTrue(abs(Color.red(p) - Color.green(p)) <= 2 && abs(Color.green(p) - Color.blue(p)) <= 2)
            checked++
        }
        assertTrue("no opaque pixels checked", checked > 0)
    }

    @Test fun fullStyleKeepsColour() = runBlocking {
        val bmp = (loader().load(insta, IconStyle.FULL, 48) as AppIcon.Image).bitmap.asAndroidBitmap()
        val p = bmp.getPixel(24, 24)
        assertTrue(Color.red(p) > Color.green(p) + 50)
    }

    @Test fun cacheReturnsSameInstance() = runBlocking {
        val l = loader()
        assertSame(l.load(insta, IconStyle.MONO_LINE, 48), l.load(insta, IconStyle.MONO_LINE, 48))
    }

    @Test fun changedRoleShowsAtOnceDespiteCache() = runBlocking {
        var role: Role? = Role.CHAT
        val loader = IconLoader(drawables = { red }, roleOf = { role })
        loader.load(insta, IconStyle.MONO_LINE, 96)
        role = Role.MUSIC // the user picked another icon in the editor
        assertEquals(AppIcon.Glyph(roleGlyph(Role.MUSIC)), loader.load(insta, IconStyle.MONO_LINE, 96))
    }

    @Test fun iconFromPackWins() = runBlocking {
        val blue = ColorDrawable(Color.rgb(20, 40, 220))
        val l = IconLoader(drawables = { red }, roleOf = { Role.PHONE }, packIcon = { pack, _ -> if (pack == "com.pack") blue else null })
        val p = (l.load(dialer, IconStyle.MONO_LINE, 48, pack = "com.pack") as AppIcon.Image).bitmap.asAndroidBitmap().getPixel(24, 24)
        assertTrue(Color.blue(p) > Color.red(p) + 50)
    }

    @Test fun appNotInPackKeepsThemeIcon() = runBlocking {
        val l = IconLoader(drawables = { red }, roleOf = { Role.PHONE }, packIcon = { _, _ -> null })
        assertEquals(AppIcon.Glyph(roleGlyph(Role.PHONE)), l.load(dialer, IconStyle.MONO_LINE, 48, pack = "com.pack"))
    }
}

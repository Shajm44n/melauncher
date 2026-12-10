package io.shah.spaceslauncher.apps

import android.util.Xml
import io.shah.spaceslauncher.model.AppRef
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IconPacksTest {
    private val xml = """
        <resources>
          <iconback img1="back" />
          <item component="ComponentInfo{com.whatsapp/com.whatsapp.Main}" drawable="whatsapp" />
          <item component="ComponentInfo{com.slack/com.slack.ui.Home}" drawable="slack" />
          <item component=":LAUNCHER_ACTION_APP_DRAWER" drawable="drawer" />
          <item component="ComponentInfo{broken" drawable="x" />
        </resources>
    """.trimIndent()

    private fun parse() = IconPacks.parseAppFilter(Xml.newPullParser().apply { setInput(StringReader(xml)) })

    @Test fun parsesComponents() {
        assertEquals(mapOf("com.whatsapp/com.whatsapp.Main" to "whatsapp", "com.slack/com.slack.ui.Home" to "slack"), parse())
    }

    @Test fun matchesComponentThenPackage() {
        val map = parse()
        assertEquals("whatsapp", IconPacks.drawableName(map, AppRef("com.whatsapp", "com.whatsapp.Main")))
        assertEquals("slack", IconPacks.drawableName(map, AppRef("com.slack", "com.slack.Other")))
        assertEquals(null, IconPacks.drawableName(map, AppRef("com.other", "a")))
    }
}

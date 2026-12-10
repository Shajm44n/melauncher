package io.shah.spaceslauncher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.Xml
import io.shah.spaceslauncher.model.AppRef
import org.xmlpull.v1.XmlPullParser

/** An installed third-party icon pack (ADW / Nova format). */
data class IconPack(val pkg: String, val label: String)

/** Finds installed icon packs and reads their `appfilter.xml` (component → drawable). */
class IconPacks(context: Context) {
    private val app = context.applicationContext
    private val pm = app.packageManager
    private val filters = mutableMapOf<String, Map<String, String>>()

    fun installed(): List<IconPack> = ACTIONS.flatMap { action ->
        runCatching { pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA) }.getOrDefault(emptyList())
    }.map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .distinctBy { it.first }.map { (pkg, label) -> IconPack(pkg, label) }.sortedBy { it.label.lowercase() }

    /** The pack's icon for [ref], or null if it doesn't cover the app (or the pack is gone). */
    fun drawable(pack: String, ref: AppRef): Drawable? = runCatching {
        val res = pm.getResourcesForApplication(pack)
        val name = drawableName(filterOf(pack), ref) ?: return null
        val id = res.getIdentifier(name, "drawable", pack).takeIf { it != 0 } ?: res.getIdentifier(name, "mipmap", pack).takeIf { it != 0 } ?: return null
        @Suppress("DEPRECATION") res.getDrawable(id, null)
    }.getOrNull()

    @Synchronized private fun filterOf(pack: String): Map<String, String> = filters.getOrPut(pack) {
        runCatching {
            val res = pm.getResourcesForApplication(pack)
            val id = res.getIdentifier("appfilter", "xml", pack)
            if (id != 0) parseAppFilter(res.getXml(id))
            else app.createPackageContext(pack, 0).assets.open("appfilter.xml").use { stream ->
                parseAppFilter(Xml.newPullParser().apply { setInput(stream, null) })
            }
        }.getOrDefault(emptyMap())
    }

    companion object {
        private val ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME", "com.teslacoilsw.launcher.THEME")
        private val COMPONENT = Regex("""ComponentInfo\{([^/}]+)/([^}]+)\}""")

        /** "pkg/activity" → drawable name, from `<item component="ComponentInfo{pkg/activity}" drawable="…"/>`. */
        fun parseAppFilter(parser: XmlPullParser): Map<String, String> {
            val out = mutableMapOf<String, String>()
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG || parser.name != "item") continue
                val m = COMPONENT.matchEntire(parser.getAttributeValue(null, "component") ?: continue) ?: continue
                val drawable = parser.getAttributeValue(null, "drawable")?.takeIf { it.isNotBlank() } ?: continue
                val pkg = m.groupValues[1]
                val cls = m.groupValues[2].let { if (it.startsWith(".")) pkg + it else it }
                out.putIfAbsent("$pkg/$cls", drawable)
            }
            return out
        }

        /** The exact activity's icon, else any icon the pack has for that app. */
        fun drawableName(filter: Map<String, String>, ref: AppRef): String? =
            filter["${ref.pkg}/${ref.activity}"] ?: filter.entries.firstOrNull { it.key.startsWith(ref.pkg + "/") }?.value
    }
}

package io.shah.spaceslauncher.analytics

import io.shah.spaceslauncher.model.AppAccess
import io.shah.spaceslauncher.model.ThemeId

/** One thing that happened. Values are short codes, numbers or yes/no: never names, text or app packages. */
data class Event(val name: String, val props: Map<String, Any> = emptyMap())

/**
 * The only gate events pass through on their way to the queue. An event must be on the list below, with only its
 * listed keys, and every text value must be a short lowercase code, so an app package ("com.whatsapp"), a Space's
 * own name or anything typed can never be recorded, even by mistake.
 */
object Privacy {
    private val CODE = Regex("^[a-z0-9_]{1,24}$")

    private val setupKeys = setOf("spaces", "custom_spaces", "optional_spaces", "rules_on", "schedule_rules", "bluetooth_rules", "wifi_rules",
        "double_tap_lock", "three_finger", "notes_on_home", "dock") +
        ThemeId.entries.map { "theme_" + it.name.lowercase() } + AppAccess.entries.map { "style_" + it.name.lowercase() }

    val ALLOWED: Map<String, Set<String>> = mapOf(
        "app_list_opened" to setOf("style"),
        "app_opened" to setOf("surface", "style"),
        "search_used" to setOf("target"),
        "pause_shown" to setOf("outcome"),
        "space_switched" to setOf("to", "how"),
        "space_added" to setOf("kind", "theme"),
        "space_deleted" to setOf("kind"),
        "theme_changed" to setOf("space", "theme"),
        "open_apps_changed" to setOf("space", "style"),
        "rule_added" to setOf("space", "trigger"),
        "rule_toggled" to setOf("trigger", "on"),
        "rule_paused" to setOf("trigger"),
        "feature_changed" to setOf("feature", "on"),
        "lock_used" to emptySet(),
        "crash" to setOf("type", "where"),
        "daily_setup" to setupKeys,
    )

    fun allows(e: Event): Boolean {
        val keys = ALLOWED[e.name] ?: return false
        return e.props.all { (k, v) ->
            k in keys && when (v) {
                is String -> CODE.matches(v)
                is Int, is Long, is Boolean -> true
                else -> false
            }
        }
    }

    /** "IllegalStateException" → "illegalstateexception", cut to a code. */
    fun code(s: String): String = s.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24).ifEmpty { "unknown" }
}

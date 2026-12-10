package io.shah.spaceslauncher.analytics

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.Trigger
import io.shah.spaceslauncher.model.access

/** Feature use read off config changes, so screens don't each need tracking calls. */
object ConfigEvents {
    private val presetIds = (Presets.builtIn() + Presets.optional()).map { it.id }.toSet()

    /** A built-in or gallery Space by its id; anything the user made is just "custom". */
    fun kind(id: String): String = if (id in presetIds) id else "custom"

    private fun Trigger.code() = when (this) { is Trigger.Schedule -> "schedule"; is Trigger.Bluetooth -> "bluetooth"; is Trigger.Wifi -> "wifi" }
    private fun Space.themeCode() = theme.name.lowercase()

    fun diff(old: LauncherConfig, new: LauncherConfig): List<Event> = buildList {
        if (new.currentId != old.currentId) {
            val how = if (new.lastAuto != null && new.lastAuto != old.lastAuto && new.lastAuto?.toId == new.currentId) "rule" else "manual"
            add(Event("space_switched", mapOf("to" to kind(new.currentId), "how" to how)))
        }
        val before = old.spaces.associateBy { it.id }
        val after = new.spaces.associateBy { it.id }
        new.spaces.filter { it.id !in before }.forEach { add(Event("space_added", mapOf("kind" to kind(it.id), "theme" to it.themeCode()))) }
        old.spaces.filter { it.id !in after }.forEach { add(Event("space_deleted", mapOf("kind" to kind(it.id)))) }
        new.spaces.forEach { s ->
            val was = before[s.id] ?: return@forEach
            if (was.theme != s.theme) add(Event("theme_changed", mapOf("space" to kind(s.id), "theme" to s.themeCode())))
            if (was.access != s.access) add(Event("open_apps_changed", mapOf("space" to kind(s.id), "style" to s.access.name.lowercase())))
        }
        val oldRules = old.rules.associateBy { it.id }
        new.rules.forEach { r ->
            val was = oldRules[r.id]
            if (was == null) add(Event("rule_added", mapOf("space" to kind(r.spaceId), "trigger" to r.trigger.code())))
            else if (was.enabled != r.enabled) add(Event("rule_toggled", mapOf("trigger" to r.trigger.code(), "on" to r.enabled)))
        }
        val oldSkips = old.skips.map { it.ruleId to it.untilMs }.toSet()
        new.skips.filter { (it.ruleId to it.untilMs) !in oldSkips }.forEach { s ->
            new.rules.firstOrNull { it.id == s.ruleId }?.let { add(Event("rule_paused", mapOf("trigger" to it.trigger.code()))) }
        }
        fun feature(name: String, a: Boolean, b: Boolean) { if (a != b) add(Event("feature_changed", mapOf("feature" to name, "on" to b))) }
        feature("double_tap_lock", old.doubleTapLock, new.doubleTapLock)
        feature("three_finger", old.threeFingerSwipe, new.threeFingerSwipe)
        feature("notes_on_home", old.notesOnHome, new.notesOnHome)
        feature("dock", old.dockEnabled, new.dockEnabled)
    }

    /** Once a day: how the phone is set up, as counts. */
    fun setup(c: LauncherConfig): Event {
        val props = mutableMapOf<String, Any>(
            "spaces" to c.spaces.size,
            "custom_spaces" to c.spaces.count { kind(it.id) == "custom" },
            "optional_spaces" to c.spaces.count { s -> Presets.optional().any { it.id == s.id } },
            "rules_on" to c.rules.count { it.enabled },
            "schedule_rules" to c.rules.count { it.trigger is Trigger.Schedule },
            "bluetooth_rules" to c.rules.count { it.trigger is Trigger.Bluetooth },
            "wifi_rules" to c.rules.count { it.trigger is Trigger.Wifi },
            "double_tap_lock" to c.doubleTapLock, "three_finger" to c.threeFingerSwipe,
            "notes_on_home" to c.notesOnHome, "dock" to c.dockEnabled,
        )
        c.spaces.groupingBy { "theme_" + it.themeCode() }.eachCount().forEach { (k, v) -> props[k] = v }
        c.spaces.groupingBy { "style_" + it.access.name.lowercase() }.eachCount().forEach { (k, v) -> props[k] = v }
        return Event("daily_setup", props)
    }
}

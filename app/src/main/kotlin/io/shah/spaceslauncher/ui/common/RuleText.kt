package io.shah.spaceslauncher.ui.common

import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.Trigger

private val DAY_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** "Weekdays", "Weekends", "Every day" or "Mon, Wed" (ISO day numbers). */
fun dayText(days: Set<Int>): String = when (days) {
    setOf(1, 2, 3, 4, 5) -> "Weekdays"
    setOf(6, 7) -> "Weekends"
    (1..7).toSet() -> "Every day"
    else -> days.sorted().filter { it in 1..7 }.joinToString(", ") { DAY_SHORT[it - 1] }
}

/** Minutes after midnight as "17:30" or "5:30 pm". */
fun timeText(minute: Int, is24: Boolean): String {
    val h = minute / 60; val m = "%02d".format(minute % 60)
    if (is24) return "$h:$m"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:$m ${if (h < 12) "am" else "pm"}"
}

/** "Skipped today" or "Starts at 9:15 today" while Skip or Later holds [r] back; null otherwise. */
fun pauseNote(c: io.shah.spaceslauncher.model.LauncherConfig, r: Rule, nowMs: Long, zone: java.time.ZoneId, is24: Boolean): String? {
    val p = io.shah.spaceslauncher.switching.RuleEngine.paused(c, r.id, nowMs, zone) ?: return null
    if (p.skipped) return "Skipped today"
    val until = java.time.Instant.ofEpochMilli(p.untilMs).atZone(zone)
    val today = java.time.Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    return "Starts at ${timeText(until.hour * 60 + until.minute, is24)}" + if (until.toLocalDate() == today) " today" else ""
}

/** One line for a rule in lists: "Weekdays · 9:00–17:30", "When Car connects", "On Office Wi-Fi". */
fun ruleTitle(r: Rule, is24: Boolean): String = when (val t = r.trigger) {
    is Trigger.Schedule -> dayText(t.days) + " · " +
        (if (t.startMinute == t.endMinute) "all day" else "${timeText(t.startMinute, is24)}–${timeText(t.endMinute, is24)}")
    is Trigger.Bluetooth -> "When ${t.name} connects"
    is Trigger.Wifi -> "On ${t.ssid} Wi-Fi"
}

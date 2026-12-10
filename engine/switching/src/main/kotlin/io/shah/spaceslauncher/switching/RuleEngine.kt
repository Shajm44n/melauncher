package io.shah.spaceslauncher.switching

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.RuleSkip
import io.shah.spaceslauncher.model.RuleState
import io.shah.spaceslauncher.model.Trigger
import java.time.Instant
import java.time.ZoneId

/** What the phone knows right now. */
/** [wifiKnown] false: the Wi-Fi name isn't known yet (the process just started), so Wi-Fi rules stay as they were. */
data class RuleContext(val nowMs: Long, val zone: ZoneId, val bluetooth: Set<String> = emptySet(), val wifi: String? = null, val wifiKnown: Boolean = true)

/** The outcome of a check: the new rule state, and where to switch (null = stay). */
data class Decision(val state: RuleState, val switchTo: String?, val reason: String?)

/**
 * Rule-driven switching (pure). A switch happens only when the set of holding rules changes, so a manual switch holds
 * until the next trigger event. When the last rule ends, home goes back to where it was, unless the user moved.
 */
object RuleEngine {
    const val LATER_MINUTES = 15
    private const val DAY_MS = 24 * 60 * 60_000L

    fun active(c: LauncherConfig, ctx: RuleContext): List<Rule> = c.rules.filter { r ->
        r.enabled && c.spaces.any { it.id == r.spaceId } &&
            c.skips.none { it.ruleId == r.id && it.untilMs > ctx.nowMs } &&
            (if (r.trigger is Trigger.Wifi && !ctx.wifiKnown) r.id in c.ruleState.activeIds else holds(r.trigger, ctx))
    }

    private fun holds(t: Trigger, ctx: RuleContext): Boolean = when (t) {
        is Trigger.Schedule -> occurrences(t, ctx.nowMs, ctx.zone).any { (s, e) -> ctx.nowMs in s until e }
        is Trigger.Bluetooth -> t.address in ctx.bluetooth
        is Trigger.Wifi -> ctx.wifi != null && ctx.wifi.equals(t.ssid, ignoreCase = false)
    }

    fun evaluate(c: LauncherConfig, ctx: RuleContext): Decision {
        val now = active(c, ctx)
        val ids = now.map { it.id }
        val old = c.ruleState
        if (ids.toSet() == old.activeIds.toSet()) return Decision(old.copy(activeIds = ids), null, null)
        if (now.isEmpty()) {
            // A rule turned off or deleted didn't end: leave the user where they are.
            val ended = c.rules.filter { it.id in old.activeIds && it.enabled }
            if (ended.isEmpty()) return Decision(RuleState(), null, null)
            val stillThere = ended.any { it.spaceId == c.currentId }
            val back = old.returnTo?.takeIf { r -> c.spaces.any { it.id == r } } ?: c.homeSpaceId
            val to = back.takeIf { stillThere && it != c.currentId }
            return Decision(RuleState(), to, ended.firstOrNull()?.let { describe(it) + " ended" })
        }
        val returnTo = if (old.activeIds.isEmpty()) c.currentId else old.returnTo
        // Only a rule starting moves the user; one ending while others hold keeps a manual move.
        if (ids.none { it !in old.activeIds }) return Decision(RuleState(ids, returnTo), null, null)
        val winner = now.first()
        val to = winner.spaceId.takeIf { it != c.currentId }
        return Decision(RuleState(ids, returnTo), to, describe(winner))
    }

    /** Start and end (epoch ms) of each occurrence touching the days around [nowMs]. */
    private fun occurrences(t: Trigger.Schedule, nowMs: Long, zone: ZoneId, daysAhead: Int = 8): List<Pair<Long, Long>> {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        return (-1..daysAhead).mapNotNull { off ->
            val day = today.plusDays(off.toLong())
            if (day.dayOfWeek.value !in t.days) return@mapNotNull null
            // Clock time, not elapsed time, so a 9:00 start stays 9:00 on daylight-saving days.
            val start = day.atTime(java.time.LocalTime.ofSecondOfDay(t.startMinute * 60L)).atZone(zone)
            val endDay = if (t.endMinute <= t.startMinute) day.plusDays(1) else day
            val end = endDay.atTime(java.time.LocalTime.ofSecondOfDay(t.endMinute * 60L)).atZone(zone)
            start.toInstant().toEpochMilli() to end.toInstant().toEpochMilli()
        }
    }

    private fun schedules(c: LauncherConfig) = c.rules.filter { r -> r.enabled && r.trigger is Trigger.Schedule && c.spaces.any { it.id == r.spaceId } }

    /** The next moment a schedule starts or ends, or a skip runs out; null if nothing is scheduled. */
    fun nextChange(c: LauncherConfig, nowMs: Long, zone: ZoneId): Long? {
        val bounds = schedules(c).flatMap { r -> occurrences(r.trigger as Trigger.Schedule, nowMs, zone).flatMap { listOf(it.first, it.second) } }
        val skips = c.skips.map { it.untilMs }
        return (bounds + skips).filter { it > nowMs }.minOrNull()
    }

    /** The next scheduled start that isn't skipped, for the heads-up. */
    fun nextStart(c: LauncherConfig, nowMs: Long, zone: ZoneId): Pair<Rule, Long>? =
        schedules(c).flatMap { r -> occurrences(r.trigger as Trigger.Schedule, nowMs, zone).map { r to it.first } }
            .filter { (r, s) -> s > nowMs && c.skips.none { it.ruleId == r.id && it.untilMs > s } }
            .minByOrNull { it.second }

    /** Keep [ruleId] from starting until its next occurrence has ended. */
    fun skipToday(c: LauncherConfig, ruleId: String, nowMs: Long, zone: ZoneId): LauncherConfig {
        val r = c.rules.firstOrNull { it.id == ruleId } ?: return c
        val t = r.trigger as? Trigger.Schedule ?: return c
        val until = occurrences(t, nowMs, zone).filter { it.second > nowMs }.minByOrNull { it.first }?.second ?: return c
        return withSkip(c, RuleSkip(ruleId, until), nowMs)
    }

    /** A rule held back by Skip ([skipped]) or Later, until [untilMs]. */
    data class Paused(val skipped: Boolean, val untilMs: Long)

    fun paused(c: LauncherConfig, ruleId: String, nowMs: Long, zone: ZoneId): Paused? {
        val skip = c.skips.firstOrNull { it.ruleId == ruleId && it.untilMs > nowMs } ?: return null
        val t = c.rules.firstOrNull { it.id == ruleId }?.trigger as? Trigger.Schedule ?: return null
        // Skip holds the rule to the end of its run; Later only to a quarter-hour after its start.
        return Paused(skipped = occurrences(t, skip.untilMs - 1, zone).any { it.second == skip.untilMs }, untilMs = skip.untilMs)
    }

    /** Start [ruleId] [LATER_MINUTES] after its next start. */
    fun later(c: LauncherConfig, ruleId: String, nowMs: Long, zone: ZoneId): LauncherConfig {
        val r = c.rules.firstOrNull { it.id == ruleId } ?: return c
        val t = r.trigger as? Trigger.Schedule ?: return c
        val start = occurrences(t, nowMs, zone).filter { it.second > nowMs }.minByOrNull { it.first }?.first ?: return c
        return withSkip(c, RuleSkip(ruleId, maxOf(start, nowMs) + LATER_MINUTES * 60_000L), nowMs)
    }

    private fun withSkip(c: LauncherConfig, s: RuleSkip, nowMs: Long) =
        c.copy(skips = c.skips.filter { it.ruleId != s.ruleId && it.untilMs > nowMs } + s)

    /** "weekday schedule", "Car connected", "on Home Wi-Fi". */
    fun describe(r: Rule): String = when (val t = r.trigger) {
        is Trigger.Schedule -> when (t.days) {
            setOf(1, 2, 3, 4, 5) -> "weekday schedule"
            setOf(6, 7) -> "weekend schedule"
            (1..7).toSet() -> "daily schedule"
            else -> "schedule"
        }
        is Trigger.Bluetooth -> "${t.name} connected"
        is Trigger.Wifi -> "on ${t.ssid}"
    }
}

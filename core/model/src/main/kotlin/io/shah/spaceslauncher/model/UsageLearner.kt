package io.shah.spaceslauncher.model

import java.time.Instant
import java.time.ZoneId

/** One stretch of time an app was on screen. */
data class UsageSpan(val app: AppRef, val kind: AppKind, val startMs: Long, val endMs: Long)

enum class TipKind { PIN, UNPIN, PAUSE }

/** One update the learner proposes for one Space. */
data class Suggestion(
    val kind: TipKind,
    val spaceId: String,
    val app: AppRef,
    val title: String,
    val detail: String,
    /** Opens (PIN), minutes (PAUSE) or hours on screen (UNPIN): for ordering within a kind. */
    val strength: Int,
) {
    val id: String get() = "${kind.name.lowercase()}:$spaceId:${app.pkg}"
}

/**
 * Learns from two streams of events on the phone (app use from Android's usage events, and the
 * launcher's own Space switches) and proposes small updates to each Space.
 */
object UsageLearner {
    const val MAX_TIPS = 5
    const val MAX_VISITS = 300
    const val MAX_PINNED = 8
    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val KEEP_VISITS_MS = 14 * DAY_MS
    private const val WINDOW_MS = 7 * DAY_MS

    private const val PIN_MIN_OPENS = 4
    private const val PIN_MIN_DAYS = 3
    private const val UNPIN_MIN_MS = 5L * 60 * 60 * 1000
    private const val UNPIN_MIN_DAYS = 3
    private const val PAUSE_MIN_MINUTES = 45

    private val leisure = setOf(AppKind.SOCIAL, AppKind.VIDEO, AppKind.GAME)

    /** The preset Space each part of the week belongs to, for use before any switch was logged. */
    private val slotSpace = mapOf(
        UsageSlot.WORK to "work", UsageSlot.FAMILY to "family", UsageSlot.MORNING to "routine", UsageSlot.NIGHT to "sleep",
    )

    /** Adds a switch to the log, dropping entries older than 14 days and keeping at most [MAX_VISITS]. */
    fun logVisit(config: LauncherConfig, spaceId: String, now: Long): LauncherConfig {
        val kept = (config.visits.filter { it.atMs >= now - KEEP_VISITS_MS } + SpaceVisit(spaceId, now)).takeLast(MAX_VISITS)
        return config.copy(visits = kept)
    }

    fun suggest(
        config: LauncherConfig,
        spans: List<UsageSpan>,
        label: (AppRef) -> String,
        resolve: (Slot) -> AppRef?,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Suggestion> {
        val since = now - WINDOW_MS
        val recent = spans.filter { it.endMs > since && it.startMs < now }
        val bySpace = recent.groupBy { spaceAt(config, it.startMs, zone) }
        val onScreen = timeOnScreen(config, since, now, zone)
        val tips = mutableListOf<Suggestion>()

        for (space in config.spaces) {
            val used = bySpace[space.id].orEmpty()
            val onHome = (space.pinned + space.effectiveDock(config)).mapNotNullTo(mutableSetOf(), resolve)
            val perApp = used.groupBy { it.app }

            // Pin what is opened often here but isn't on the home screen.
            if (space.pinned.size < MAX_PINNED) {
                perApp.forEach { (app, list) ->
                    val kind = list.first().kind
                    val days = list.mapTo(mutableSetOf()) { dayOf(it.startMs, zone) }.size
                    val blocked = app in onHome || app in space.hidden || app in space.pauseApps || (kind in leisure && space.pauseRoles.isNotEmpty())
                    if (!blocked && list.size >= PIN_MIN_OPENS && days >= PIN_MIN_DAYS) {
                        tips += Suggestion(TipKind.PIN, space.id, app, "Pin ${label(app)} to ${space.name}", "Opened ${list.size} times here this week", list.size)
                    }
                }
            }

            // Unpin what sits on the home screen but isn't opened here.
            val (ms, days) = onScreen[space.id] ?: (0L to 0)
            if (ms >= UNPIN_MIN_MS && days >= UNPIN_MIN_DAYS) {
                space.pinned.mapNotNull(resolve).distinct().filter { it !in perApp }.forEach { app ->
                    tips += Suggestion(TipKind.UNPIN, space.id, app, "Unpin ${label(app)} from ${space.name}", "Not opened here in a week", (ms / 3_600_000).toInt())
                }
            }

            // Pause leisure apps that take a lot of time in a Space meant to keep them in check.
            val guarded = space.pauseApps.isNotEmpty() || space.pauseRoles.isNotEmpty() || space.quiet.enabled
            if (guarded) {
                perApp.forEach { (app, list) ->
                    val kind = list.first().kind
                    val minutes = (list.sumOf { minOf(it.endMs, now) - maxOf(it.startMs, since) } / 60_000).toInt()
                    val paused = app in space.pauseApps || (kind == AppKind.SOCIAL && RoleGroup.SOCIAL in space.pauseRoles)
                    if (kind in leisure && !paused && minutes >= PAUSE_MIN_MINUTES) {
                        tips += Suggestion(TipKind.PAUSE, space.id, app, "Add a pause before ${label(app)} in ${space.name}", "${hoursText(minutes)} here this week", minutes)
                    }
                }
            }
        }

        val order = listOf(TipKind.PAUSE, TipKind.PIN, TipKind.UNPIN)
        return tips
            .filter { it.id !in config.dismissedTips }
            .sortedWith(compareBy<Suggestion> { order.indexOf(it.kind) }.thenByDescending { it.strength }.thenBy { it.id })
            .take(MAX_TIPS)
    }

    /** Makes the change a suggestion proposes. */
    fun apply(config: LauncherConfig, tip: Suggestion, resolve: (Slot) -> AppRef?): LauncherConfig = config.copy(
        spaces = config.spaces.map { space ->
            if (space.id != tip.spaceId) space else when (tip.kind) {
                TipKind.PIN -> if (space.pinned.size >= MAX_PINNED || space.pinned.any { resolve(it) == tip.app || it == Slot.Fixed(tip.app) }) space
                    else space.copy(pinned = space.pinned + Slot.Fixed(tip.app))
                TipKind.UNPIN -> space.copy(pinned = space.pinned.filterNot { it == Slot.Fixed(tip.app) || resolve(it) == tip.app })
                TipKind.PAUSE -> space.copy(pauseApps = space.pauseApps + tip.app)
            }
        },
    )

    fun dismiss(config: LauncherConfig, tip: Suggestion): LauncherConfig = config.copy(dismissedTips = config.dismissedTips + tip.id)

    /** The Space on screen at [ms]: the last logged switch before it, else the preset Space for that time of the week. */
    private fun spaceAt(config: LauncherConfig, ms: Long, zone: ZoneId): String? {
        val ids = config.spaces.mapTo(mutableSetOf()) { it.id }
        config.visits.lastOrNull { it.atMs <= ms }?.let { return it.spaceId.takeIf { id -> id in ids } }
        val local = Instant.ofEpochMilli(ms).atZone(zone)
        return slotSpace[AppSorter.slotOf(local.dayOfWeek, local.hour)]?.takeIf { it in ids }
    }

    /** Per Space: time on screen in [since, now) from the switch log, and on how many days. */
    private fun timeOnScreen(config: LauncherConfig, since: Long, now: Long, zone: ZoneId): Map<String, Pair<Long, Int>> {
        val out = mutableMapOf<String, Pair<Long, MutableSet<Long>>>()
        config.visits.forEachIndexed { i, v ->
            val start = maxOf(v.atMs, since)
            val end = minOf(config.visits.getOrNull(i + 1)?.atMs ?: now, now)
            if (end <= start) return@forEachIndexed
            val (ms, days) = out.getOrPut(v.spaceId) { 0L to mutableSetOf() }
            var d = start
            while (d < end) { days += dayOf(d, zone); d += DAY_MS }
            days += dayOf(end - 1, zone)
            out[v.spaceId] = (ms + (end - start)) to days
        }
        return out.mapValues { (_, v) -> v.first to v.second.size }
    }

    private fun dayOf(ms: Long, zone: ZoneId) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    /** 60 → "1 h", 130 → "2 h 10 min", 45 → "45 min". */
    private fun hoursText(minutes: Int): String {
        val h = minutes / 60; val m = minutes % 60
        return when { h == 0 -> "$m min"; m == 0 -> "$h h"; else -> "$h h $m min" }
    }
}

package io.shah.spaceslauncher.model

import java.time.DayOfWeek

/** Parts of the week that map to Spaces. */
enum class UsageSlot { WORK, FAMILY, MORNING, NIGHT }

/** What kind of app it is, from the category it declares to Android. */
enum class AppKind { PRODUCTIVITY, SOCIAL, VIDEO, GAME, AUDIO, CLOCK, OTHER }

/** Minutes an app was in use in each slot over the last week. */
data class AppUsage(val app: AppRef, val kind: AppKind, val minutes: Map<UsageSlot, Int>)

/** Picks each built-in Space's apps from when they are used. */
object AppSorter {
    /** At least this many picks, or the Space keeps its usual (role-based) apps. */
    private const val MIN_PICKS = 2

    fun slotOf(dayOfWeek: DayOfWeek, hour: Int): UsageSlot {
        val weekend = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY
        return when {
            hour >= 22 || hour < 5 -> UsageSlot.NIGHT
            hour < 9 -> UsageSlot.MORNING
            weekend -> UsageSlot.FAMILY
            hour < 18 -> UsageSlot.WORK
            else -> UsageSlot.FAMILY
        }
    }

    fun picks(usage: List<AppUsage>): Map<String, List<AppRef>> {
        val apps = usage.distinctBy { it.app }
        fun ranked(slot: UsageSlot, keep: (AppUsage) -> Boolean = { true }) = apps
            .filter { (it.minutes[slot] ?: 0) > 0 && keep(it) }
            .sortedWith(compareByDescending<AppUsage> { it.minutes[slot] ?: 0 }.thenBy { it.app.pkg })
        val notLeisure = { a: AppUsage -> a.kind !in setOf(AppKind.SOCIAL, AppKind.VIDEO, AppKind.GAME) }
        val work = ranked(UsageSlot.WORK, notLeisure)
        val all = mapOf(
            "work" to work.take(4),
            "focus" to work.filter { it.kind == AppKind.PRODUCTIVITY }.take(3),
            "family" to ranked(UsageSlot.FAMILY).take(4),
            "routine" to ranked(UsageSlot.MORNING).take(4),
            "sleep" to ranked(UsageSlot.NIGHT) { it.kind == AppKind.AUDIO || it.kind == AppKind.CLOCK }.take(3),
        )
        return all.filterValues { it.size >= MIN_PICKS }.mapValues { (_, list) -> list.map { it.app } }
    }
}

package io.shah.spaceslauncher.apps

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import io.shah.spaceslauncher.model.AppKind
import io.shah.spaceslauncher.model.AppSorter
import io.shah.spaceslauncher.model.AppUsage
import io.shah.spaceslauncher.model.UsageSlot
import io.shah.spaceslauncher.model.UsageSpan
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Last week's foreground time per app and time slot, when the user granted Usage access. */
class UsageReader(context: Context, private val clock: () -> Long = System::currentTimeMillis) {
    private val app = context.applicationContext
    private val usm = app.getSystemService(UsageStatsManager::class.java)
    private val ops = app.getSystemService(AppOpsManager::class.java)

    fun hasAccess(): Boolean = runCatching {
        ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName) == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    /** Empty without access, or if Android refuses (e.g. phone still locked). */
    fun read(apps: List<InstalledApp>): List<AppUsage> {
        val byApp = spans(apps).groupBy { it.app }
        return byApp.mapNotNull { (ref, list) ->
            val ms = mutableMapOf<UsageSlot, Long>()
            list.forEach { addSpan(ms, it.startMs, it.endMs) }
            val minutes = ms.mapValues { (it.value / 60_000L).toInt() }.filterValues { it > 0 }
            if (minutes.isEmpty()) null else AppUsage(ref, list.first().kind, minutes)
        }
    }

    /** Each time one of [apps] was on screen in the last week, oldest first. Not the launcher itself. */
    fun spans(apps: List<InstalledApp>): List<UsageSpan> {
        if (!hasAccess()) return emptyList()
        val known = apps.filter { it.ref.pkg != app.packageName }.associateBy { it.ref.pkg }
        val kinds = mutableMapOf<String, AppKind>()
        return runCatching {
            val now = clock()
            val events = usm.queryEvents(now - WEEK_MS, now) ?: return emptyList()
            val open = mutableMapOf<String, Long>()
            val out = mutableListOf<UsageSpan>()
            val e = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                val a = known[e.packageName] ?: continue
                when (e.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> open[e.packageName] = e.timeStamp
                    UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED ->
                        open.remove(e.packageName)?.let { start ->
                            val kind = kinds.getOrPut(e.packageName) { kindOf(categoryOf(e.packageName), e.packageName) }
                            if (e.timeStamp > start) out += UsageSpan(a.ref, kind, start, e.timeStamp)
                        }
                }
            }
            out
        }.getOrDefault(emptyList())
    }

    /** Splits [start, end) at each hour so every part counts in its own slot. */
    private fun addSpan(into: MutableMap<UsageSlot, Long>, start: Long, end: Long) {
        val zone = ZoneId.systemDefault()
        var t = start
        while (t < end) {
            val local = Instant.ofEpochMilli(t).atZone(zone)
            val nextHour = local.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant().toEpochMilli()
            val stop = minOf(end, nextHour)
            val slot = AppSorter.slotOf(local.dayOfWeek, local.hour)
            into[slot] = (into[slot] ?: 0L) + (stop - t)
            t = stop
        }
    }

    private fun categoryOf(pkg: String): Int =
        runCatching { app.packageManager.getApplicationInfo(pkg, 0).category }.getOrDefault(ApplicationInfo.CATEGORY_UNDEFINED)

    private companion object {
        const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
    }
}

/** The kind of app, from its declared category; clock apps are known by name. */
fun kindOf(category: Int, pkg: String): AppKind = when (category) {
    ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppKind.PRODUCTIVITY
    ApplicationInfo.CATEGORY_SOCIAL -> AppKind.SOCIAL
    ApplicationInfo.CATEGORY_VIDEO -> AppKind.VIDEO
    ApplicationInfo.CATEGORY_GAME -> AppKind.GAME
    ApplicationInfo.CATEGORY_AUDIO -> AppKind.AUDIO
    else -> if ("clock" in pkg || "alarm" in pkg) AppKind.CLOCK else AppKind.OTHER
}

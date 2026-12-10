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
        if (!hasAccess()) return emptyList()
        val ms = runCatching { msPerSlot() }.getOrNull() ?: return emptyList()
        return apps.distinctBy { it.ref.pkg }.mapNotNull { a ->
            val slots = ms[a.ref.pkg] ?: return@mapNotNull null
            val minutes = slots.mapValues { (it.value / 60_000L).toInt() }.filterValues { it > 0 }
            if (minutes.isEmpty()) null else AppUsage(a.ref, kindOf(categoryOf(a.ref.pkg), a.ref.pkg), minutes)
        }
    }

    private fun msPerSlot(): Map<String, Map<UsageSlot, Long>> {
        val now = clock()
        val events = usm.queryEvents(now - WEEK_MS, now) ?: return emptyMap()
        val open = mutableMapOf<String, Long>()
        val out = mutableMapOf<String, MutableMap<UsageSlot, Long>>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> open[e.packageName] = e.timeStamp
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED ->
                    open.remove(e.packageName)?.let { start -> addSpan(out.getOrPut(e.packageName) { mutableMapOf() }, start, e.timeStamp) }
            }
        }
        return out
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

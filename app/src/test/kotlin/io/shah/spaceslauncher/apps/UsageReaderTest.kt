package io.shah.spaceslauncher.apps

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.AppKind
import io.shah.spaceslauncher.model.UsageSlot
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowUsageStatsManager

@RunWith(RobolectricTestRunner::class)
class UsageReaderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val usm = context.getSystemService(UsageStatsManager::class.java)
    private fun at(day: Int, h: Int, m: Int = 0) =
        LocalDateTime.of(2026, 12, day, h, m).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
    private val now = at(10, 20) // Thursday 10 December 2026, 20:00
    private val slack = FakeAppSource.app("Slack", "com.slack")

    @Before fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    private fun allow(mode: Int) {
        shadowOf(context.getSystemService(AppOpsManager::class.java))
            .setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName, mode)
    }

    private fun event(pkg: String, time: Long, type: Int) {
        shadowOf(usm).addEvent(ShadowUsageStatsManager.EventBuilder.buildEvent().setPackage(pkg).setTimeStamp(time).setEventType(type).build())
    }

    @Test fun minutesLandInTheirSlot() {
        allow(AppOpsManager.MODE_ALLOWED)
        event("com.slack", at(7, 10), UsageEvents.Event.ACTIVITY_RESUMED) // Monday 10:00
        event("com.slack", at(7, 10, 30), UsageEvents.Event.ACTIVITY_PAUSED)
        event("com.slack", at(7, 17, 50), UsageEvents.Event.ACTIVITY_RESUMED) // crosses 18:00
        event("com.slack", at(7, 18, 10), UsageEvents.Event.ACTIVITY_PAUSED)
        val usage = UsageReader(context) { now }.read(listOf(slack)).single()
        assertEquals(mapOf(UsageSlot.WORK to 40, UsageSlot.FAMILY to 10), usage.minutes)
    }

    @Test fun spansListEachUseOfKnownApps() {
        allow(AppOpsManager.MODE_ALLOWED)
        event("com.slack", at(7, 10), UsageEvents.Event.ACTIVITY_RESUMED)
        event("com.slack", at(7, 10, 30), UsageEvents.Event.ACTIVITY_PAUSED)
        event("com.unknown", at(7, 11), UsageEvents.Event.ACTIVITY_RESUMED)
        event("com.unknown", at(7, 12), UsageEvents.Event.ACTIVITY_PAUSED)
        event(context.packageName, at(7, 13), UsageEvents.Event.ACTIVITY_RESUMED)
        event(context.packageName, at(7, 14), UsageEvents.Event.ACTIVITY_PAUSED)
        val launcherItself = FakeAppSource.app("Spaces", context.packageName)
        val spans = UsageReader(context) { now }.spans(listOf(slack, launcherItself))
        assertEquals(1, spans.size)
        assertEquals(slack.ref, spans[0].app)
        assertEquals(at(7, 10), spans[0].startMs)
        assertEquals(at(7, 10, 30), spans[0].endMs)
    }

    @Test fun readerWithoutAccessReturnsEmpty() {
        allow(AppOpsManager.MODE_IGNORED)
        event("com.slack", at(7, 10), UsageEvents.Event.ACTIVITY_RESUMED)
        event("com.slack", at(7, 11), UsageEvents.Event.ACTIVITY_PAUSED)
        val reader = UsageReader(context) { now }
        assertEquals(false, reader.hasAccess())
        assertTrue(reader.read(listOf(slack)).isEmpty())
    }

    @Test fun kindFollowsCategory() {
        assertEquals(AppKind.SOCIAL, kindOf(ApplicationInfo.CATEGORY_SOCIAL, "x"))
        assertEquals(AppKind.PRODUCTIVITY, kindOf(ApplicationInfo.CATEGORY_PRODUCTIVITY, "x"))
        assertEquals(AppKind.AUDIO, kindOf(ApplicationInfo.CATEGORY_AUDIO, "x"))
        assertEquals(AppKind.VIDEO, kindOf(ApplicationInfo.CATEGORY_VIDEO, "x"))
        assertEquals(AppKind.GAME, kindOf(ApplicationInfo.CATEGORY_GAME, "x"))
        assertEquals(AppKind.CLOCK, kindOf(ApplicationInfo.CATEGORY_UNDEFINED, "com.google.android.deskclock"))
        assertEquals(AppKind.OTHER, kindOf(ApplicationInfo.CATEGORY_UNDEFINED, "com.example"))
    }
}

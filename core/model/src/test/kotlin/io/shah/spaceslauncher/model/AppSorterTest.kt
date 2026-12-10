package io.shah.spaceslauncher.model

import io.shah.spaceslauncher.model.UsageSlot.FAMILY
import io.shah.spaceslauncher.model.UsageSlot.MORNING
import io.shah.spaceslauncher.model.UsageSlot.NIGHT
import io.shah.spaceslauncher.model.UsageSlot.WORK
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppSorterTest {
    private fun app(pkg: String, kind: AppKind, vararg m: Pair<UsageSlot, Int>) = AppUsage(AppRef(pkg, "$pkg.Main"), kind, m.toMap())
    private fun pkgs(refs: List<AppRef>?) = refs?.map { it.pkg }

    @Test fun slotsFollowTheClock() {
        assertEquals(WORK, AppSorter.slotOf(MONDAY, 10))
        assertEquals(FAMILY, AppSorter.slotOf(MONDAY, 19))
        assertEquals(FAMILY, AppSorter.slotOf(SATURDAY, 11))
        assertEquals(MORNING, AppSorter.slotOf(TUESDAY, 6))
        assertEquals(MORNING, AppSorter.slotOf(MONDAY, 8))
        assertEquals(NIGHT, AppSorter.slotOf(SUNDAY, 23))
        assertEquals(NIGHT, AppSorter.slotOf(WEDNESDAY, 3))
        assertEquals(NIGHT, AppSorter.slotOf(MONDAY, 22))
        assertEquals(FAMILY, AppSorter.slotOf(SUNDAY, 9))
    }

    @Test fun workSkipsSocialAndRanksByMinutes() {
        val picks = AppSorter.picks(listOf(
            app("slack", AppKind.PRODUCTIVITY, WORK to 90),
            app("insta", AppKind.SOCIAL, WORK to 300),
            app("gmail", AppKind.PRODUCTIVITY, WORK to 120),
            app("yt", AppKind.VIDEO, WORK to 200),
            app("chrome", AppKind.OTHER, WORK to 30),
            app("maps", AppKind.OTHER, WORK to 20),
            app("drive", AppKind.PRODUCTIVITY, WORK to 10),
        ))
        assertEquals(listOf("gmail", "slack", "chrome", "maps"), pkgs(picks["work"]))
    }

    @Test fun focusTakesProductivityOnly() {
        val picks = AppSorter.picks(listOf(
            app("gmail", AppKind.PRODUCTIVITY, WORK to 120),
            app("chrome", AppKind.OTHER, WORK to 100),
            app("notion", AppKind.PRODUCTIVITY, WORK to 90),
            app("cal", AppKind.PRODUCTIVITY, WORK to 10),
            app("docs", AppKind.PRODUCTIVITY, WORK to 5),
        ))
        assertEquals(listOf("gmail", "notion", "cal"), pkgs(picks["focus"]))
    }

    @Test fun familyAndRoutineRankTheirOwnSlots() {
        val picks = AppSorter.picks(listOf(
            app("whatsapp", AppKind.SOCIAL, FAMILY to 200, MORNING to 5),
            app("photos", AppKind.OTHER, FAMILY to 50),
            app("news", AppKind.OTHER, MORNING to 40),
            app("fit", AppKind.OTHER, MORNING to 30),
        ))
        assertEquals(listOf("whatsapp", "photos"), pkgs(picks["family"]))
        assertEquals(listOf("news", "fit", "whatsapp"), pkgs(picks["routine"]))
    }

    @Test fun sleepTakesAudioAndClockOnly() {
        val picks = AppSorter.picks(listOf(
            app("insta", AppKind.SOCIAL, NIGHT to 120),
            app("audible", AppKind.AUDIO, NIGHT to 60),
            app("clock", AppKind.CLOCK, NIGHT to 2),
            app("calm", AppKind.AUDIO, NIGHT to 30),
            app("spotify", AppKind.AUDIO, NIGHT to 10),
        ))
        assertEquals(listOf("audible", "calm", "spotify"), pkgs(picks["sleep"]))
    }

    @Test fun sparseUsageKeepsRoleDefaults() {
        val picks = AppSorter.picks(listOf(app("slack", AppKind.PRODUCTIVITY, WORK to 90)))
        assertFalse("work" in picks)
        assertFalse("family" in picks)
    }

    @Test fun noDuplicatesWithinASpace() {
        val a = app("slack", AppKind.PRODUCTIVITY, WORK to 90)
        val picks = AppSorter.picks(listOf(a, a.copy(), app("gmail", AppKind.PRODUCTIVITY, WORK to 10)))
        assertEquals(listOf("slack", "gmail"), pkgs(picks["work"]))
    }
}

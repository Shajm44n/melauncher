package io.shah.spaceslauncher.model

import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageLearnerTest {
    private val zone = ZoneOffset.UTC
    private fun at(day: Int, hour: Int, min: Int = 0) = LocalDateTime.of(2026, 12, day, hour, min).toInstant(zone).toEpochMilli()
    private val now = at(13, 12) // Sunday 13 Dec 2026, noon
    private fun ref(pkg: String) = AppRef(pkg, "$pkg.Main")
    private val slack = ref("com.slack")
    private val notes = ref("com.notes")
    private val insta = ref("com.instagram.android")
    private val labels = mapOf("com.slack" to "Slack", "com.notes" to "Notes", "com.instagram.android" to "Instagram")

    private fun config(tweak: (Space) -> Space = { it }) = Presets.initialConfig(setOf("work", "family", "routine", "focus", "sleep"))
        .let { c -> c.copy(spaces = c.spaces.map { if (it.id == "work") tweak(it) else it }) }

    /** Work on screen 9:00–17:00 Mon–Fri (7–11 Dec), Family otherwise. */
    private val weekVisits = (7..11).flatMap { d -> listOf(SpaceVisit("work", at(d, 9)), SpaceVisit("family", at(d, 17))) }

    private fun span(app: AppRef, kind: AppKind, day: Int, hour: Int, minutes: Int = 10) =
        UsageSpan(app, kind, at(day, hour), at(day, hour) + minutes * 60_000L)

    private fun suggest(c: LauncherConfig, spans: List<UsageSpan>, visits: List<SpaceVisit> = weekVisits) =
        UsageLearner.suggest(c.copy(visits = visits), spans, { labels[it.pkg] ?: it.pkg }, { (it as? Slot.Fixed)?.app }, now, zone)

    private val slackWeek = (7..10).flatMap { d -> listOf(span(slack, AppKind.PRODUCTIVITY, d, 10), span(slack, AppKind.PRODUCTIVITY, d, 14)) }

    @Test fun pinSuggestedForFrequentApp() {
        val tips = suggest(config(), slackWeek)
        val pin = tips.single { it.kind == TipKind.PIN }
        assertEquals("work", pin.spaceId)
        assertEquals(slack, pin.app)
        assertEquals("Pin Slack to Work", pin.title)
        assertEquals("Opened 8 times here this week", pin.detail)
        assertEquals("pin:work:com.slack", pin.id)
    }

    @Test fun noPinWhenSeldom() {
        val twoDays = slackWeek.filter { it.startMs < at(9, 0) }
        assertTrue(suggest(config(), twoDays).none { it.kind == TipKind.PIN })
    }

    @Test fun noPinWhenFull() {
        val full = config { it.copy(pinned = (1..8).map { i -> Slot.Fixed(ref("p$i")) }) }
        assertTrue(suggest(full, slackWeek).none { it.kind == TipKind.PIN })
    }

    @Test fun noPinWhenAlreadyPinned() {
        val pinned = config { it.copy(pinned = it.pinned + Slot.Fixed(slack)) }
        assertTrue(suggest(pinned, slackWeek).none { it.kind == TipKind.PIN })
    }

    @Test fun unpinSuggestedForUnusedPin() {
        val c = config { it.copy(pinned = it.pinned + Slot.Fixed(notes)) }
        val tip = suggest(c, slackWeek).single { it.kind == TipKind.UNPIN }
        assertEquals("Unpin Notes from Work", tip.title)
        assertEquals("Not opened here in a week", tip.detail)
    }

    @Test fun noUnpinWithoutEnoughTimeInSpace() {
        val c = config { it.copy(pinned = it.pinned + Slot.Fixed(notes)) }
        val shortVisits = listOf(SpaceVisit("work", at(11, 9)), SpaceVisit("family", at(11, 13)))
        assertTrue(suggest(c, emptyList(), shortVisits).none { it.kind == TipKind.UNPIN })
    }

    @Test fun pauseSuggestedForHeavySocial() {
        val c = config { it.copy(pauseRoles = emptySet(), pauseApps = setOf(ref("other"))) }
        val spans = (7..9).map { d -> span(insta, AppKind.SOCIAL, d, 11, minutes = 20) }
        val tip = suggest(c, spans).single { it.kind == TipKind.PAUSE }
        assertEquals("Add a pause before Instagram in Work", tip.title)
        assertEquals("1 h here this week", tip.detail)
    }

    @Test fun noPauseInSpaceThatPausesNothing() {
        val c = config { it.copy(pauseRoles = emptySet(), pauseApps = emptySet(), quiet = QuietRule(false)) }
        val spans = (7..9).map { d -> span(insta, AppKind.SOCIAL, d, 11, minutes = 20) }
        assertTrue(suggest(c, spans).none { it.kind == TipKind.PAUSE })
    }

    @Test fun dismissedNeverReturns() {
        val c = config().copy(dismissedTips = setOf("pin:work:com.slack"))
        assertTrue(suggest(c, slackWeek).none { it.id == "pin:work:com.slack" })
    }

    @Test fun spanCountsForSpaceOnScreen() {
        // Slack used every evening while Family was on screen: suggested for Family, not Work.
        val evenings = (7..10).flatMap { d -> listOf(span(slack, AppKind.PRODUCTIVITY, d, 19), span(slack, AppKind.PRODUCTIVITY, d, 20)) }
        val pin = suggest(config(), evenings).single { it.kind == TipKind.PIN }
        assertEquals("family", pin.spaceId)
    }

    @Test fun fallbackToTimeSlotBeforeFirstVisit() {
        // No switches logged: weekday daytime counts for Work.
        val pin = suggest(config(), slackWeek, visits = emptyList()).single { it.kind == TipKind.PIN }
        assertEquals("work", pin.spaceId)
    }

    @Test fun atMostFive() {
        val apps = (1..9).map { ref("app$it") }
        val spans = apps.flatMap { a -> (7..10).flatMap { d -> listOf(span(a, AppKind.OTHER, d, 10), span(a, AppKind.OTHER, d, 19)) } }
        assertEquals(5, suggest(config(), spans).size)
    }

    @Test fun applyPinAddsFixedSlot() {
        val c = config()
        val tip = suggest(c, slackWeek).single { it.kind == TipKind.PIN }
        val after = UsageLearner.apply(c, tip) { (it as? Slot.Fixed)?.app }
        assertEquals(Slot.Fixed(slack), after.spaces.first { it.id == "work" }.pinned.last())
    }

    @Test fun applyUnpinRemovesSlot() {
        val c = config { it.copy(pinned = it.pinned + Slot.Fixed(notes)) }
        val tip = suggest(c, slackWeek).single { it.kind == TipKind.UNPIN }
        val after = UsageLearner.apply(c, tip) { (it as? Slot.Fixed)?.app }
        assertTrue(Slot.Fixed(notes) !in after.spaces.first { it.id == "work" }.pinned)
    }

    @Test fun applyPauseAddsPauseApp() {
        val c = config { it.copy(pauseRoles = emptySet(), pauseApps = setOf(ref("other"))) }
        val tip = suggest(c, (7..9).map { d -> span(insta, AppKind.SOCIAL, d, 11, minutes = 20) }).single { it.kind == TipKind.PAUSE }
        val after = UsageLearner.apply(c, tip) { null }
        assertTrue(insta in after.spaces.first { it.id == "work" }.pauseApps)
    }

    @Test fun dismissAddsId() {
        val c = config()
        val tip = suggest(c, slackWeek).first()
        assertTrue(tip.id in UsageLearner.dismiss(c, tip).dismissedTips)
    }

    @Test fun logVisitKeepsFourteenDays() {
        val old = SpaceVisit("work", now - 15L * 24 * 3_600_000)
        val c = config().copy(visits = listOf(old, SpaceVisit("family", now - 1000)))
        val after = UsageLearner.logVisit(c, "sleep", now)
        assertEquals(listOf("family", "sleep"), after.visits.map { it.spaceId })
    }

    @Test fun logVisitCapsCount() {
        val many = (1..400).map { SpaceVisit("work", now - it * 1000L) }.reversed()
        assertEquals(UsageLearner.MAX_VISITS, UsageLearner.logVisit(config().copy(visits = many), "sleep", now).visits.size)
    }
}

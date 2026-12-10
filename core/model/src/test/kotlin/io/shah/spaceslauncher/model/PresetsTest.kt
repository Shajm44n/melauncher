package io.shah.spaceslauncher.model

import io.shah.spaceslauncher.model.Slot.ForRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetsTest {
    private val spaces = Presets.builtIn()
    private fun space(id: String) = spaces.first { it.id == id }
    private fun roles(slots: List<Slot>?) = slots?.map { (it as ForRole).role }

    @Test fun builtInHasFiveSpacesInOrder() {
        assertEquals(listOf("work", "family", "routine", "focus", "sleep"), spaces.map { it.id })
        assertEquals(listOf("Work", "Family", "Daily routine", "Focus", "Sleep"), spaces.map { it.name })
    }

    @Test fun presetThemesMatchSpec() {
        assertEquals(
            listOf(ThemeId.MONO, ThemeId.GLASS, ThemeId.ART, ThemeId.BLACK, ThemeId.NIGHT),
            spaces.map { it.theme },
        )
    }

    @Test fun focusHasFiftyMinutes() {
        assertEquals(50, space("focus").focusMinutes)
        for (id in listOf("work", "family", "routine", "sleep")) assertEquals(0, space(id).focusMinutes)
    }

    @Test fun presetPinnedRoles() {
        assertEquals(listOf(Role.MAIL, Role.CALENDAR, Role.CHAT, Role.DOCS), roles(space("work").pinned))
        assertEquals(listOf(Role.MESSAGES, Role.PHOTOS, Role.VIDEO_CALL), roles(space("family").pinned))
        assertEquals(listOf(Role.ALARM, Role.FITNESS, Role.MUSIC, Role.NEWS), roles(space("routine").pinned))
        assertEquals(emptyList<Role>(), roles(space("focus").pinned))
        assertEquals(listOf(Role.ALARM, Role.AUDIOBOOK), roles(space("sleep").pinned))
    }

    @Test fun quietAndPauseDefaults() {
        for (id in listOf("focus", "sleep")) {
            assertTrue(space(id).quiet.enabled)
            assertEquals(5, space(id).pauseSeconds)
        }
        for (id in listOf("work", "family", "routine")) {
            assertEquals(false, space(id).quiet.enabled)
            assertEquals(3, space(id).pauseSeconds)
        }
        assertEquals(setOf(RoleGroup.SOCIAL), space("work").pauseRoles)
        assertEquals(setOf(RoleGroup.SOCIAL), space("sleep").pauseRoles)
        assertEquals(setOf(RoleGroup.WORK_MAIL), space("family").hiddenRoles)
        assertTrue(space("focus").hiddenAllExceptPinned)
    }

    @Test fun eachSpaceHasItsOwnSearch() {
        assertEquals(SearchStyle(SearchBar.BOTTOM, "Search work", web = true), space("work").search)
        assertEquals(SearchStyle(SearchBar.BOTTOM, "Find an app or a moment", web = true), space("family").search)
        assertEquals(SearchStyle(SearchBar.TOP, "What's next?", web = true), space("routine").search)
        // Focus and Sleep keep the bar off the home screen: swipe up still searches, without the web.
        assertEquals(SearchStyle(SearchBar.HIDDEN, "Only what you need", web = false), space("focus").search)
        assertEquals(SearchStyle(SearchBar.HIDDEN, "search", web = false), space("sleep").search)
    }

    @Test fun oldConfigWithoutSearchGetsTheDefault() {
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), Presets.initialConfig(setOf("work")))
            .replace(Regex(",?\"search\":\\{[^}]*\\}"), "")
        assertEquals(SearchStyle(), ConfigJson.format.decodeFromString(LauncherConfig.serializer(), json).spaces.first().search)
    }

    @Test fun dockOverrides() {
        assertEquals(listOf(Role.PHONE, Role.ALARM, Role.AUDIOBOOK), roles(space("sleep").dockOverride))
        assertEquals(listOf(Role.PHONE, Role.TIMER), roles(space("focus").dockOverride))
        for (id in listOf("work", "family", "routine")) assertNull(space(id).dockOverride)
        assertEquals(listOf(Role.PHONE, Role.MESSAGES, Role.CAMERA), roles(Presets.defaultDock()))
    }

    @Test fun effectiveDockAlwaysStartsWithPhone() {
        val config = Presets.initialConfig(setOf("work"), ThemeId.MONO)
            .copy(dock = listOf(ForRole(Role.CAMERA), ForRole(Role.PHONE)))
        val dock = config.spaces.first().effectiveDock(config)
        assertEquals(ForRole(Role.PHONE), dock.first())
        assertEquals(1, dock.count { it == ForRole(Role.PHONE) })
        assertEquals(listOf(Role.PHONE, Role.CAMERA), roles(dock))
    }

    @Test fun initialConfigKeepsOnlyChosenAndAppliesTheme() {
        val c = Presets.initialConfig(setOf("work", "sleep"), ThemeId.GLASS)
        assertEquals(listOf("work", "sleep"), c.spaces.map { it.id })
        assertTrue(c.spaces.all { it.theme == ThemeId.GLASS })
        assertEquals("work", c.currentId)
        assertEquals("work", c.homeSpaceId)
        assertEquals("routine", Presets.initialConfig(setOf("work", "routine"), ThemeId.ART).homeSpaceId)
    }

    @Test fun initialConfigPinsPicks() {
        val slack = AppRef("com.slack", "com.slack.Main")
        val c = Presets.initialConfig(setOf("work", "family"), picks = mapOf("work" to listOf(slack), "sleep" to listOf(slack)))
        assertEquals(listOf<Slot>(Slot.Fixed(slack)), c.spaces.first { it.id == "work" }.pinned)
        assertEquals(space("family").pinned, c.spaces.first { it.id == "family" }.pinned)
    }

    @Test fun initialConfigKeepsEachSpacesOwnTheme() {
        val c = Presets.initialConfig(setOf("work", "family", "routine", "focus", "sleep"))
        assertEquals(spaces.map { it.theme }, c.spaces.map { it.theme })
    }

    @Test(expected = IllegalArgumentException::class)
    fun initialConfigRejectsEmptyChoice() {
        Presets.initialConfig(emptySet(), ThemeId.GLASS)
    }

    @Test fun configRoundTripsThroughJson() {
        val c = Presets.initialConfig(setOf("work", "family", "routine", "focus", "sleep"), ThemeId.ART)
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), c)
        assertEquals(c, ConfigJson.format.decodeFromString(LauncherConfig.serializer(), json))
        val withExtra = json.replaceFirst("{", "{\"futureField\":1,")
        assertEquals(c, ConfigJson.format.decodeFromString(LauncherConfig.serializer(), withExtra))
    }

    @Test fun optionalSpacesFollowTable() {
        val o = Presets.optional().associateBy { it.id }
        assertEquals(listOf("detox", "drive", "travel", "workout", "lounge"), Presets.optional().map { it.id })
        assertEquals(ThemeId.FROST, o.getValue("lounge").theme)
        assertEquals(listOf(Role.MUSIC, Role.PHOTOS, Role.CHAT, Role.VIDEO_CALL), o.getValue("lounge").pinned.map { (it as Slot.ForRole).role })
        assertEquals(ThemeId.BLACK, o.getValue("detox").theme)
        assertEquals(true, o.getValue("detox").hiddenAllExceptPinned)
        assertEquals(listOf(Slot.ForRole(Role.MAPS)), o.getValue("detox").pinned)
        assertEquals(listOf(Slot.ForRole(Role.PHONE), Slot.ForRole(Role.MAPS), Slot.ForRole(Role.MUSIC)), o.getValue("drive").dockOverride)
        assertEquals(true, o.getValue("drive").hiddenAllExceptPinned)
        assertEquals(ThemeId.GLASS, o.getValue("travel").theme)
        assertEquals(listOf(Role.MAPS, Role.WALLET, Role.TRANSLATE), o.getValue("travel").pinned.map { (it as Slot.ForRole).role })
        assertEquals(ThemeId.ART, o.getValue("workout").theme)
        assertEquals(setOf(RoleGroup.SOCIAL), o.getValue("workout").pauseRoles)
    }

    @Test fun suggestedRulesShipOff() {
        val c = Presets.initialConfig(setOf("work", "family", "sleep"))
        assertEquals(listOf("sleep", "work", "family"), c.rules.map { it.spaceId })
        assertTrue(c.rules.none { it.enabled })
        assertEquals(Trigger.Schedule(setOf(1, 2, 3, 4, 5), 9 * 60, 17 * 60 + 30), c.rules.first { it.spaceId == "work" }.trigger)
        assertEquals(Trigger.Schedule((1..7).toSet(), 22 * 60, 6 * 60), c.rules.first { it.spaceId == "sleep" }.trigger)
    }

    @Test fun accessDefaults() {
        val all = (Presets.builtIn() + Presets.optional()).associate { it.id to it.access }
        assertEquals(
            mapOf(
                "work" to AppAccess.LIST, "family" to AppAccess.DRAWER, "routine" to AppAccess.SPIRAL,
                "focus" to AppAccess.SEARCH, "sleep" to AppAccess.WHEEL, "detox" to AppAccess.SEARCH,
                "drive" to AppAccess.TILES, "travel" to AppAccess.GLASS, "workout" to AppAccess.WHEEL, "lounge" to AppAccess.GLASS,
            ),
            all,
        )
        assertEquals(AppAccess.SPIRAL, Space("custom-1", "Mine", ThemeId.ART).access)
        assertEquals(AppAccess.GLASS, Space("custom-2", "Mine", ThemeId.GLASS).access)
        assertEquals(AppAccess.GLASS, Space("custom-3", "Mine", ThemeId.FROST).access)
        assertEquals(AppAccess.TILES, Space("work", "Work", ThemeId.MONO, appAccess = AppAccess.TILES).access)
    }

    @Test fun missingFieldGetsDefault() {
        val json = ConfigJson.format.encodeToString(LauncherConfig.serializer(), Presets.initialConfig(setOf("sleep")))
            .replace(Regex(""",?"appAccess":null"""), "")
        val back = ConfigJson.format.decodeFromString(LauncherConfig.serializer(), json)
        assertEquals(AppAccess.WHEEL, back.spaces.single().access)
    }
}

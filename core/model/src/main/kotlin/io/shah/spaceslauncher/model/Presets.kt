package io.shah.spaceslauncher.model

import io.shah.spaceslauncher.model.Slot.ForRole

object Presets {
    const val HOME_SPACE_ID = "routine"

    private fun roles(vararg r: Role): List<Slot> = r.map { ForRole(it) }

    fun builtIn(): List<Space> = listOf(
        Space(
            id = "work", name = "Work", theme = ThemeId.MONO,
            pinned = roles(Role.MAIL, Role.CALENDAR, Role.CHAT, Role.DOCS),
            pauseRoles = setOf(RoleGroup.SOCIAL),
            search = SearchStyle(SearchBar.BOTTOM, "Search work", web = true),
            drawnSky = true,
        ),
        Space(
            id = "family", name = "Home", theme = ThemeId.HEARTH,
            pinned = roles(Role.MESSAGES, Role.PHOTOS, Role.VIDEO_CALL),
            hiddenRoles = setOf(RoleGroup.WORK_MAIL),
            search = SearchStyle(SearchBar.BOTTOM, "Find an app or a moment", web = true),
            timePhotos = true,
        ),
        Space(
            id = "routine", name = "Daily routine", theme = ThemeId.ART,
            pinned = roles(Role.ALARM, Role.FITNESS, Role.MUSIC, Role.NEWS),
            search = SearchStyle(SearchBar.TOP, "What's next?", web = true),
        ),
        Space(
            id = "focus", name = "Focus", theme = ThemeId.BLACK,
            dockOverride = roles(Role.PHONE, Role.TIMER),
            hiddenAllExceptPinned = true,
            pauseSeconds = 5,
            quiet = QuietRule(enabled = true),
            search = SearchStyle(SearchBar.HIDDEN, "Only what you need", web = false),
            focusMinutes = 50,
            sound = SoundRule(SoundMode.VIBRATE),
            feed = false,
        ),
        Space(
            id = "sleep", name = "Sleep", theme = ThemeId.NIGHT,
            pinned = roles(Role.ALARM, Role.AUDIOBOOK),
            dockOverride = roles(Role.PHONE, Role.ALARM, Role.AUDIOBOOK),
            pauseRoles = setOf(RoleGroup.SOCIAL),
            pauseSeconds = 5,
            quiet = QuietRule(enabled = true),
            search = SearchStyle(SearchBar.HIDDEN, "search", web = false),
            feed = false,
            sound = SoundRule(SoundMode.SILENT),
        ),
    )

    /** Spaces offered in the gallery under "Add a Space" (main spec §5.2). */
    fun optional(): List<Space> = listOf(
        Space(
            id = "detox", name = "Detox", theme = ThemeId.BLACK,
            pinned = roles(Role.MAPS),
            hiddenAllExceptPinned = true,
            search = SearchStyle(SearchBar.HIDDEN, "Only the basics", web = false),
            feed = false,
        ),
        Space(
            id = "drive", name = "Drive", theme = ThemeId.BLACK,
            pinned = roles(Role.MAPS, Role.MUSIC),
            dockOverride = roles(Role.PHONE, Role.MAPS, Role.MUSIC),
            hiddenAllExceptPinned = true,
            search = SearchStyle(SearchBar.HIDDEN, "search", web = false),
            feed = false,
        ),
        Space(
            id = "travel", name = "Travel", theme = ThemeId.GLASS,
            pinned = roles(Role.MAPS, Role.WALLET, Role.TRANSLATE),
            search = SearchStyle(SearchBar.TOP, "Where to?", web = true),
        ),
        Space(
            id = "workout", name = "Workout", theme = ThemeId.ART,
            pinned = roles(Role.TIMER, Role.MUSIC, Role.FITNESS),
            pauseRoles = setOf(RoleGroup.SOCIAL),
            search = SearchStyle(SearchBar.HIDDEN, "search", web = false),
        ),
        Space(
            id = "lounge", name = "Lounge", theme = ThemeId.FROST,
            pinned = roles(Role.MUSIC, Role.PHOTOS, Role.CHAT, Role.VIDEO_CALL),
            search = SearchStyle(SearchBar.HIDDEN, "Play, watch, call…", web = true),
        ),
    )

    /** Suggested rules for the built-in Spaces, highest priority first. All ship off: one switch turns each on. */
    fun suggestedRules(): List<Rule> = listOf(
        Rule("sleep-nightly", "sleep", Trigger.Schedule((1..7).toSet(), 22 * 60, 6 * 60)),
        Rule("work-weekdays", "work", Trigger.Schedule(setOf(1, 2, 3, 4, 5), 9 * 60, 17 * 60 + 30)),
        Rule("family-evenings", "family", Trigger.Schedule(setOf(1, 2, 3, 4, 5), 18 * 60, 22 * 60)),
        Rule("routine-mornings", "routine", Trigger.Schedule((1..7).toSet(), 6 * 60, 8 * 60)),
    )

    fun defaultDock(userChoice: Slot? = null): List<Slot> =
        roles(Role.PHONE, Role.MESSAGES, Role.CAMERA) + listOfNotNull(userChoice)

    /**
     * The config saved at the end of first run: the chosen built-in Spaces, each in its own look and with the apps
     * [picks] chose for it (from usage); Spaces without picks keep their role defaults.
     * so every Space feels like a different phone. [theme] forces one look on all (tests, restores).
     */
    fun initialConfig(chosen: Set<String>, theme: ThemeId? = null, picks: Map<String, List<AppRef>> = emptyMap()): LauncherConfig {
        val spaces = builtIn().filter { it.id in chosen }
            .map { if (theme != null) it.copy(theme = theme) else it }
            .map { s -> picks[s.id]?.takeIf { it.isNotEmpty() }?.let { apps -> s.copy(pinned = apps.map(Slot::Fixed)) } ?: s }
        require(spaces.isNotEmpty()) { "Choose at least one Space" }
        val home = spaces.firstOrNull { it.id == HOME_SPACE_ID } ?: spaces.first()
        return LauncherConfig(
            spaces = spaces,
            currentId = spaces.first().id,
            homeSpaceId = home.id,
            dock = defaultDock(),
            firstRunDone = true,
            rules = suggestedRules().filter { r -> spaces.any { it.id == r.spaceId } },
        )
    }
}

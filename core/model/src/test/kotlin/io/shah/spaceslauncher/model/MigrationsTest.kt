package io.shah.spaceslauncher.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class MigrationsTest {
    /** A config as the previous version saved it: no rules, Focus and Sleep with the old defaults. */
    private val old = Presets.initialConfig(setOf("work", "focus", "sleep")).let { c ->
        c.copy(schema = 1, rules = emptyList(), spaces = c.spaces.map { it.copy(feed = true, sound = SoundRule()) })
    }

    @Test fun upgradeAddsSuggestedRulesOff() {
        val up = Migrations.upgrade(old)
        assertEquals(listOf("sleep-nightly", "work-weekdays"), up.rules.map { it.id })
        assertEquals(false, up.rules.any { it.enabled })
        assertEquals(LauncherConfig.SCHEMA, up.schema)
    }

    @Test fun upgradeGivesQuietSpacesTheirNewDefaults() {
        val up = Migrations.upgrade(old)
        assertEquals(false, up.spaces.first { it.id == "focus" }.feed)
        assertEquals(SoundMode.SILENT, up.spaces.first { it.id == "sleep" }.sound.mode)
        assertEquals(true, up.spaces.first { it.id == "work" }.feed)
    }

    @Test fun upgradeKeepsWhatTheUserChose() {
        val chosen = old.copy(spaces = old.spaces.map { if (it.id == "sleep") it.copy(sound = SoundRule(SoundMode.VIBRATE)) else it })
        assertEquals(SoundMode.VIBRATE, Migrations.upgrade(chosen).spaces.first { it.id == "sleep" }.sound.mode)
    }

    @Test fun currentConfigIsUntouched() {
        val now = Presets.initialConfig(setOf("work"))
        assertSame(now, Migrations.upgrade(now))
    }
}

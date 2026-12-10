package io.shah.spaceslauncher.auto

import io.shah.spaceslauncher.model.LauncherConfig
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.Rule
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.model.Trigger
import java.time.LocalDateTime
import java.time.ZoneOffset

/** 2026-12-14 is a Monday. */
fun mon(h: Int, m: Int = 0, day: Int = 14) = LocalDateTime.of(2026, 12, day, h, m).toInstant(ZoneOffset.UTC).toEpochMilli()

/** Work weekdays 9:00–17:30 turned on; Drive on the car's Bluetooth; current Space is Daily routine. */
fun autoConfig(): LauncherConfig {
    val c = Presets.initialConfig(setOf("work", "routine"), ThemeId.GLASS)
    val drive = Presets.optional().first { it.id == "drive" }
    return c.copy(
        spaces = c.spaces + drive,
        currentId = "routine",
        rules = c.rules.map { if (it.spaceId == "work") it.copy(enabled = true) else it } +
            Rule("car", "drive", Trigger.Bluetooth("AA:BB:CC:DD:EE:FF", "Car"), enabled = true),
    )
}

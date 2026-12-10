package io.shah.spaceslauncher.model

/** Brings a config saved by an older version up to [LauncherConfig.SCHEMA]. */
object Migrations {
    fun upgrade(c: LauncherConfig): LauncherConfig {
        if (c.schema >= LauncherConfig.SCHEMA) return c
        var out = c
        if (c.schema < 2) {
            // Stage 2–3 defaults for the built-in Spaces, without undoing anything the user chose.
            val presets = Presets.builtIn().associateBy { it.id }
            val spaces = c.spaces.map { s ->
                val p = presets[s.id] ?: return@map s
                s.copy(
                    feed = if (s.feed) p.feed else s.feed,
                    sound = if (s.sound == SoundRule()) p.sound else s.sound,
                )
            }
            val have = c.rules.mapTo(mutableSetOf()) { it.id }
            val suggested = Presets.suggestedRules().filter { r -> r.id !in have && spaces.any { it.id == r.spaceId } }
            out = out.copy(spaces = spaces, rules = c.rules + suggested)
        }
        if (c.schema < 3) {
            // "Family" became Home, with the warm Hearth look; a name or look the user chose stays.
            out = out.copy(spaces = out.spaces.map { s ->
                if (s.id != "family") s
                else s.copy(name = if (s.name == "Family") "Home" else s.name, theme = if (s.theme == ThemeId.GLASS) ThemeId.HEARTH else s.theme)
            })
        }
        if (c.schema < 5) {
            // Home keeps its real photos for the time of day; Work (in its own look) draws Home's sky, which follows the hour.
            out = out.copy(spaces = out.spaces.map { s ->
                when (s.id) {
                    "work" -> s.copy(timePhotos = false, drawnSky = s.theme == ThemeId.MONO)
                    "family" -> s.copy(timePhotos = true)
                    else -> s
                }
            })
        }
        return out.copy(schema = LauncherConfig.SCHEMA)
    }
}

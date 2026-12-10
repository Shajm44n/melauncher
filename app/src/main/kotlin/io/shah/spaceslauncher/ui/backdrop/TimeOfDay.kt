package io.shah.spaceslauncher.ui.backdrop

/**
 * Parts of the day, each with a real photo bundled in the app (CC0, from the WordPress Photo Directory;
 * credits in docs/photo-credits.md). Home shows the one for now until you add photos of your own.
 */
enum class TimeOfDay(val photo: String) {
    MORNING("asset:hearth/morning.jpg"),
    AFTERNOON("asset:hearth/afternoon.jpg"),
    EVENING("asset:hearth/evening.jpg"),
    DUSK("asset:hearth/dusk.jpg"),
    NIGHT("asset:hearth/night.jpg");

    companion object {
        /** [hour]: 0..24 local time. Morning 5–11, afternoon 11–16, golden evening 16–18:30, dusk to 20:30, then night. */
        fun at(hour: Float): TimeOfDay = when {
            hour < 5f -> NIGHT
            hour < 11f -> MORNING
            hour < 16f -> AFTERNOON
            hour < 18.5f -> EVENING
            hour < 20.5f -> DUSK
            else -> NIGHT
        }
    }
}

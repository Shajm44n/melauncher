package io.shah.spaceslauncher.ui.backdrop

import io.shah.spaceslauncher.model.Space
import io.shah.spaceslauncher.model.showsTimePhotos

/**
 * Parts of the day, each with real photos bundled in the app (CC0, from the WordPress Photo Directory;
 * credits in docs/photo-credits.md). Work shows the one for now; Home can too, until you add your own.
 */
enum class TimeOfDay {
    MORNING, AFTERNOON, EVENING, DUSK, NIGHT;

    /** The bundled photo for this part of the day. */
    val photo: String get() = "asset:hearth/${name.lowercase()}.jpg"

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

/** The real photo [space] shows behind home at [hour], or null when it shows its own art or your photos. */
fun timePhotoFor(space: Space, hour: Float): String? =
    if (space.showsTimePhotos) TimeOfDay.at(hour).photo else null

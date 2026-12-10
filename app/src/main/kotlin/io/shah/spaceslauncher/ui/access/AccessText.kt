package io.shah.spaceslauncher.ui.access

import io.shah.spaceslauncher.model.AppAccess

val AppAccess.label: String
    get() = when (this) {
        AppAccess.LIST -> "A–Z list"
        AppAccess.DRAWER -> "Drawer"
        AppAccess.SPIRAL -> "Spiral"
        AppAccess.SEARCH -> "Search only"
        AppAccess.WHEEL -> "Wheel"
        AppAccess.TILES -> "Big tiles"
        AppAccess.GLASS -> "Glass"
    }

/** One line in the editor saying what the style is good for. */
val AppAccess.about: String
    get() = when (this) {
        AppAccess.LIST -> "Every app by name, with letters on the side to jump."
        AppAccess.DRAWER -> "A drawer of big icons slides up over home."
        AppAccess.SPIRAL -> "Home apps at the centre; wind the spiral to see more."
        AppAccess.SEARCH -> "Nothing to browse: type a name to open an app."
        AppAccess.WHEEL -> "One big name at a time; flick to turn, tap to open."
        AppAccess.TILES -> "Two large tiles per row, easy to hit."
        AppAccess.GLASS -> "Frosted-glass cards float over your blurred home screen."
    }

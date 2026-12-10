package io.shah.spaceslauncher.widgets

import kotlin.math.ceil

/** Widget sizes on home: three steps of height, and the grid size Android widgets are described in. */
object WidgetSizes {
    const val SMALL = 120
    const val MEDIUM = 190
    const val LARGE = 270

    /** "w × h" cells: n cells take 70n − 30 dp on Android's grid. */
    fun cells(minWidthDp: Int, minHeightDp: Int): String = "${cellsFor(minWidthDp)} × ${cellsFor(minHeightDp)}"
    private fun cellsFor(dp: Int) = ceil((dp + 30) / 70.0).toInt().coerceAtLeast(1)

    /** The height a new widget starts at: what it asks for, kept between small and large. */
    fun startHeight(minHeightDp: Int): Int = minHeightDp.coerceIn(SMALL, LARGE)

    /** The next step up, wrapping from large to small. */
    fun next(heightDp: Int): Int = when {
        heightDp < MEDIUM -> MEDIUM
        heightDp < LARGE -> LARGE
        else -> SMALL
    }

    fun name(heightDp: Int): String = when {
        heightDp < MEDIUM -> "Small"
        heightDp < LARGE -> "Medium"
        else -> "Large"
    }
}

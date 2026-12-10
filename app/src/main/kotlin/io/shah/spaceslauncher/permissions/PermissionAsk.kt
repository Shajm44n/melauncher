package io.shah.spaceslauncher.permissions

/** What to do when a feature needs a runtime permission the user hasn't given. */
object PermissionAsk {
    enum class Next { ASK, OPEN_SETTINGS }

    /**
     * Android stops showing its dialog after the second "Don't allow"; it then reports no rationale,
     * just as it does before the first ask. Telling those apart needs [askedBefore].
     */
    fun next(askedBefore: Boolean, showRationale: Boolean): Next =
        if (askedBefore && !showRationale) Next.OPEN_SETTINGS else Next.ASK
}

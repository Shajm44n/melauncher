package io.shah.spaceslauncher.model

/** Which apps a Space shows, and how search treats hidden ones. Generic over the app type. */
object AppFilter {

    private fun <T> isHidden(
        app: T, space: Space, pinned: Set<AppRef>, hiddenPackages: Set<String>, ref: (T) -> AppRef,
    ): Boolean {
        val r = ref(app)
        return r in space.hidden ||
            r.pkg in hiddenPackages ||
            (space.hiddenAllExceptPinned && r !in pinned)
    }

    fun <T> visible(
        all: List<T>, space: Space, pinnedResolved: Set<AppRef>, hiddenPackages: Set<String>, ref: (T) -> AppRef,
    ): List<T> = all.filterNot { isHidden(it, space, pinnedResolved, hiddenPackages, ref) }

    /**
     * Visible apps match by substring; hidden apps only when the query equals their label
     * (case-insensitive, trimmed), so opening a hidden app is a deliberate act.
     */
    fun <T> search(
        all: List<T>, space: Space, query: String, hiddenPackages: Set<String>,
        label: (T) -> String, ref: (T) -> AppRef,
        pinnedResolved: Set<AppRef> = emptySet(),
    ): List<T> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return all.filter {
            val l = label(it).lowercase()
            if (isHidden(it, space, pinnedResolved, hiddenPackages, ref)) l == q else q in l
        }.sortedBy { label(it).lowercase() }
    }
}

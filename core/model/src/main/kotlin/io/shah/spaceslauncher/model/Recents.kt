package io.shah.spaceslauncher.model

/** The apps you opened last, newest first. Kept small: it is a shortcut strip, not a history. */
object Recents {
    /** How many are remembered (more than are shown, so hidden or removed apps leave no gaps). */
    const val KEEP = 12
    /** How many the app lists show at the top. */
    const val SHOWN = 6

    fun push(list: List<AppRef>, ref: AppRef): List<AppRef> = (listOf(ref) + list.filter { it != ref }).take(KEEP)

    /** The recent apps this Space still shows, newest first, at most [n]. */
    fun <T> shown(recent: List<AppRef>, visible: List<T>, ref: (T) -> AppRef, n: Int = SHOWN): List<T> {
        val byRef = visible.associateBy(ref)
        return recent.mapNotNull { byRef[it] }.take(n)
    }
}

/** What the keyboard's Search key does with what you typed. */
object SearchSubmit {
    sealed interface Result<out T>
    data class Open<T>(val app: T) : Result<T>
    data class Web(val query: String) : Result<Nothing>
    data object Skip : Result<Nothing>

    /**
     * An app's exact name opens it; no match, or several words, searches the web (when the Space allows it);
     * a single word opens the top match. [found] is the Space's search results, best first.
     */
    fun <T> decide(query: String, found: List<T>, label: (T) -> String, web: Boolean): Result<T> {
        val q = query.trim()
        if (q.isEmpty()) return Skip
        found.firstOrNull { label(it).equals(q, ignoreCase = true) }?.let { return Open(it) }
        val words = q.split(Regex("\\s+")).size
        return when {
            found.isEmpty() -> if (web) Web(q) else Skip
            words > 1 && web -> Web(q)
            else -> Open(found.first())
        }
    }
}

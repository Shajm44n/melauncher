package io.shah.spaceslauncher.notify

import android.app.PendingIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** One notification as home shows it. Kept in memory only. */
data class Note(val key: String, val pkg: String, val title: String, val text: String, val postedAt: Long)

/**
 * The phone's current notifications, as the listener service reports them, plus a short log of what arrived
 * (app and time) for the "while you were in Focus" summary. Nothing is written to disk.
 */
class NotificationHub {
    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    /** Active notifications, newest first. */
    val notes: StateFlow<List<Note>> = _notes
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected
    private val intents = mutableMapOf<String, PendingIntent>()
    private val log = ArrayDeque<Pair<String, Long>>()

    @Synchronized fun setConnected(on: Boolean) {
        _connected.value = on
        if (!on) { _notes.value = emptyList(); intents.clear() }
    }

    @Synchronized fun replaceAll(list: List<Note>, open: Map<String, PendingIntent> = emptyMap()) {
        _notes.value = list.sortedByDescending { it.postedAt }
        intents.clear(); intents.putAll(open)
    }

    @Synchronized fun posted(note: Note, open: PendingIntent? = null) {
        _notes.value = (listOf(note) + _notes.value.filterNot { it.key == note.key }).sortedByDescending { it.postedAt }
        if (open != null) intents[note.key] = open else intents.remove(note.key)
        log.addLast(note.pkg to note.postedAt)
        while (log.size > MAX_LOG) log.removeFirst()
    }

    @Synchronized fun removed(key: String) {
        _notes.value = _notes.value.filterNot { it.key == key }
        intents.remove(key)
    }

    /** Opens what the notification opens. False if it has nothing to open (or it's gone). */
    @Synchronized fun open(key: String): Boolean {
        val pi = intents[key] ?: return false
        return runCatching { pi.send() }.isSuccess
    }

    /** Notifications that arrived since [ms], per app, most first. */
    @Synchronized fun countsSince(ms: Long): List<Pair<String, Int>> =
        log.filter { it.second >= ms }.groupingBy { it.first }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key to it.value }

    private companion object { const val MAX_LOG = 500 }
}

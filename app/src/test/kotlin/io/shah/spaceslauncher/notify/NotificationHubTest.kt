package io.shah.spaceslauncher.notify

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationHubTest {
    private val hub = NotificationHub()
    private fun note(key: String, pkg: String, at: Long) = Note(key, pkg, "t$key", "x", at)

    @Test fun postedNewestFirstAndRemoved() {
        hub.posted(note("a", "com.whatsapp", 1))
        hub.posted(note("b", "com.slack", 2))
        assertEquals(listOf("b", "a"), hub.notes.value.map { it.key })
        hub.removed("b")
        assertEquals(listOf("a"), hub.notes.value.map { it.key })
    }

    @Test fun repostReplacesSameKey() {
        hub.posted(note("a", "com.whatsapp", 1))
        hub.posted(note("a", "com.whatsapp", 5))
        assertEquals(listOf(5L), hub.notes.value.map { it.postedAt })
    }

    @Test fun replaceAllOnConnect() {
        hub.posted(note("old", "x", 1))
        hub.replaceAll(listOf(note("a", "x", 3), note("b", "y", 4)))
        assertEquals(listOf("b", "a"), hub.notes.value.map { it.key })
    }

    @Test fun countsSinceGroupsAndSorts() {
        hub.posted(note("1", "com.slack", 10))
        hub.posted(note("2", "com.whatsapp", 20))
        hub.posted(note("3", "com.whatsapp", 30))
        hub.posted(note("4", "com.gmail", 5)) // before the window
        assertEquals(listOf("com.whatsapp" to 2, "com.slack" to 1), hub.countsSince(10))
    }
}

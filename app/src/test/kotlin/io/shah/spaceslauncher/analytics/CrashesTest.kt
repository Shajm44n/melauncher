package io.shah.spaceslauncher.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashesTest {
    @Test fun crashKeepsTypeAndOurClassOnly() {
        val e = IllegalStateException("Mum's chat: com.whatsapp")
        e.stackTrace = arrayOf(
            StackTraceElement("android.os.Looper", "loop", "Looper.java", 1),
            StackTraceElement("io.shah.spaceslauncher.ui.HomeViewModel\$onAppTap\$1", "invoke", "HomeViewModel.kt", 2),
        )
        val ev = Crashes.event(e)
        assertEquals(Event("crash", mapOf("type" to "illegalstateexception", "where" to "homeviewmodel")), ev)
        assertTrue(Privacy.allows(ev))
    }

    @Test fun crashOutsideOurCodeSaysSystem() {
        val e = RuntimeException("x").apply { stackTrace = arrayOf(StackTraceElement("android.os.Looper", "loop", "Looper.java", 1)) }
        assertEquals("system", Crashes.event(e).props["where"])
    }
}

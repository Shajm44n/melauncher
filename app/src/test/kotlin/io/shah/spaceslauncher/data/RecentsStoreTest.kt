package io.shah.spaceslauncher.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Recents
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecentsStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private fun r(n: String, serial: Long = 0) = AppRef("pkg.$n", "pkg.$n.Main", serial)

    @Before fun clean() { RecentsStore(context).clear() }

    @Test fun startsEmpty() = assertEquals(emptyList<AppRef>(), RecentsStore(context).recent.value)

    @Test fun remembersNewestFirstAcrossRestarts() {
        RecentsStore(context).apply { record(r("a")); record(r("b")); record(r("a", serial = 10)) }
        assertEquals(listOf(r("a", 10), r("b"), r("a")), RecentsStore(context).recent.value)
    }

    @Test fun keepsOnlyTheLatest() {
        val s = RecentsStore(context)
        (1..30).forEach { s.record(r("x$it")) }
        assertEquals(Recents.KEEP, RecentsStore(context).recent.value.size)
        assertEquals(r("x30"), RecentsStore(context).recent.value.first())
    }

    @Test fun anUnreadableLineIsSkippedNotFatal() {
        context.getSharedPreferences("recents", Context.MODE_PRIVATE).edit().putString("list", "garbage\npkg.a\tpkg.a.Main\t0\n\t\t\nx\ty\tnot-a-number").commit()
        assertEquals(listOf(r("a")), RecentsStore(context).recent.value)
    }

    @Test fun clearForgetsEverything() {
        val s = RecentsStore(context); s.record(r("a")); s.clear()
        assertEquals(emptyList<AppRef>(), RecentsStore(context).recent.value)
    }
}

package io.shah.spaceslauncher.effects

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.Presets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Each time the screen goes off, the lock screen is brought up to date with the Space's home (the hour may have moved on). */
@RunWith(RobolectricTestRunner::class)
class LockScreenSyncTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val work = Presets.builtIn().first { it.id == "work" }

    @Test fun screenOffRefreshesTheLockScreen() {
        val refreshed = mutableListOf<String>()
        val sync = LockScreenSync(context, current = { work }, refresh = { refreshed += it.id }, scope = CoroutineScope(Dispatchers.Unconfined))
        sync.start()
        context.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("work"), refreshed)
        sync.stop()
        context.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("work"), refreshed)
    }

    @Test fun startingTwiceListensOnce() {
        val refreshed = mutableListOf<String>()
        val sync = LockScreenSync(context, current = { work }, refresh = { refreshed += it.id }, scope = CoroutineScope(Dispatchers.Unconfined))
        sync.start(); sync.start()
        context.sendBroadcast(Intent(Intent.ACTION_SCREEN_OFF))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, refreshed.size)
        sync.stop()
    }
}

package io.shah.spaceslauncher.lock

import android.accessibilityservice.AccessibilityService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LockServiceTest {
    @After fun tearDown() { LockService.instance = null }

    @Test fun lockFailsWhileServiceIsOff() = assertEquals(false, LockService.lock())

    @Test fun lockUsesTheLockScreenAction() {
        val service = Robolectric.setupService(LockService::class.java)
        service.onServiceConnected()
        assertEquals(true, LockService.lock())
        assertEquals(listOf(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN), shadowOf(service).globalActionsPerformed)
        service.onUnbind(null)
        assertEquals(false, LockService.lock())
    }
}

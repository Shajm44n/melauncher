package io.shah.spaceslauncher.effects

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.model.QuietRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class QuietNotificationsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val nm = context.getSystemService(NotificationManager::class.java)
    private val quiet = QuietNotifications(context)

    @Before fun grant() {
        shadowOf(nm).setNotificationPolicyAccessGranted(true)
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
    }

    @Test fun enterSetsPriorityAndRemembersPrevious() {
        assertTrue(quiet.enter(QuietRule(enabled = true)))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_PRIORITY, nm.currentInterruptionFilter)
        val policy = nm.notificationPolicy
        assertTrue(policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS != 0)
        assertEquals(NotificationManager.Policy.PRIORITY_SENDERS_STARRED, policy.priorityCallSenders)
    }

    @Test fun leaveRestoresPrevious() {
        quiet.enter(QuietRule(enabled = true))
        quiet.leave()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
    }

    @Test fun leavingQuietSpaceDoesNotOverrideUserChange() {
        quiet.enter(QuietRule(enabled = true))
        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE) // user changed DND by hand
        quiet.leave()
        assertEquals(NotificationManager.INTERRUPTION_FILTER_NONE, nm.currentInterruptionFilter)
    }

    @Test fun enterWithoutAccessDoesNothing() {
        shadowOf(nm).setNotificationPolicyAccessGranted(false)
        assertFalse(quiet.hasAccess())
        assertFalse(quiet.enter(QuietRule(enabled = true)))
        assertEquals(NotificationManager.INTERRUPTION_FILTER_ALL, nm.currentInterruptionFilter)
    }

    @Test fun leaveRestoresUsersOwnPolicy() {
        val mine = NotificationManager.Policy(NotificationManager.Policy.PRIORITY_CATEGORY_EVENTS, 0, 0)
        nm.notificationPolicy = mine
        quiet.enter(QuietRule(enabled = true))
        quiet.leave()
        assertEquals(mine.priorityCategories, nm.notificationPolicy.priorityCategories)
    }
}

package io.shah.spaceslauncher.auto

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ConnectedDevicesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun refreshWithoutNearbyDevicesForgetsDevices() = runTest {
        shadowOf(context as Application).denyPermissions(android.Manifest.permission.BLUETOOTH_CONNECT)
        val d = ConnectedDevices(context)
        d.add("AA:BB:CC:DD:EE:FF")
        d.refresh()
        assertEquals(emptySet<String>(), d.all())
    }
}

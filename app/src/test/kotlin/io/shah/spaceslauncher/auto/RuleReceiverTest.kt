package io.shah.spaceslauncher.auto

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.shah.spaceslauncher.control.SpaceController
import io.shah.spaceslauncher.ui.FakeConfigRepository
import io.shah.spaceslauncher.ui.FakeEffects
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class RuleReceiverTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = FakeConfigRepository(autoConfig())
    private val devices = ConnectedDevices(context)
    private val auto = AutoSwitcher(store, SpaceController(store, FakeEffects()), clock = { mon(20) }, zone = { ZoneOffset.UTC },
        sensors = { Sensors(bluetooth = devices.all()) })
    private val car = context.getSystemService(BluetoothManager::class.java).adapter.getRemoteDevice("AA:BB:CC:DD:EE:FF")

    private suspend fun send(action: String) =
        RuleReceiver.handle(Intent(action).putExtra(BluetoothDevice.EXTRA_DEVICE, car), auto, devices, HeadsUp(context))

    @Test fun bluetoothConnectSwitches() = runTest {
        send(BluetoothDevice.ACTION_ACL_CONNECTED)
        assertEquals("drive", store.config.value!!.currentId)
        assertEquals("Car connected", store.config.value!!.lastAuto?.reason)
        send(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        assertEquals("routine", store.config.value!!.currentId)
        assertEquals(emptySet<String>(), devices.all())
    }

    @Test fun otherActionsDoNothing() = runTest {
        send("com.example.NOPE")
        assertEquals("routine", store.config.value!!.currentId)
    }
}

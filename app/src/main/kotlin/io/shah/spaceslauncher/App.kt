package io.shah.spaceslauncher

import android.app.Application

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Learn the Wi-Fi network early, so a process started by an alarm or Bluetooth knows it too.
        container.startWifi()
    }
}

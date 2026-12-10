package io.shah.spaceslauncher

import android.app.Application

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // A crash is counted (its type and our class it came from, nothing else) if usage sharing is on.
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { container.analytics.track(io.shah.spaceslauncher.analytics.Crashes.event(e)) }
            previous?.uncaughtException(t, e)
        }
        // Learn the Wi-Fi network early, so a process started by an alarm or Bluetooth knows it too.
        container.startWifi()
        container.lockScreen.start()
    }
}

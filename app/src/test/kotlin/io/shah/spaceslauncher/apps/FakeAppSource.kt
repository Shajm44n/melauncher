package io.shah.spaceslauncher.apps

import android.os.Process
import android.os.UserHandle
import io.shah.spaceslauncher.model.AppRef

class FakeAppSource(var apps: List<InstalledApp> = emptyList()) : AppSource {
    val launched = mutableListOf<AppRef>()
    var launchResult = true
    private var listener: (() -> Unit)? = null
    override fun load() = apps
    override fun launch(app: InstalledApp, sourceBounds: android.graphics.Rect?): Boolean {
        launched += app.ref; return launchResult
    }
    val webSearches = mutableListOf<String>()
    var webResult = true
    val webBrowsers = mutableListOf<String?>()
    override fun searchWeb(query: String, browserPkg: String?): Boolean { webSearches += query; webBrowsers += browserPkg; return webResult }
    override fun observe(onChange: () -> Unit) { listener = onChange }
    fun changed() = listener?.invoke()

    companion object {
        fun app(label: String, pkg: String = "pkg.${label.lowercase()}", user: UserHandle = Process.myUserHandle(), serial: Long = 0) =
            InstalledApp(AppRef(pkg, "$pkg.Main", serial), label, user)
    }
}

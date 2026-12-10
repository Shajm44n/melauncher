package io.shah.spaceslauncher.apps

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.Role
import io.shah.spaceslauncher.model.Slot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class InstalledApp(val ref: AppRef, val label: String, val user: UserHandle)

/** Where installed apps come from. The real one wraps [LauncherApps]; tests use a fake. */
interface AppSource {
    fun load(): List<InstalledApp>
    fun launch(app: InstalledApp, sourceBounds: Rect?): Boolean
    /** Opens the phone's web search with [query]; false when no app can. */
    /** Opens a web search, in [browserPkg] if given and able to, else in whatever handles it. */
    fun searchWeb(query: String, browserPkg: String? = null): Boolean
    fun observe(onChange: () -> Unit)
}

/** Every launchable app in every profile (personal, work profile, Secure Folder), sorted by label. */
class AppCatalog(private val source: AppSource) {
    private val _apps = MutableStateFlow(sorted(source.load()))
    val apps: StateFlow<List<InstalledApp>> = _apps

    init {
        source.observe { refresh() }
    }

    fun refresh() {
        _apps.value = sorted(source.load())
    }

    fun find(ref: AppRef): InstalledApp? = _apps.value.firstOrNull { it.ref == ref }

    fun findPackage(pkg: String): InstalledApp? =
        _apps.value.filter { it.ref.pkg == pkg }.minByOrNull { it.ref.userSerial }

    /** A slot's app, or null if it isn't installed (the slot then shows empty, never a guess). */
    fun resolve(slot: Slot, role: (Role) -> InstalledApp?): InstalledApp? = when (slot) {
        is Slot.Fixed -> find(slot.app)
        is Slot.ForRole -> role(slot.role)
    }

    fun launch(app: InstalledApp, sourceBounds: Rect? = null): Boolean = source.launch(app, sourceBounds)
    fun searchWeb(query: String, browserPkg: String? = null): Boolean = source.searchWeb(query, browserPkg)

    private fun sorted(list: List<InstalledApp>) = list.sortedWith(compareBy({ it.label.lowercase() }, { it.ref.userSerial }))
}

class LauncherAppsSource(context: Context) : AppSource {
    private val app = context.applicationContext
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    private val ownPackage = context.packageName

    override fun load(): List<InstalledApp> = users.userProfiles.flatMap { user ->
        val serial = users.getSerialNumberForUser(user)
        launcherApps.getActivityList(null, user)
            .filter { it.componentName.packageName != ownPackage }
            .map { InstalledApp(AppRef(it.componentName.packageName, it.componentName.className, serial), it.label.toString(), it.user) }
    }

    override fun launch(app: InstalledApp, sourceBounds: Rect?): Boolean = runCatching {
        // A paused work profile: ask Android to turn it on (it shows its own prompt) instead of failing.
        if (users.isQuietModeEnabled(app.user)) { users.requestQuietModeEnabled(false, app.user); return@runCatching true }
        launcherApps.startMainActivity(ComponentName(app.ref.pkg, app.ref.activity), app.user, sourceBounds, null)
        true
    }.getOrDefault(false)

    override fun searchWeb(query: String, browserPkg: String?): Boolean {
        fun intent() = android.content.Intent(android.content.Intent.ACTION_WEB_SEARCH)
            .putExtra(android.app.SearchManager.QUERY, query)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        if (browserPkg != null && runCatching { app.startActivity(intent().setPackage(browserPkg)) }.isSuccess) return true
        return runCatching { app.startActivity(intent()) }.isSuccess
    }

    override fun observe(onChange: () -> Unit) {
        launcherApps.registerCallback(object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onChange()
            override fun onPackageAdded(packageName: String, user: UserHandle) = onChange()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onChange()
            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = onChange()
        }, Handler(Looper.getMainLooper()))
    }
}

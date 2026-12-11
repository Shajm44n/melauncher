package io.shah.spaceslauncher

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import io.shah.spaceslauncher.switching.SpaceSwitcher
import io.shah.spaceslauncher.system.SpaceShortcuts
import io.shah.spaceslauncher.system.SpaceTileService
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import io.shah.spaceslauncher.control.SpaceController
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import io.shah.spaceslauncher.effects.WallpaperFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import io.shah.spaceslauncher.apps.AppCatalog
import io.shah.spaceslauncher.apps.IconLoader
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.apps.LauncherAppsSource
import io.shah.spaceslauncher.apps.RoleResolver
import io.shah.spaceslauncher.data.ConfigStore
import io.shah.spaceslauncher.effects.DeviceSpaceEffects
import io.shah.spaceslauncher.effects.QuietNotifications
import io.shah.spaceslauncher.effects.WallpaperApplier
import io.shah.spaceslauncher.effects.SpaceEffects
import io.shah.spaceslauncher.effects.SoundEffects
import io.shah.spaceslauncher.model.Role

/** Hand-wired dependencies, one per process. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val store = ConfigStore(app)
    val catalog = AppCatalog(LauncherAppsSource(app))
    val roles = RoleResolver(app, catalog)

    @Volatile private var roleCache: Pair<List<InstalledApp>, Map<String, Role>>? = null

    /** Which role (if any) an app fills, for its line glyph. Recomputed when apps change. */
    /** The current Space's icon overrides (package → role), kept up to date by the home screen. */
    @Volatile var iconOverrides: Map<String, String> = emptyMap()

    fun roleOf(app: InstalledApp): Role? {
        iconOverrides[app.ref.pkg]?.let { name -> runCatching { Role.valueOf(name) }.getOrNull()?.let { return it } }
        val apps = catalog.apps.value
        val cached = roleCache?.takeIf { it.first === apps }?.second
        val map = cached ?: Role.entries.mapNotNull { r -> roles.appFor(r)?.let { it.ref.pkg to r } }.toMap()
            .also { roleCache = apps to it }
        return map[app.ref.pkg]
    }

    val icons = IconLoader.forDevice(app, ::roleOf)

    /** The apps opened last, for the top of the app list. */
    val recents = io.shah.spaceslauncher.data.RecentsStore(app)

    val wallpaper = WallpaperApplier(app)
    val quiet = QuietNotifications(app)
    // Lazy: [scope] is declared below. Wallpaper writes run there, latest switch wins.
    val effects: SpaceEffects by lazy {
        DeviceSpaceEffects(wallpaper, quiet, wallpaperScope = scope, sound = SoundEffects(app), heldApps = { since ->
            notes.countsSince(since).map { (pkg, n) -> (catalog.findPackage(pkg)?.label ?: pkg) to n }
        })
    }

    /** Notifications from the listener service, in memory only. */
    val notes = io.shah.spaceslauncher.notify.NotificationHub()

    /** Work that outlives a screen: tile taps, intents, shortcut publishing. */
    val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default +
            // A failure in background work must never take the launcher process down.
            CoroutineExceptionHandler { _, e -> android.util.Log.w("Spaces", "background task failed", e) },
    )

    /** Secret that marks our own shortcut intents (see SpaceShortcuts.spaceIdFrom). Made once per install. */
    val shortcutToken: String by lazy {
        val prefs = app.getSharedPreferences("fx", Context.MODE_PRIVATE)
        prefs.getString("shortcutToken", null) ?: java.util.UUID.randomUUID().toString().also { prefs.edit().putString("shortcutToken", it).apply() }
    }
    val controller = SpaceController(store, effects)

    /** Redraws the lock screen for the current Space each time the screen goes off, so it keeps up with home's hour. */
    val lockScreen by lazy {
        io.shah.spaceslauncher.effects.LockScreenSync(
            app,
            current = { store.config.first()?.let { c -> c.spaces.firstOrNull { it.id == c.currentId } } },
            refresh = wallpaper::apply,
            scope = scope,
        )
    }

    /** Opt-in usage stats; see analytics.Privacy for what can be recorded. */
    val analytics = io.shah.spaceslauncher.analytics.Analytics(
        app.filesDir, BuildConfig.ANALYTICS_KEY, BuildConfig.ANALYTICS_HOST, BuildConfig.VERSION_NAME, android.os.Build.VERSION.SDK_INT,
        send = io.shah.spaceslauncher.analytics.HttpTransport(BuildConfig.ANALYTICS_HOST),
    )

    private val watching = java.util.concurrent.atomic.AtomicBoolean(false)

    /** Feature use, read off config changes (Space switches, themes, styles, rules), counted only when sharing is on. */
    private fun watchConfig() {
        if (!watching.compareAndSet(false, true)) return
        scope.launch {
            var previous: io.shah.spaceslauncher.model.LauncherConfig? = null
            store.config.filterNotNull().collect { c ->
                previous?.takeIf { it.firstRunDone }?.let { p -> io.shah.spaceslauncher.analytics.ConfigEvents.diff(p, c).forEach(analytics::track) }
                previous = c
            }
        }
    }

    /** The daily setup summary, then a send if a batch is ready. Network: runs on IO. */
    fun shareUsage() = scope.launch(Dispatchers.IO) {
        watchConfig()
        store.config.first()?.takeIf { it.firstRunDone }?.let(analytics::snapshot)
        analytics.flush()
    }

    val usage = io.shah.spaceslauncher.apps.UsageReader(app)

    /** Automatic switching: rules, the phone's sensors, alarms and the heads-up. */
    val devices = io.shah.spaceslauncher.auto.ConnectedDevices(app)
    val headsUp = io.shah.spaceslauncher.auto.HeadsUp(app)
    private val alarms = io.shah.spaceslauncher.auto.RuleAlarms(app)
    /** The Wi-Fi network's name while the launcher runs (needs precise location), else null. */
    @Volatile var wifiSsid: String? = null
    /** The watcher has reported at least once since the process started (or can't: no precise location). */
    @Volatile private var wifiReported = false
    private fun wifiKnown() = wifiReported ||
        app.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED
    val auto = io.shah.spaceslauncher.auto.AutoSwitcher(
        store, controller,
        sensors = { io.shah.spaceslauncher.auto.Sensors(devices.all(), wifiSsid, wifiKnown()) },
        onArm = { alarms.arm(it, System.currentTimeMillis(), java.time.ZoneId.systemDefault()) },
    )

    /** What the usage learner suggests, from last week's app use and Space switches. */
    val suggestions = io.shah.spaceslauncher.learn.Suggestions { config ->
        kotlinx.coroutines.withContext(Dispatchers.Default) {
            if (!usage.hasAccess()) return@withContext io.shah.spaceslauncher.learn.Tips(access = false, list = emptyList())
            val apps = catalog.apps.value
            val labels = apps.associate { it.ref to it.label }
            val tips = io.shah.spaceslauncher.model.UsageLearner.suggest(
                config, usage.spans(apps), label = { labels[it] ?: it.pkg },
                resolve = { slot -> catalog.resolve(slot, roles::appFor)?.ref }, now = System.currentTimeMillis(),
            )
            io.shah.spaceslauncher.learn.Tips(access = true, list = tips)
        }
    }

    /**
     * Keep shortcuts, the Quick Settings tile and icon overrides in step with the Spaces. Started by the
     * home screen, not at process start, so nothing opens the settings file before something needs it.
     */
    fun syncSystemSurfaces(context: Context) {
        if (syncing) return
        syncing = true
        // Icon overrides follow the current Space.
        scope.launch {
            store.config.filterNotNull().collect { c ->
                iconOverrides = SpaceSwitcher.current(c).iconOverrides
                runCatching { WallpaperFiles.prune(WallpaperFiles.dir(app), c) }
            }
        }
        // Rules, skips or heads-up changed: check now and re-arm the alarms.
        scope.launch {
            store.config.filterNotNull()
                .distinctUntilChanged { a, b ->
                    a.rules == b.rules && a.skips == b.skips && a.headsUpMinutes == b.headsUpMinutes &&
                        a.currentId == b.currentId && a.enteredAtMs == b.enteredAtMs
                }
                .collect { c ->
                    // A Bluetooth rule just added: learn what's connected now instead of waiting for the next connect.
                    if (c.rules.any { it.enabled && it.trigger is io.shah.spaceslauncher.model.Trigger.Bluetooth }) devices.refresh()
                    auto.check()
                }
        }
        startWifi()
        scope.launch {
            store.config.filterNotNull()
                .distinctUntilChanged { a, b ->
                    a.spaces.map { it.id to it.name } == b.spaces.map { it.id to it.name } &&
                        SpaceSwitcher.current(a).id == SpaceSwitcher.current(b).id
                }
                .collect { c ->
                    SpaceShortcuts.publish(app, c, shortcutToken)
                    runCatching { TileService.requestListeningState(app, ComponentName(app, SpaceTileService::class.java)) }
                }
        }
    }

    @Volatile private var syncing = false

    /** Watch the Wi-Fi network's name for Wi-Fi rules (does nothing without precise location). */
    fun startWifi() = io.shah.spaceslauncher.auto.WifiWatcher.start(app) { ssid ->
        val first = !wifiReported
        wifiReported = true
        if (ssid != wifiSsid || first) { wifiSsid = ssid; scope.launch { auto.check() } }
    }
}

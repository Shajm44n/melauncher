package io.shah.spaceslauncher

import kotlinx.coroutines.flow.first
import android.provider.Settings
import io.shah.spaceslauncher.model.AppRef
import io.shah.spaceslauncher.model.AppSorter
import io.shah.spaceslauncher.apps.InstalledApp
import io.shah.spaceslauncher.apps.UsageReader
import android.app.role.RoleManager
import android.content.Intent
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.shah.spaceslauncher.effects.WallpaperFiles
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.WallpaperSpec
import io.shah.spaceslauncher.system.SpaceShortcuts
import io.shah.spaceslauncher.system.SwitchSpaceReceiver
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeViewModel
import io.shah.spaceslauncher.ui.common.FormTheme
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import io.shah.spaceslauncher.ui.editor.SpaceEditorScreen
import io.shah.spaceslauncher.ui.editor.SpaceEditorViewModel
import io.shah.spaceslauncher.ui.firstrun.FirstRunScreen
import io.shah.spaceslauncher.ui.settings.SettingsScreen
import io.shah.spaceslauncher.ui.settings.SettingsViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeActivity : ComponentActivity() {
    private val container by lazy { (application as App).container }

    private sealed interface Screen {
        data object Home : Screen
        data class Editor(val id: String) : Screen
        data object Settings : Screen
    }

    private var screen by mutableStateOf<Screen>(Screen.Home)
    private var quietAccess by mutableStateOf(false)
    private var notesAccess by mutableStateOf(false)
    private var btAccess by mutableStateOf(false)
    private var wifiAccess by mutableStateOf(false)

    private fun granted(permission: String) = checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
    private fun refreshRuleAccess() {
        btAccess = android.os.Build.VERSION.SDK_INT < 31 || granted(android.Manifest.permission.BLUETOOTH_CONNECT)
        wifiAccess = granted(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }
    private val askPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refreshRuleAccess()
        if (wifiAccess) container.startWifi()
    }
    /** Asks for what's missing; once Android has stopped showing its dialog, opens this app's settings page instead. */
    private fun ask(vararg permissions: String, openSettings: Boolean = true) {
        val missing = permissions.filterNot(::granted)
        if (missing.isEmpty()) return
        val asked = getSharedPreferences("permissions", MODE_PRIVATE)
        val next = io.shah.spaceslauncher.permissions.PermissionAsk.next(
            askedBefore = missing.all { asked.getBoolean(it, false) },
            showRationale = missing.any(::shouldShowRequestPermissionRationale),
        )
        if (next == io.shah.spaceslauncher.permissions.PermissionAsk.Next.OPEN_SETTINGS) {
            if (!openSettings) return
            runCatching { startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$packageName"))) }
            return
        }
        asked.edit().apply { missing.forEach { putBoolean(it, true) } }.apply()
        askPermissions.launch(missing.toTypedArray())
    }

    /** Paired devices for Bluetooth rules; null until "Nearby devices" is allowed. */
    @android.annotation.SuppressLint("MissingPermission")
    private fun pairedDevices(): List<Pair<String, String>>? {
        if (!btAccess) return null
        return runCatching {
            getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
                .map { it.address to (it.name ?: it.address) }.sortedBy { it.second.lowercase() }
        }.getOrDefault(emptyList())
    }

    private val vm: HomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                HomeViewModel(
                    container.store, container.catalog, container.roles, container.effects, navigate = ::navigate, controller = container.controller,
                    nextAlarm = { getSystemService(android.app.AlarmManager::class.java)?.nextAlarmClock?.triggerTime },
                    suggestionCount = container.suggestions.state.map { it?.list?.size ?: 0 },
                    notes = container.notes.notes, openNote = container.notes::open,
                    track = container.analytics::track,
                )
            }
        }
    }

    private val settingsVm: SettingsViewModel by viewModels {
        viewModelFactory { initializer { SettingsViewModel(
                container.store, WallpaperFiles.dir(this@HomeActivity), onChanged = container.controller::reapplyCurrent,
                suggestions = container.suggestions, resolveRef = { slot -> container.catalog.resolve(slot, container.roles::appFor)?.ref },
            ) } }
    }

    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    /** The editor that asked for a photo, so the answer goes to the right Space. */
    private var photoFor: SpaceEditorViewModel? = null
    private var toneFor: SpaceEditorViewModel? = null

    /** The phone's ringtone picker. If "Modify system settings" is missing, the editor says so and offers Allow. */
    private val pickTone = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        toneFor?.setRingtone(uri?.toString())
    }

    private var writeSettings by mutableStateOf(true)
    private var lockAccess by mutableStateOf(false)
    private var sharingOn by mutableStateOf(false)

    private fun openWriteSettings() {
        runCatching { startActivity(Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS, android.net.Uri.parse("package:$packageName"))) }
    }

    private fun ringtoneName(uri: String): String =
        runCatching { android.media.RingtoneManager.getRingtone(this, android.net.Uri.parse(uri))?.getTitle(this) }.getOrNull() ?: "Chosen ringtone"
    /** Saved across recreation (the photo picker can outlive this activity), so the photo still lands. */
    private var photoSpaceId: String? = null
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = photoSpaceId ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        val editor = photoFor
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val name = WallpaperFiles.importPhoto(this@HomeActivity, uri)
            when {
                name == null -> editor?.photoFailed()
                editor != null -> editor.setWallpaper(WallpaperSpec.Photo(name))
                else -> {
                    container.store.update { c -> c.copy(spaces = c.spaces.map { if (it.id == id) it.copy(wallpaper = WallpaperSpec.Photo(name)) else it }) }
                    container.controller.reapplyCurrent()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        photoSpaceId?.let { outState.putString(PHOTO_FOR, it) }
    }
    private val exportBackup = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) settingsVm.export { contentResolver.openOutputStream(uri) }
    }
    private val importBackup = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) settingsVm.import { contentResolver.openInputStream(uri) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A launcher never closes on Back: Back leaves the editor or settings, otherwise returns home.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = if (screen != Screen.Home) screen = Screen.Home else vm.onHome()
        })
        photoSpaceId = savedInstanceState?.getString(PHOTO_FOR)
        if (savedInstanceState == null) handleSwitchIntent(intent)
        container.syncSystemSurfaces(this)
        setContent {
            // null = still loading; false = no config yet, so first run.
            val configured by remember { container.store.config.map { it != null } }.collectAsStateWithLifecycle(null)
            if (configured == false) {
                FirstRunScreen(
                    onRequestHome = ::requestHomeRole,
                    hasUsageAccess = usage::hasAccess,
                    onRequestUsage = ::openUsageAccess,
                    sortApps = ::sortApps,
                    onFinish = ::finishFirstRun,
                )
                return@setContent
            }
            val apps by container.catalog.apps.collectAsStateWithLifecycle()
            val resolve = { slot: io.shah.spaceslauncher.model.Slot -> container.catalog.resolve(slot, container.roles::appFor) }
            when (val s = screen) {
                is Screen.Editor -> FormTheme {
                    val editor: SpaceEditorViewModel = viewModel(key = "edit-${s.id}", factory = viewModelFactory { initializer { SpaceEditorViewModel(container.store, s.id, onChanged = container.controller::reapplyCurrent) } })
                    SpaceEditorScreen(
                        editor, apps, resolve, quietAccess, onAllowQuiet = ::openQuietAccess,
                        pauseGroups = container.roles::packagesFor,
                        onPickPhoto = { photoFor = editor; photoSpaceId = s.id; pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onPickRingtone = {
                            toneFor = editor
                            pickTone.launch(
                                Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                                    .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_RINGTONE)
                                    .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false),
                            )
                        },
                        ringtoneName = ::ringtoneName,
                        writeSettings = writeSettings,
                        onAllowWriteSettings = ::openWriteSettings,
                        iconPacks = remember { io.shah.spaceslauncher.apps.IconPacks(this@HomeActivity).installed() },
                        bluetoothDevices = ::pairedDevices,
                        onAllowBluetooth = { if (android.os.Build.VERSION.SDK_INT >= 31) ask(android.Manifest.permission.BLUETOOTH_CONNECT) },
                        wifiAccess = wifiAccess,
                        currentWifi = { container.wifiSsid },
                        onAllowWifi = { ask(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION) },
                        onScheduleOn = { if (android.os.Build.VERSION.SDK_INT >= 33) ask(android.Manifest.permission.POST_NOTIFICATIONS, openSettings = false) },
                        is24Hour = android.text.format.DateFormat.is24HourFormat(this@HomeActivity),
                        onClose = { screen = Screen.Home },
                    )
                }
                Screen.Settings -> FormTheme {
                    SettingsScreen(
                        settingsVm, apps, resolve, quietAccess, onAllowQuiet = ::openQuietAccess,
                        onEditSpace = { screen = Screen.Editor(it) },
                        onExport = { exportBackup.launch("spaces-backup.zip") },
                        onImport = { importBackup.launch(arrayOf("application/zip", "application/octet-stream")) },
                        onClose = { screen = Screen.Home },
                        onAllowUsage = ::openUsageAccess,
                        notesAccess = notesAccess,
                        onAllowNotes = { runCatching { startActivity(io.shah.spaceslauncher.notify.SpacesNotificationListener.requestAccessIntent()) } },
                        is24Hour = android.text.format.DateFormat.is24HourFormat(this@HomeActivity),
                        lockAccess = lockAccess,
                        sensitiveServices = BuildConfig.SENSITIVE_SERVICES,
                        sharing = io.shah.spaceslauncher.ui.settings.Sharing(
                            sharingOn, container.analytics.configured, pending = container.analytics::pending,
                            setOn = { on -> container.analytics.consent = on; sharingOn = on },
                            resetId = container.analytics::resetId,
                        ),
                        onAllowLock = { runCatching { startActivity(io.shah.spaceslauncher.lock.LockService.settingsIntent()) } },
                        ruleNote = { r ->
                            settingsVm.config.value?.let { c ->
                                io.shah.spaceslauncher.ui.common.pauseNote(c, r, System.currentTimeMillis(), java.time.ZoneId.systemDefault(), android.text.format.DateFormat.is24HourFormat(this@HomeActivity))
                            }
                        },
                    )
                }
                Screen.Home -> {
                    val state by vm.state.collectAsStateWithLifecycle()
                    val wallpaperSpec = state?.space?.wallpaper
                    val space = state?.space
                    val photo by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, wallpaperSpec) {
                        value = space?.let { withContext(kotlinx.coroutines.Dispatchers.IO) { container.wallpaper.currentBitmap(it) } }
                    }
                    CompositionLocalProvider(LocalIconLoader provides container.icons, LocalWallpaper provides photo) {
                        state?.let { HomeHost(it, vm) }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        quietAccess = container.quiet.hasAccess()
        writeSettings = android.provider.Settings.System.canWrite(this)
        lockAccess = io.shah.spaceslauncher.lock.LockService.isOn(this)
        sharingOn = container.analytics.consent
        container.shareUsage()
        notesAccess = io.shah.spaceslauncher.notify.SpacesNotificationListener.hasAccess(this)
        refreshRuleAccess()
        // Look at app use again now and then (at most every six hours), off the main thread.
        lifecycleScope.launch { container.store.config.first()?.takeIf { it.firstRunDone }?.let { container.suggestions.refresh(it) } }
        // Alarms are inexact: catch up on a rule change that happened while the phone slept.
        container.scope.launch { container.auto.check() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) { screen = Screen.Home; vm.onHome() }
        handleSwitchIntent(intent)
    }

    /** Shortcuts switch Space; a long-press on the Quick Settings tile opens the picker. */
    private fun handleSwitchIntent(intent: Intent?) {
        when {
            intent == null -> Unit
            intent.action == SwitchSpaceReceiver.ACTION ->
                SpaceShortcuts.spaceIdFrom(intent, container.shortcutToken)?.let(vm::onSelectSpace)
            intent.action == TileService.ACTION_QS_TILE_PREFERENCES || intent.getBooleanExtra(EXTRA_OPEN_PICKER, false) ->
                vm.onOpenPicker()
        }
    }

    private fun openQuietAccess() { runCatching { startActivity(container.quiet.requestAccessIntent()) } }

    /** The only system request in first run: ask to be the Home app (the user may say no). */
    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java) ?: return
        if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            runCatching { homeRole.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
        }
    }

    private val usage get() = container.usage

    private fun openUsageAccess() {
        runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
    }

    /** Each built-in Space's apps, chosen from last week's usage (empty without access). */
    private fun sortApps(): Map<String, List<InstalledApp>> {
        val apps = container.catalog.apps.value
        val byRef = apps.associateBy { it.ref }
        return AppSorter.picks(usage.read(apps)).mapValues { (_, refs) -> refs.mapNotNull(byRef::get) }
    }

    private fun finishFirstRun(chosen: Set<String>, picks: Map<String, List<AppRef>>) {
        lifecycleScope.launch {
            container.store.replace(Presets.initialConfig(chosen, picks = picks).copy(firstRunDone = true))
            container.controller.enterCurrent() // wallpaper and quiet for the first Space
        }
    }

    private fun navigate(nav: HomeViewModel.Nav) {
        screen = when (nav) {
            is HomeViewModel.Nav.EditSpace -> Screen.Editor(nav.id)
            HomeViewModel.Nav.Settings -> Screen.Settings
            HomeViewModel.Nav.Lock -> {
                container.analytics.track(io.shah.spaceslauncher.analytics.Event("lock_used"))
                if (!io.shah.spaceslauncher.lock.LockService.lock()) {
                    android.widget.Toast.makeText(this, "Turn on “Spaces: double-tap to lock” in Accessibility", android.widget.Toast.LENGTH_LONG).show()
                    runCatching { startActivity(io.shah.spaceslauncher.lock.LockService.settingsIntent()) }
                }
                return
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_PICKER = "open_picker"
        private const val PHOTO_FOR = "photoFor"
    }
}

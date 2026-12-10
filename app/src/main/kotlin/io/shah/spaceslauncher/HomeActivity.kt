package io.shah.spaceslauncher

import android.app.role.RoleManager
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import io.shah.spaceslauncher.ui.firstrun.FirstRunScreen
import kotlinx.coroutines.flow.map
import android.service.quicksettings.TileService
import io.shah.spaceslauncher.system.SwitchSpaceReceiver
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.shah.spaceslauncher.model.Presets
import io.shah.spaceslauncher.model.ThemeId
import io.shah.spaceslauncher.ui.HomeHost
import io.shah.spaceslauncher.ui.HomeViewModel
import io.shah.spaceslauncher.ui.common.LocalIconLoader
import io.shah.spaceslauncher.ui.common.LocalWallpaper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeActivity : ComponentActivity() {
    private val container by lazy { (application as App).container }

    private val vm: HomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                HomeViewModel(container.store, container.catalog, container.roles, container.effects, navigate = ::navigate, controller = container.controller)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A launcher never closes on Back: Back just returns home to a clean state.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = vm.onHome()
        })
        if (savedInstanceState == null) handleSwitchIntent(intent)
        container.syncSystemSurfaces(this)
        setContent {
            // null = still loading; false = no config yet, so first run.
            val configured by remember { container.store.config.map { it != null } }.collectAsStateWithLifecycle(null)
            if (configured == false) {
                FirstRunScreen(onRequestHome = ::requestHomeRole, onFinish = ::finishFirstRun)
                return@setContent
            }
            val state by vm.state.collectAsStateWithLifecycle()
            val wallpaperSpec = state?.space?.wallpaper
            val photo = androidx.compose.runtime.remember(wallpaperSpec) { state?.space?.let(container.wallpaper::currentBitmap) }
            CompositionLocalProvider(LocalIconLoader provides container.icons, LocalWallpaper provides photo) {
                state?.let { HomeHost(it, vm) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.onHome()
        handleSwitchIntent(intent)
    }

    /** Shortcuts switch Space; a long-press on the Quick Settings tile opens the picker. */
    private fun handleSwitchIntent(intent: Intent?) {
        when {
            intent == null -> Unit
            intent.action == SwitchSpaceReceiver.ACTION ->
                intent.getStringExtra(SwitchSpaceReceiver.EXTRA_ID)?.let(vm::onSelectSpace)
            intent.action == TileService.ACTION_QS_TILE_PREFERENCES || intent.getBooleanExtra(EXTRA_OPEN_PICKER, false) ->
                vm.onOpenPicker()
        }
    }

    companion object { const val EXTRA_OPEN_PICKER = "open_picker" }

    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    /** The only system request in first run: ask to be the Home app (the user may say no). */
    private fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java) ?: return
        if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            runCatching { homeRole.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME)) }
        }
    }

    private fun finishFirstRun(chosen: Set<String>, theme: ThemeId) {
        lifecycleScope.launch {
            container.store.replace(Presets.initialConfig(chosen, theme).copy(firstRunDone = true))
            container.controller.enterCurrent() // wallpaper and quiet for the first Space
        }
    }

    private fun navigate(nav: HomeViewModel.Nav) {
        // Editor and settings arrive in Task 13.
    }
}

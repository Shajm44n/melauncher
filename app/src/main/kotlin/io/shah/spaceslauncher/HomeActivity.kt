package io.shah.spaceslauncher

import android.content.Intent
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
        // Until first run exists (Task 12): start with all built-in Spaces.
        lifecycleScope.launch {
            if (container.store.config.first() == null) {
                container.store.replace(Presets.initialConfig(Presets.builtIn().map { it.id }.toSet(), ThemeId.GLASS))
            }
        }
        if (savedInstanceState == null) handleSwitchIntent(intent)
        container.syncSystemSurfaces(this)
        setContent {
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

    private fun navigate(nav: HomeViewModel.Nav) {
        // Editor and settings arrive in Task 13.
    }
}

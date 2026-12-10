package io.shah.spaceslauncher.system

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.shah.spaceslauncher.App
import io.shah.spaceslauncher.switching.SpaceSwitcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Quick Settings tile: shows the current Space; tap for the next one; long-press opens the picker. */
class SpaceTileService : TileService() {
    private val container get() = (application as App).container

    override fun onStartListening() = refresh()

    override fun onClick() {
        container.scope.launch {
            container.controller.next()
            refresh()
        }
    }

    private fun refresh() {
        container.scope.launch {
            val c = container.store.config.first() ?: return@launch
            val tile = qsTile ?: return@launch
            tile.label = "Space"
            tile.subtitle = SpaceSwitcher.current(c).name
            tile.state = Tile.STATE_ACTIVE
            tile.updateTile()
        }
    }
}

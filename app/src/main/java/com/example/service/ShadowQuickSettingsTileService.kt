package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.data.LauncherPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ShadowQuickSettingsTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val settings = LauncherPreferences(applicationContext).settingsFlow.first()
            updateTileState(settings.edgeLightningEnabled)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val prefs = LauncherPreferences(applicationContext)
            val current = prefs.settingsFlow.first()
            val next = !current.edgeLightningEnabled
            prefs.setEdgeLightningEnabled(next)
            updateTileState(next)
        }
    }

    private fun updateTileState(enabled: Boolean) {
        qsTile?.apply {
            state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Shadow System"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (enabled) "Lightning ON" else "Lightning OFF"
            }
            updateTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}

package com.notispool.app.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.notispool.app.NotispoolApp
import com.notispool.app.util.SpoolLogger

/**
 * Quick Settings tile to Pause / Resume notification capture without revoking OS permissions.
 */
class NotispoolTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        val repo = (application as NotispoolApp).repository
        val nextPaused = !repo.settings.value.capturePaused
        repo.setCapturePaused(nextPaused)
        SpoolLogger.i("Tile", if (nextPaused) "Capture PAUSED" else "Capture RESUMED")
        if (NotiListenerService.isEnabled(this) && repo.settings.value.keepAliveEnabled) {
            if (KeepAliveService.isRunning) {
                KeepAliveService.updateCounts(this, 0, 0, 0)
            } else {
                KeepAliveService.start(this)
            }
        }
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        if (!NotiListenerService.isEnabled(this)) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "No access"
            tile.updateTile()
            return
        }
        val repo = (application as NotispoolApp).repository
        val paused = repo.settings.value.capturePaused
        tile.state = if (paused) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = if (paused) "Paused" else "Notispool"
        tile.updateTile()
    }
}

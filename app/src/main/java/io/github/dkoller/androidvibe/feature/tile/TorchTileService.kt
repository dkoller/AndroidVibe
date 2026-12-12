package io.github.dkoller.androidvibe.feature.tile

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick-settings tile that switches the flashlight. */
class TorchTileService : TileService() {
    private val cameras by lazy { getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    private val flashId by lazy {
        runCatching {
            cameras.cameraIdList.firstOrNull { cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()
    }
    private var on = false
    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == flashId) { on = enabled; render() }
        }
    }

    override fun onStartListening() {
        cameras.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        render()
    }

    override fun onStopListening() = cameras.unregisterTorchCallback(callback)

    override fun onClick() {
        val id = flashId ?: return
        runCatching { cameras.setTorchMode(id, !on) }
    }

    private fun render() {
        val tile = qsTile ?: return
        tile.state = when {
            flashId == null -> Tile.STATE_UNAVAILABLE
            on -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}

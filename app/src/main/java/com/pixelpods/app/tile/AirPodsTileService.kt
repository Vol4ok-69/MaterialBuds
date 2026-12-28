package com.pixelpods.app.tile

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pixelpods.app.MainActivity
import com.pixelpods.app.data.AirPodsRepository
import com.pixelpods.app.ui.i18n.resolveStrings

class AirPodsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        AirPodsRepository.init(this)
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val state = AirPodsRepository.state.value
        val s = resolveStrings(state.languageOverride)
        tile.label = state.deviceName
        tile.subtitle = state.summaryString(s.summaryCasePrefix, s.summaryDisconnected)
        tile.state = if (state.isConnected) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        fun requestListeningState(context: Context) {
            requestListeningState(
                context,
                ComponentName(context, AirPodsTileService::class.java)
            )
        }
    }
}

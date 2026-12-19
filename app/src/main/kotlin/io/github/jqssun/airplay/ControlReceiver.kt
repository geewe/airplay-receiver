package io.github.jqssun.airplay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import io.github.jqssun.airplay.service.AirPlayService

/**
 * Control API for TvBoxSettings (protected by DUMP permission, held by the privileged settings app):
 *  - CONTROL_START   start AirPlay receiver
 *  - CONTROL_STOP    stop AirPlay receiver
 *  - CONTROL_SET_NAME  update device name (extra "value")
 */
class ControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> {
                val si = Intent(context, AirPlayService::class.java)
                    .setAction(AirPlayService.ACTION_START_SERVER)
                ContextCompat.startForegroundService(context, si)
            }
            ACTION_STOP -> {
                context.stopService(Intent(context, AirPlayService::class.java))
            }
            ACTION_SET_NAME -> {
                val name = intent.getStringExtra(EXTRA_VALUE)?.trim()
                if (!name.isNullOrEmpty()) {
                    val prefs = context.getSharedPreferences(Prefs.NAME, Context.MODE_PRIVATE)
                    prefs.edit().putString(Prefs.SERVER_NAME.key, name).apply()
                    AirplayStatus.serverName = name
                }
            }
        }
    }

    companion object {
        const val ACTION_START = "io.github.jqssun.airplay.CONTROL_START"
        const val ACTION_STOP = "io.github.jqssun.airplay.CONTROL_STOP"
        const val ACTION_SET_NAME = "io.github.jqssun.airplay.CONTROL_SET_NAME"
        const val EXTRA_VALUE = "value"
    }
}

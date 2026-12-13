package com.namazvakti.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Receives OS-delivered passive location updates (Mode 2) when the user has granted
 * background location permission and moved at least the configured threshold distance.
 */
class AutoLocationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_PASSIVE_LOCATION_UPDATE) return
        val location: Location? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED, Location::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED)
        }
        val appCtx = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000L) {
                    AutoLocationManager.checkAndUpdateIfMoved(
                        context = appCtx,
                        incomingLocation = location,
                        allowNetworkFallback = false,
                        ignoreCooldown = true,
                        postNotification = true
                    )
                }
            } finally {
                runCatching { pending.finish() }
            }
        }
    }

    companion object {
        const val ACTION_PASSIVE_LOCATION_UPDATE = "com.namazvakti.app.ACTION_PASSIVE_LOCATION_UPDATE"
    }
}

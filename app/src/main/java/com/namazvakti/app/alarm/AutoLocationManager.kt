package com.namazvakti.app.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.R
import com.namazvakti.app.service.FloatingCountdownOverlayService
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class AutoLocationCheckResult(
    val updated: Boolean,
    val oldTitle: String = "",
    val newTitle: String = "",
    val distanceKm: Int = 0
)

/**
 * Pure decision logic for automatic city updates (easy to unit-test without Android framework mocks).
 */
object AutoLocationPolicy {
    const val MAX_ACCEPTABLE_ACCURACY_METERS = 10_000f

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0).pow(2)
        return 6371.0088 * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun shouldSwitchLocation(
        savedLat: Double,
        savedLon: Double,
        newLat: Double,
        newLon: Double,
        accuracyMeters: Float,
        thresholdKm: Int
    ): Pair<Boolean, Double> {
        if ((newLat == 0.0 && newLon == 0.0) || newLat !in -90.0..90.0 || newLon !in -180.0..180.0) {
            return false to 0.0
        }
        if (accuracyMeters < 0f || accuracyMeters > MAX_ACCEPTABLE_ACCURACY_METERS) {
            return false to 0.0
        }
        val dist = haversineKm(savedLat, savedLon, newLat, newLon)
        val safeThreshold = thresholdKm.coerceAtLeast(10).toDouble()
        return (dist >= safeThreshold) to dist
    }
}

/**
 * Hybrid ultra-low-battery automatic location updater:
 * - Mode 1 (Default, ~0% battery, foreground location permission only):
 *   On app open and device timezone change, checks Android's cached/network location (never wakes GPS).
 * - Mode 2 (Optional, <0.1% battery/day, requires ACCESS_BACKGROUND_LOCATION "Allow all the time"):
 *   Registers a zero-RAM OS PendingIntent on LocationManager.PASSIVE_PROVIDER with minDistance = thresholdKm.
 *   Only wakes AutoLocationReceiver when another app/cell update already occurred AND the user moved >= thresholdKm.
 */
object AutoLocationManager {

    private const val PREFS_STATE = "auto_location_state"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val FOREGROUND_COOLDOWN_MS = 5L * 60L * 1000L
    private const val PASSIVE_MIN_TIME_MS = 20L * 60L * 1000L
    private const val REQ_PASSIVE_LOCATION = 4211
    const val AUTO_LOCATION_NOTIF_ID = 4210
    private val checkMutex = Mutex()

    fun hasFineLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasForegroundPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    fun hasBackgroundPermission(context: Context): Boolean {
        if (!hasForegroundPermission(context)) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun createAppSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun passivePendingIntent(context: Context): PendingIntent {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, AutoLocationReceiver::class.java).apply {
            action = AutoLocationReceiver.ACTION_PASSIVE_LOCATION_UPDATE
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(appCtx, REQ_PASSIVE_LOCATION, intent, flags)
    }

    /**
     * Registers or removes the zero-GPS PASSIVE_PROVIDER PendingIntent according to settings & permissions.
     */
    @SuppressLint("MissingPermission")
    fun syncPassiveListener(context: Context) {
        val appCtx = context.applicationContext
        val app = appCtx as? NamazApp ?: return
        val settings = app.settingsRepository.current()
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val pi = passivePendingIntent(appCtx)

        val shouldEnablePassive = settings.autoLocationUpdateEnabled &&
            settings.backgroundAutoLocationEnabled &&
            hasBackgroundPermission(appCtx)

        runCatching { lm.removeUpdates(pi) }
        if (!shouldEnablePassive) return

        val minDistanceMeters = (settings.autoLocationThresholdKm.coerceIn(10, 150) * 1000f)
        // PASSIVE_PROVIDER requires ACCESS_FINE_LOCATION; fall back to NETWORK/FUSED when only Coarse is granted.
        val provider = when {
            hasFineLocationPermission(appCtx) -> LocationManager.PASSIVE_PROVIDER
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> LocationManager.FUSED_PROVIDER
            else -> LocationManager.NETWORK_PROVIDER
        }
        runCatching {
            lm.requestLocationUpdates(
                provider,
                PASSIVE_MIN_TIME_MS,
                minDistanceMeters,
                pi
            )
        }
    }

    /**
     * Checks whether the device moved significantly beyond the user's configured km threshold.
     * Never activates GPS satellites.
     */
    suspend fun checkAndUpdateIfMoved(
        context: Context,
        incomingLocation: Location? = null,
        allowNetworkFallback: Boolean = false,
        ignoreCooldown: Boolean = false,
        postNotification: Boolean = false
    ): AutoLocationCheckResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val app = appCtx as? NamazApp ?: return@withContext AutoLocationCheckResult(false)
        val settings = app.settingsRepository.current()

        if (!settings.autoLocationUpdateEnabled) return@withContext AutoLocationCheckResult(false)
        if (!hasForegroundPermission(appCtx)) return@withContext AutoLocationCheckResult(false)
        if (!checkMutex.tryLock()) return@withContext AutoLocationCheckResult(false)

        try {
            val statePrefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            if (!ignoreCooldown && incomingLocation == null) {
                val lastCheck = statePrefs.getLong(KEY_LAST_CHECK_MS, 0L)
                if (nowMs - lastCheck in 0L until FOREGROUND_COOLDOWN_MS) {
                    return@withContext AutoLocationCheckResult(false)
                }
            }
            statePrefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()

            val loc = incomingLocation ?: app.locationRepository.acquireLowPowerCoordinates(allowNetworkFallback)
                ?: return@withContext AutoLocationCheckResult(false)

            val saved = settings.location
            val (shouldSwitch, distKm) = AutoLocationPolicy.shouldSwitchLocation(
                savedLat = saved.latitude,
                savedLon = saved.longitude,
                newLat = loc.latitude,
                newLon = loc.longitude,
                accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 500f,
                thresholdKm = settings.autoLocationThresholdKm
            )
            if (!shouldSwitch) return@withContext AutoLocationCheckResult(false)

            val resolved = app.locationRepository.resolveCoordinatesToLocation(loc.latitude, loc.longitude)
            val oldTitle = saved.displayTitle
            val updatedSettings = app.settingsRepository.update { it.copy(location = resolved) }

            // Pre-fetch fresh monthly prayer times for the new city (avoid duplicate fetch when tomorrow is in same month)
            val zone = runCatching { ZoneId.of(resolved.timezoneId) }.getOrDefault(ZoneId.systemDefault())
            val today = LocalDate.now(zone)
            val tomorrow = today.plusDays(1)
            runCatching {
                app.prayerTimesRepository.getOrFetchPrayerDay(
                    date = today,
                    location = resolved,
                    method = updatedSettings.calculationMethod,
                    forceRefresh = true
                )
                if (tomorrow.monthValue != today.monthValue || tomorrow.year != today.year) {
                    app.prayerTimesRepository.getOrFetchPrayerDay(
                        date = tomorrow,
                        location = resolved,
                        method = updatedSettings.calculationMethod,
                        forceRefresh = true
                    )
                }
            }

            PrayerAlarmScheduler.rescheduleAll(appCtx, updatedSettings, app.prayerTimesRepository)
            PrayerWidgetProvider.updateAll(appCtx)
            PrayerTimelineWidgetProvider.updateAll(appCtx)
            OngoingPrayerNotificationHelper.update(appCtx)
            if (!postNotification) {
                FloatingCountdownOverlayService.sync(
                    appCtx,
                    enabled = updatedSettings.floatingBadgeEnabled
                )
            }

            val roundedKm = distKm.roundToInt().coerceAtLeast(1)
            if (postNotification) {
                postLocationUpdatedNotification(appCtx, oldTitle, resolved.displayTitle, roundedKm)
            }

            AutoLocationCheckResult(
                updated = true,
                oldTitle = oldTitle,
                newTitle = resolved.displayTitle,
                distanceKm = roundedKm
            )
        } finally {
            checkMutex.unlock()
        }
    }

    private fun postLocationUpdatedNotification(
        context: Context,
        oldTitle: String,
        newTitle: String,
        distanceKm: Int
    ) {
        if (!CountdownNotificationHelper.canPostNotifications(context)) return
        NotificationChannels.createAll(context)
        val openPi = PendingIntent.getActivity(
            context,
            AUTO_LOCATION_NOTIF_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUTO_SILENT)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle("Konum Güncellendi: $newTitle")
            .setContentText("$oldTitle → $newTitle ($distanceKm km) • Vakitler ve alarmlar yenilendi.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(30L * 60L * 1000L)
            .setContentIntent(openPi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(AUTO_LOCATION_NOTIF_ID, notif)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        } catch (_: Throwable) {
            // Ignore OEM notification failures
        }
    }
}

package com.namazvakti.app.alarm

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.R
import com.namazvakti.app.service.AutoSilentService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AutoSilentStatus(
    val isActive: Boolean = false,
    val prayerName: String = "",
    val restoreAtMillis: Long = 0L
)

internal data class VolumeRestorePlan(
    val targetRingerMode: Int,
    val ringVolume: Int?,
    val notifVolume: Int?,
    val sysVolume: Int?
)

/**
 * Silences the phone purely via AudioManager Silent Mode (RINGER_MODE_SILENT)
 * and ring/notification stream muting — WITHOUT turning on Do Not Disturb (Rahatsız Etme).
 * Always delegates audio-mode transitions through AutoSilentService (mediaPlayback FGS)
 * so Android 17+ Background Audio Hardening never silently drops the call.
 */
object AutoSilentManager {
    private const val PREFS_NAME = "namaz_auto_silent_state"
    private const val KEY_ACTIVE = "active"
    private const val KEY_PRAYER_NAME = "prayer_name"
    private const val KEY_RESTORE_AT = "restore_at"
    private const val KEY_PREV_RINGER = "prev_ringer"
    private const val KEY_PREV_RING_VOL = "prev_ring_vol"
    private const val KEY_PREV_NOTIF_VOL = "prev_notif_vol"
    private const val KEY_PREV_SYS_VOL = "prev_sys_vol"
    private const val KEY_USED_FALLBACK_MUTE = "used_fallback_mute"

    private const val NOTIFICATION_ID_SILENT = 4201
    private const val NOTIFICATION_ID_RESTORED = 4202

    private val _status = MutableStateFlow(AutoSilentStatus())
    val status: StateFlow<AutoSilentStatus> = _status.asStateFlow()

    fun syncState(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        val restoreAt = prefs.getLong(KEY_RESTORE_AT, 0L)
        val prayer = prefs.getString(KEY_PRAYER_NAME, "") ?: ""
        if (active && restoreAt > System.currentTimeMillis()) {
            _status.value = AutoSilentStatus(true, prayer, restoreAt)
        } else {
            if (active) {
                prefs.edit().putBoolean(KEY_ACTIVE, false).putLong(KEY_RESTORE_AT, 0L).apply()
            }
            _status.value = AutoSilentStatus(false)
        }
    }

    /** Android requires notification policy access solely to allow AudioManager.RINGER_MODE_SILENT. */
    fun hasSilentModePermission(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.isNotificationPolicyAccessGranted == true
    }

    /** Public entry point: runs inside AutoSilentService FGS for Android 17+ compatibility. */
    fun enterSilentMode(
        context: Context,
        prayerName: String,
        durationSeconds: Long
    ): Boolean = AutoSilentService.startEnterSilent(context, prayerName, durationSeconds)

    /** Public entry point: runs inside AutoSilentService FGS for Android 17+ compatibility. */
    fun restoreSoundMode(
        context: Context,
        restoreAlwaysLoud: Boolean,
        isManual: Boolean = false
    ) {
        AutoSilentService.startRestoreSound(context, restoreAlwaysLoud, isManual)
    }

    /** Executed directly from AutoSilentService while in active Foreground Service state. */
    internal fun applySilentModeNow(
        context: Context,
        prayerName: String,
        durationSeconds: Long,
        postStandaloneNotification: Boolean
    ): Boolean {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val hasFullSilentPerm = hasSilentModePermission(appCtx)

        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val alreadyActive = prefs.getBoolean(KEY_ACTIVE, false) &&
            prefs.getLong(KEY_RESTORE_AT, 0L) > System.currentTimeMillis()

        val prevRinger = if (alreadyActive) {
            prefs.getInt(KEY_PREV_RINGER, AudioManager.RINGER_MODE_NORMAL)
        } else {
            am.ringerMode
        }
        val prevRingVol = if (alreadyActive) {
            prefs.getInt(KEY_PREV_RING_VOL, -1)
        } else if (prevRinger == AudioManager.RINGER_MODE_NORMAL) {
            am.getStreamVolume(AudioManager.STREAM_RING)
        } else {
            -1
        }
        val prevNotifVol = if (alreadyActive) {
            prefs.getInt(KEY_PREV_NOTIF_VOL, -1)
        } else if (prevRinger == AudioManager.RINGER_MODE_NORMAL) {
            am.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        } else {
            -1
        }
        val prevSysVol = if (alreadyActive) {
            prefs.getInt(KEY_PREV_SYS_VOL, -1)
        } else if (prevRinger == AudioManager.RINGER_MODE_NORMAL) {
            am.getStreamVolume(AudioManager.STREAM_SYSTEM)
        } else {
            -1
        }

        // Put phone into pure Silent Mode (🔕) — NEVER enable Do Not Disturb (setInterruptionFilter)!
        var applied = false
        var usedFallbackMute = if (alreadyActive) prefs.getBoolean(KEY_USED_FALLBACK_MUTE, false) else false
        if (hasFullSilentPerm) {
            runCatching {
                am.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
            applied = (am.ringerMode == AudioManager.RINGER_MODE_SILENT)
        }

        if (!applied && !hasFullSilentPerm) {
            // Fallback: switch to vibrate only when full silent (policy) permission is not granted;
            // when hasFullSilentPerm == true, return false so AutoSilentService retries RINGER_MODE_SILENT.
            usedFallbackMute = true
            if (am.ringerMode != AudioManager.RINGER_MODE_VIBRATE) {
                runCatching { am.ringerMode = AudioManager.RINGER_MODE_VIBRATE }
            }
            applied = (am.ringerMode != AudioManager.RINGER_MODE_NORMAL)
        }

        val restoreAt = System.currentTimeMillis() + (durationSeconds * 1000L)
        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putString(KEY_PRAYER_NAME, prayerName)
            .putLong(KEY_RESTORE_AT, restoreAt)
            .putInt(KEY_PREV_RINGER, prevRinger)
            .putInt(KEY_PREV_RING_VOL, prevRingVol)
            .putInt(KEY_PREV_NOTIF_VOL, prevNotifVol)
            .putInt(KEY_PREV_SYS_VOL, prevSysVol)
            .putBoolean(KEY_USED_FALLBACK_MUTE, usedFallbackMute)
            .apply()

        _status.value = AutoSilentStatus(
            isActive = true,
            prayerName = prayerName,
            restoreAtMillis = restoreAt
        )

        // Clear any leftover legacy restored notification so only the single silent notification exists
        NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID_RESTORED)

        PrayerAlarmScheduler.scheduleRestoreSound(appCtx, restoreAt)
        OngoingPrayerNotificationHelper.update(appCtx)
        if (postStandaloneNotification) {
            showOngoingSilentNotification(appCtx, prayerName, restoreAt)
        }
        return applied
    }

    /** Executed directly from AutoSilentService while in active Foreground Service state. */
    internal fun applyRestoreSoundNow(
        context: Context,
        restoreAlwaysLoud: Boolean,
        isManual: Boolean
    ): Boolean {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val prevRinger = prefs.getInt(KEY_PREV_RINGER, AudioManager.RINGER_MODE_NORMAL)
        val prevRingVol = prefs.getInt(KEY_PREV_RING_VOL, -1)
        val prevNotifVol = prefs.getInt(KEY_PREV_NOTIF_VOL, -1)
        val prevSysVol = prefs.getInt(KEY_PREV_SYS_VOL, -1)

        prefs.edit()
            .putBoolean(KEY_ACTIVE, false)
            .putLong(KEY_RESTORE_AT, 0L)
            .putBoolean(KEY_USED_FALLBACK_MUTE, false)
            .apply()

        _status.value = AutoSilentStatus(isActive = false)
        PrayerAlarmScheduler.cancelRestoreSound(appCtx)

        val nm = NotificationManagerCompat.from(appCtx)
        nm.cancel(NOTIFICATION_ID_SILENT)
        nm.cancel(NOTIFICATION_ID_RESTORED)

        var restored = false
        if (am != null) {
            val plan = buildRestorePlan(
                prevRingerMode = prevRinger,
                prevRingVol = prevRingVol,
                prevNotifVol = prevNotifVol,
                prevSysVol = prevSysVol,
                restoreAlwaysLoud = restoreAlwaysLoud
            )
            runCatching { am.ringerMode = plan.targetRingerMode }

            if (plan.targetRingerMode == AudioManager.RINGER_MODE_NORMAL) {
                // Only apply the exact pre-prayer volume levels recorded before silencing;
                // never boost 0 or unknown volumes up to 70%.
                plan.ringVolume?.let { target ->
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
                    val clamped = target.coerceIn(0, max)
                    // Setting STREAM_RING to 0 would force AudioService out of RINGER_MODE_NORMAL
                    if (clamped > 0 && am.getStreamVolume(AudioManager.STREAM_RING) != clamped) {
                        runCatching { am.setStreamVolume(AudioManager.STREAM_RING, clamped, 0) }
                    }
                }
                plan.notifVolume?.let { target ->
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION).coerceAtLeast(1)
                    val clamped = target.coerceIn(0, max)
                    if (am.getStreamVolume(AudioManager.STREAM_NOTIFICATION) != clamped) {
                        runCatching { am.setStreamVolume(AudioManager.STREAM_NOTIFICATION, clamped, 0) }
                    }
                }
                plan.sysVolume?.let { target ->
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_SYSTEM).coerceAtLeast(1)
                    val clamped = target.coerceIn(0, max)
                    if (am.getStreamVolume(AudioManager.STREAM_SYSTEM) != clamped) {
                        runCatching { am.setStreamVolume(AudioManager.STREAM_SYSTEM, clamped, 0) }
                    }
                }
            }
            restored = (am.ringerMode == plan.targetRingerMode)
        }

        // Do NOT post an extra "Sesli Moda Geçildi" notification to avoid notification clutter.
        OngoingPrayerNotificationHelper.update(appCtx)
        return restored
    }

    /**
     * Pure helper computing exact target ringer mode & stream volumes on restore.
     * Preserves exact pre-prayer levels (including 0) and never inflates volume to a louder default.
     */
    internal fun buildRestorePlan(
        prevRingerMode: Int,
        prevRingVol: Int,
        prevNotifVol: Int,
        prevSysVol: Int,
        restoreAlwaysLoud: Boolean
    ): VolumeRestorePlan {
        val targetRinger = if (restoreAlwaysLoud) AudioManager.RINGER_MODE_NORMAL else prevRingerMode
        if (targetRinger != AudioManager.RINGER_MODE_NORMAL || prevRingerMode != AudioManager.RINGER_MODE_NORMAL) {
            // When returning from a prior non-normal mode (e.g. vibrate/silent), let Android/OEM
            // restore its own remembered stream volumes instead of overwriting them with a loud default.
            return VolumeRestorePlan(
                targetRingerMode = targetRinger,
                ringVolume = null,
                notifVolume = null,
                sysVolume = null
            )
        }
        return VolumeRestorePlan(
            targetRingerMode = AudioManager.RINGER_MODE_NORMAL,
            ringVolume = prevRingVol.takeIf { it >= 0 },
            notifVolume = prevNotifVol.takeIf { it >= 0 },
            sysVolume = prevSysVol.takeIf { it >= 0 }
        )
    }

    /** Called on reboot: ensures the phone never stays stuck in silent mode. */
    fun handleBootRecovery(context: Context, restoreAlwaysLoud: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        if (!active) return
        val restoreAt = prefs.getLong(KEY_RESTORE_AT, 0L)
        val prayer = prefs.getString(KEY_PRAYER_NAME, "Namaz") ?: "Namaz"
        val remainingSec = ((restoreAt - System.currentTimeMillis()) / 1000L)
        if (remainingSec <= 0L) {
            // Apply direct restore (avoids Android 12–16 background mediaPlayback FGS restriction on BOOT/TIME_SET)
            val ok = applyRestoreSoundNow(context, restoreAlwaysLoud, isManual = false)
            if (!ok) {
                PrayerAlarmScheduler.scheduleRestoreSound(context, System.currentTimeMillis() + 1_500L)
            }
        } else {
            _status.value = AutoSilentStatus(true, prayer, restoreAt)
            PrayerAlarmScheduler.scheduleRestoreSound(context, restoreAt)
            showOngoingSilentNotification(context, prayer, restoreAt)
        }
    }

    private fun showOngoingSilentNotification(context: Context, prayerName: String, restoreAtMillis: Long) {
        if (!canPostNotifications(context)) return
        val restoreTimeText = Instant.ofEpochMilli(restoreAtMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))

        val openIntent = PendingIntent.getActivity(
            context,
            4201,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val restoreIntent = PendingIntent.getForegroundService(
            context,
            4202,
            Intent(context, AutoSilentService::class.java).apply {
                action = AutoSilentService.ACTION_RESTORE_SOUND
                putExtra(AutoSilentService.EXTRA_RESTORE_ALWAYS_LOUD, true)
                putExtra(AutoSilentService.EXTRA_IS_MANUAL, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeoutMs = (restoreAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
        val notif = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_AUTO_SILENT)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle("Sessiz Mod Aktif ($prayerName)")
            .setContentText("Telefon $restoreTimeText saatinde eski ses düzenine dönecek.")
            .setWhen(restoreAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(timeoutMs)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "Şimdi Sesliye Al", restoreIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_SILENT, notif)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        } catch (_: Throwable) {
            // Ignore OEM notification failures
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}

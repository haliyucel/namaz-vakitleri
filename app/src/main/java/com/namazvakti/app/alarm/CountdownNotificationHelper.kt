package com.namazvakti.app.alarm

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.R
import com.namazvakti.app.domain.KerahatType
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.ui.WarningAlertActivity
import java.util.concurrent.atomic.AtomicInteger

enum class CountdownNotificationStyle(
    val accentColor: Int,
    val isKerahat: Boolean
) {
    PRAYER(
        accentColor = Color.rgb(14, 107, 78),
        isKerahat = false
    ),
    KERAHAT(
        accentColor = Color.rgb(198, 93, 7),
        isKerahat = true
    )
}

data class CountdownTiming(
    val remainingMillis: Long,
    val chronometerBaseElapsed: Long,
    val timeoutAfterMillis: Long
) {
    companion object {
        private const val MIN_VALID_REMAINING_MILLIS = 1_000L

        /**
         * Pure helper for computing native Android Chronometer countdown parameters.
         * Returns null when the target instant has already passed so stale/negative timers never appear.
         */
        fun compute(
            nowWallMillis: Long,
            targetWallMillis: Long,
            nowElapsedRealtimeMillis: Long
        ): CountdownTiming? {
            val remaining = targetWallMillis - nowWallMillis
            if (remaining <= MIN_VALID_REMAINING_MILLIS) return null
            return CountdownTiming(
                remainingMillis = remaining,
                chronometerBaseElapsed = nowElapsedRealtimeMillis + remaining,
                timeoutAfterMillis = remaining
            )
        }
    }
}

/**
 * Posts 100% native SystemUI live-ticking countdown notifications (Android 8–17 / OneUI safe)
 * with guaranteed sound URI, direct haptic vibration, automatic OS dismissal at 00:00,
 * and optional full-screen lock-screen wake-up via WarningAlertActivity.
 */
object CountdownNotificationHelper {

    private const val TAG = "CountdownNotif"
    const val FRIDAY_REMINDER_ID = 3500
    const val SAHUR_ALARM_ID = 3600
    const val KANDIL_REMINDER_ID = 3700
    private val testIdToggle = AtomicInteger(0)

    fun prayerWarn15Id(prayer: PrayerType): Int = 3100 + prayer.ordinal

    fun prayerWarn5Id(prayer: PrayerType): Int = 3200 + prayer.ordinal

    fun kerahatId(kerahat: KerahatType): Int = 3400 + kerahat.ordinal

    fun nextTestId(isKerahat: Boolean): Pair<Int, Int> {
        val base = if (isKerahat) 7780 else 7770
        val slot = testIdToggle.incrementAndGet() and 1
        val nextId = base + slot
        val prevId = base + (1 - slot)
        return nextId to prevId
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return nm.canUseFullScreenIntent()
    }

    fun createFullScreenPermissionIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    /**
     * Posts a high-priority native countdown notification that plays the custom chime,
     * vibrates reliably, counts down live in the notification shade & lock screen,
     * optionally wakes the screen full-screen, and auto-dismisses at 00:00.
     */
    fun postCountdownNotification(
        context: Context,
        id: Int,
        previousIdToCancel: Int? = null,
        badge: String,
        title: String,
        subtitle: String,
        detail: String,
        targetWallMillis: Long,
        style: CountdownNotificationStyle,
        enableFullScreen: Boolean = true
    ): Boolean {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted; skipping id=$id")
            return false
        }
        // Ensure latest v3 channel exists even if invoked right after app update
        NotificationChannels.createAll(context)

        val timing = CountdownTiming.compute(
            nowWallMillis = System.currentTimeMillis(),
            targetWallMillis = targetWallMillis,
            nowElapsedRealtimeMillis = SystemClock.elapsedRealtime()
        ) ?: return false

        val openMainPi = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullScreenIntent = WarningAlertActivity.createIntent(
            context = context,
            badge = badge,
            title = title,
            subtitle = subtitle,
            detail = detail,
            targetWallMillis = targetWallMillis,
            isKerahat = style.isKerahat
        )
        val fullScreenPi = PendingIntent.getActivity(
            context,
            id + 5000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bigBody = if (detail.isNotBlank() && detail != subtitle) {
            "$subtitle\n$detail"
        } else {
            subtitle
        }

        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_WARNINGS)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setColor(style.accentColor)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setSubText(badge)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigBody))
            .setWhen(targetWallMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(timing.timeoutAfterMillis)
            .setSound(NotificationChannels.warningSoundUri(context))
            .setVibrate(longArrayOf(0, 350, 160, 350, 160, 450))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(openMainPi)
            .addAction(0, "Tam Ekran", fullScreenPi)

        if (enableFullScreen) {
            builder.setFullScreenIntent(fullScreenPi, true)
        }

        val nm = NotificationManagerCompat.from(context)
        return try {
            if (previousIdToCancel != null && previousIdToCancel != id) {
                nm.cancel(previousIdToCancel)
            }
            nm.notify(id, builder.build())
            triggerWarningVibration(context)
            true
        } catch (se: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS rejected at runtime for id=$id", se)
            false
        } catch (err: Throwable) {
            Log.e(TAG, "Failed to post countdown notification id=$id", err)
            false
        }
    }

    /**
     * Direct haptic pulse fallback so vibration is felt reliably on Normal & Vibrate modes
     * even if OEM notification throttling softens channel vibration.
     */
    fun triggerWarningVibration(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (am?.ringerMode == AudioManager.RINGER_MODE_SILENT) return

        val pattern = longArrayOf(0L, 300L, 150L, 300L)
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            }
        }
    }

    fun cancelPrayerCountdown(context: Context, prayer: PrayerType) {
        val nm = NotificationManagerCompat.from(context)
        runCatching {
            nm.cancel(prayerWarn15Id(prayer))
            nm.cancel(prayerWarn5Id(prayer))
            when (prayer) {
                PrayerType.OGLE -> {
                    nm.cancel(FRIDAY_REMINDER_ID)
                    nm.cancel(kerahatId(KerahatType.OGLE))
                }
                PrayerType.AKSAM -> {
                    nm.cancel(kerahatId(KerahatType.AKSAM))
                }
                else -> Unit
            }
        }
    }

    fun cancelKerahatCountdown(context: Context, kerahat: KerahatType) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(kerahatId(kerahat))
        }
    }
}

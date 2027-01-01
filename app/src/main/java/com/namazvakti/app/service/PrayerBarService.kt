package com.namazvakti.app.service

import android.app.Notification
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazvakti.app.R
import com.namazvakti.app.alarm.BuiltBarNotification
import com.namazvakti.app.alarm.NotificationChannels
import com.namazvakti.app.alarm.OngoingPrayerNotificationHelper
import com.namazvakti.app.alarm.PrayerAlarmScheduler
import com.namazvakti.app.alarm.StatusBarCountdownIcon
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider

/**
 * Lightweight specialUse Foreground Service hosting the single persistent Prayer Bar / Now Bar
 * notification (zero extra notifications, zero CPU ticks while the screen is OFF):
 * - While screen is ON: advances crescent icon, color stage, progress bar & widgets in exact lockstep
 *   with the native Chronometer via an aligned Handler tick + ACTION_TIME_TICK safety backup.
 * - When screen turns OFF: pauses Handler ticks completely (~0% battery) and schedules one Doze-safe
 *   AlarmManager backup tick for critical stage boundaries / prayer transitions.
 * - The instant screen turns ON / unlocks / date or time changes: refreshes immediately (< 5 ms).
 */
class PrayerBarService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var activeNotificationId: Int? = null
    private var previewMinutesOverride: Int? = null
    private var lastTargetMillis: Long = 0L
    private var isScreenOn: Boolean = true
    private var receiverRegistered: Boolean = false

    private val tickRunnable = Runnable {
        refreshAndSchedule(fromTick = true)
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                    handler.removeCallbacks(tickRunnable)
                    scheduleScreenOffAlarmBackup()
                }
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT,
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_DATE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    isScreenOn = isDeviceScreenOn()
                    refreshAndSchedule(fromTick = false)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        isScreenOn = isDeviceScreenOn()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(this, systemReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            receiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ensureMinimalForegroundThenStop()
            return START_NOT_STICKY
        }

        if (intent?.hasExtra(EXTRA_PREVIEW_MINUTES) == true) {
            val raw = intent.getIntExtra(EXTRA_PREVIEW_MINUTES, -1)
            previewMinutesOverride = if (raw > 0) raw else null
        }

        isScreenOn = isDeviceScreenOn()
        val ok = refreshAndSchedule(fromTick = false)
        if (!ok) {
            ensureMinimalForegroundThenStop()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (receiverRegistered) {
            runCatching { unregisterReceiver(systemReceiver) }
            receiverRegistered = false
        }
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    internal fun requestRefresh(previewOverride: Int?) {
        handler.post {
            previewMinutesOverride = previewOverride
            isScreenOn = isDeviceScreenOn()
            val ok = refreshAndSchedule(fromTick = false)
            if (!ok) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun refreshAndSchedule(fromTick: Boolean): Boolean {
        handler.removeCallbacks(tickRunnable)
        val built = OngoingPrayerNotificationHelper.buildActiveNotification(
            context = this,
            previewMinutesOverride = previewMinutesOverride
        ) ?: return false

        promoteOrUpdateForeground(built)
        val targetChanged = lastTargetMillis != 0L && lastTargetMillis != built.targetMillis
        lastTargetMillis = built.targetMillis

        if (fromTick || targetChanged) {
            runCatching {
                PrayerTimelineWidgetProvider.updateAll(this)
                if (targetChanged) {
                    PrayerWidgetProvider.updateAll(this)
                }
            }
        }

        if (previewMinutesOverride != null) {
            return true
        }

        val nowMs = System.currentTimeMillis()
        if (isScreenOn) {
            val nextTick = built.nextTickMillis
            if (nextTick != null) {
                val delayMs = (nextTick - nowMs).coerceIn(500L, 15L * 60_000L)
                handler.postDelayed(tickRunnable, delayMs)
            }
            // Keep a single Doze-safe backup alarm in case the OEM kills the service later
            scheduleScreenOffAlarmBackup(built.targetMillis)
        } else {
            scheduleScreenOffAlarmBackup(built.targetMillis)
        }
        return true
    }

    private fun scheduleScreenOffAlarmBackup(targetOverride: Long? = null) {
        val target = targetOverride ?: lastTargetMillis
        if (target <= 0L) return
        val backupTick = StatusBarCountdownIcon.computeScreenOffBackupTick(
            nowMillis = System.currentTimeMillis(),
            targetMillis = target
        )
        if (backupTick != null) {
            PrayerAlarmScheduler.scheduleStatusBarTick(this, backupTick)
        } else {
            PrayerAlarmScheduler.cancelStatusBarTick(this)
        }
    }

    private fun promoteOrUpdateForeground(built: BuiltBarNotification) {
        val previousId = activeNotificationId
        if (previousId == null || previousId != built.notificationId) {
            startForegroundCompat(built.notificationId, built.notification)
            if (previousId != null && previousId != built.notificationId) {
                runCatching { NotificationManagerCompat.from(this).cancel(previousId) }
            }
            activeNotificationId = built.notificationId
        } else {
            try {
                NotificationManagerCompat.from(this).notify(built.notificationId, built.notification)
            } catch (_: SecurityException) {
                // Permission revoked at runtime
            } catch (_: Throwable) {
                // Ignore OEM notification failures
            }
        }
    }

    private fun startForegroundCompat(id: Int, notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(id, notification)
        }
    }

    /** Guarantees Android's startForegroundService() contract is satisfied before stopping. */
    private fun ensureMinimalForegroundThenStop() {
        if (activeNotificationId == null) {
            NotificationChannels.createAll(this)
            val stub = NotificationCompat.Builder(this, NotificationChannels.CHANNEL_ONGOING_TIMES)
                .setSmallIcon(R.drawable.ic_stat_mosque)
                .setContentTitle("Namaz Vakitleri")
                .setSilent(true)
                .build()
            runCatching {
                startForegroundCompat(OngoingPrayerNotificationHelper.NOTIFICATION_ID, stub)
            }
        }
        PrayerAlarmScheduler.cancelStatusBarTick(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun isDeviceScreenOn(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isInteractive
    }

    companion object {
        private const val ACTION_STOP = "com.namazvakti.app.STOP_PRAYER_BAR_SERVICE"
        private const val EXTRA_PREVIEW_MINUTES = "preview_minutes"

        @Volatile
        private var activeInstance: PrayerBarService? = null

        val isRunning: Boolean
            get() = activeInstance != null

        /**
         * Refreshes the running service in-process, or launches it via startForegroundService.
         * Returns false only if the OS refuses cold background FGS launch so caller can fall back cleanly.
         */
        fun syncOrStart(context: Context, previewMinutesOverride: Int? = null): Boolean {
            val running = activeInstance
            if (running != null) {
                running.requestRefresh(previewMinutesOverride)
                return true
            }
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, PrayerBarService::class.java).apply {
                putExtra(EXTRA_PREVIEW_MINUTES, previewMinutesOverride ?: -1)
            }
            return runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, PrayerBarService::class.java)
                )
            }
        }
    }
}

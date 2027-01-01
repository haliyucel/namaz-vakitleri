package com.namazvakti.app.alarm

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.R
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.model.PrayerBarStyle
import com.namazvakti.app.model.PrayerType
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Android 16+ (API 36+) Live Updates & Samsung One UI 8/9 Now Bar integration:
 * Uses pure native Notification.ProgressStyle (4 color-coded urgency segments + gliding crescent tracker)
 * and setShortCriticalText so Android/One UI promotes the live countdown chip right into the top status bar
 * next to the clock and onto the Lock Screen / AOD Now Bar.
 */
object LiveUpdateNowBarHelper {

    const val NOTIFICATION_ID = 4150
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    fun isSupportedOnDevice(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPostPromoted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun createPromotionSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= 36) {
            return Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    fun update(context: Context, previewMinutesOverride: Int? = null) {
        val appCtx = context.applicationContext
        val built = buildNotification(appCtx, previewMinutesOverride)
        if (built == null) {
            cancel(appCtx)
            return
        }
        runCatching {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(built.notificationId, built.notification)
        }
        if (previewMinutesOverride == null) {
            val tick = built.nextTickMillis
            if (tick != null) {
                PrayerAlarmScheduler.scheduleStatusBarTick(appCtx, tick)
            } else {
                PrayerAlarmScheduler.cancelStatusBarTick(appCtx)
            }
        }
    }

    fun buildNotification(context: Context, previewMinutesOverride: Int? = null): BuiltBarNotification? {
        val appCtx = context.applicationContext
        if (Build.VERSION.SDK_INT < 36) return null
        val app = appCtx as? NamazApp ?: return null
        val settings = app.settingsRepository.current()
        val isNowBarSelected = (settings.persistentPrayerBarEnabled || previewMinutesOverride != null) &&
            settings.prayerBarStyle == PrayerBarStyle.NOW_BAR_LIVE
        if (!isNowBarSelected) {
            return null
        }
        if (!CountdownNotificationHelper.canPostNotifications(appCtx)) return null

        NotificationChannels.createAll(appCtx)

        val zone = runCatching { ZoneId.of(settings.location.timezoneId) }
            .getOrDefault(ZoneId.systemDefault())
        val nowZdt = ZonedDateTime.now(zone)
        val todayDate = LocalDate.now(zone)

        val today = app.prayerTimesRepository.getPrayerDayImmediate(
            date = todayDate,
            location = settings.location,
            method = settings.calculationMethod
        )
        val tomorrow = app.prayerTimesRepository.getPrayerDayImmediate(
            date = todayDate.plusDays(1),
            location = settings.location,
            method = settings.calculationMethod
        )

        val todaySabah = settings.resolveSabahAdhanTime(today)
        val todayImsak = today.zonedDateTime(PrayerType.IMSAK)
        val events = buildList {
            add("İmsak" to todayImsak)
            if (todaySabah.isAfter(todayImsak)) add("Sabah" to todaySabah)
            add("Güneş" to today.zonedDateTime(PrayerType.GUNES))
            add("Öğle" to today.zonedDateTime(PrayerType.OGLE))
            add("İkindi" to today.zonedDateTime(PrayerType.IKINDI))
            add("Akşam" to today.zonedDateTime(PrayerType.AKSAM))
            add("Yatsı" to today.zonedDateTime(PrayerType.YATSI))
        }

        var nextName = "İmsak"
        var nextZdt = tomorrow.zonedDateTime(PrayerType.IMSAK)
        var prevZdt = today.zonedDateTime(PrayerType.YATSI)
        for (i in events.indices) {
            if (events[i].second.isAfter(nowZdt)) {
                nextName = events[i].first
                nextZdt = events[i].second
                prevZdt = if (i > 0) events[i - 1].second else today.zonedDateTime(PrayerType.YATSI).minusDays(1)
                break
            }
        }

        val activeKerahat = if (previewMinutesOverride == null) KerahatCalculator.findActiveWindow(today, nowZdt) else null
        val targetZdt = activeKerahat?.endZdt ?: nextZdt
        val nowWallMillis = System.currentTimeMillis()
        val targetWallMillis = targetZdt.toInstant().toEpochMilli()
        val (realRemMin, nextTickMillis) = StatusBarCountdownIcon.computeMinuteAndNextTick(
            nowMillis = nowWallMillis,
            targetMillis = targetWallMillis
        )
        val remMin = previewMinutesOverride ?: realRemMin.coerceAtLeast(1)
        val stageColor = if (activeKerahat != null) {
            StatusBarCountdownIcon.COLOR_ORANGE
        } else {
            StatusBarCountdownIcon.stageColor(remMin)
        }

        val shortText = if (remMin <= 60) "${remMin} dk" else StatusBarCountdownIcon.formatCompactRemaining(remMin)
        val nextTimeStr = nextZdt.toLocalTime().format(TIME_FMT)
        val title = when {
            previewMinutesOverride != null -> "Önizleme • $nextName ($remMin dk)"
            activeKerahat != null -> "${activeKerahat.type.title} (${remMin} dk)"
            else -> "$nextName Vakti • $nextTimeStr"
        }
        val body = when {
            previewMinutesOverride != null -> "${StatusBarCountdownIcon.stageLabelTr(remMin)} • ${settings.location.displayTitle}"
            activeKerahat != null -> "Çıkış: ${activeKerahat.end.format(TIME_FMT)} • Sıradaki: $nextName ($nextTimeStr)"
            else -> "${settings.location.displayTitle} • Kalan: ${StatusBarCountdownIcon.formatCompactRemaining(remMin)}"
        }

        // 4 color-coded urgency segments (total = 60): Green(30) -> Gold(15) -> Orange(10) -> Red(5)
        val progressValue = if (remMin <= 60) {
            (60 - remMin).coerceIn(0, 60)
        } else {
            val totalSpan = Duration.between(prevZdt, nextZdt).toMinutes().coerceAtLeast(61L)
            val elapsed = Duration.between(prevZdt, nowZdt).toMinutes().coerceIn(0L, totalSpan)
            ((elapsed.toFloat() / totalSpan.toFloat()) * 30f).toInt().coerceIn(1, 29)
        }

        val progressStyle = Notification.ProgressStyle()
            .addProgressSegment(Notification.ProgressStyle.Segment(30).setColor(StatusBarCountdownIcon.COLOR_GREEN))
            .addProgressSegment(Notification.ProgressStyle.Segment(15).setColor(StatusBarCountdownIcon.COLOR_GOLD))
            .addProgressSegment(Notification.ProgressStyle.Segment(10).setColor(StatusBarCountdownIcon.COLOR_ORANGE))
            .addProgressSegment(Notification.ProgressStyle.Segment(5).setColor(StatusBarCountdownIcon.COLOR_RED))
            .setProgress(progressValue)
            .setStyledByProgress(false)
            .setProgressTrackerIcon(Icon.createWithBitmap(StatusBarCountdownIcon.createTrackerCrescentBitmap(stageColor)))

        val openPi = PendingIntent.getActivity(
            appCtx,
            NOTIFICATION_ID,
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deleteRestorePi = PendingIntent.getBroadcast(
            appCtx,
            NOTIFICATION_ID + 1,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_RESTORE_PRAYER_BAR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val extras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
        }

        val effectiveTargetMillis = if (previewMinutesOverride != null) {
            nowWallMillis + previewMinutesOverride * 60_000L
        } else {
            targetWallMillis
        }
        val builder = Notification.Builder(appCtx, NotificationChannels.CHANNEL_LIVE_UPDATES)
            .setContentTitle(title)
            .setContentText(body)
            .setShortCriticalText(shortText)
            .setColor(stageColor)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(effectiveTargetMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setStyle(progressStyle)
            .addExtras(extras)
            .setContentIntent(openPi)
            .setDeleteIntent(deleteRestorePi)

        if (remMin in 1..60) {
            builder.setSmallIcon(Icon.createWithBitmap(StatusBarCountdownIcon.createMonochromeStatusBarBitmap(remMin)))
        } else {
            builder.setSmallIcon(R.drawable.ic_stat_mosque)
        }

        val notification = builder.build().apply {
            flags = flags or Notification.FLAG_NO_CLEAR or Notification.FLAG_ONGOING_EVENT
        }

        return BuiltBarNotification(
            notificationId = NOTIFICATION_ID,
            notification = notification,
            nextTickMillis = if (previewMinutesOverride == null) nextTickMillis else null,
            targetMillis = targetWallMillis
        )
    }
}

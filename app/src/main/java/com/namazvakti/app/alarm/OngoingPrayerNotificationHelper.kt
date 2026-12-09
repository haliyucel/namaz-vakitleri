package com.namazvakti.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.R
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.model.PrayerType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Persistent, zero-battery-drain live Prayer Times notification bar (Android 8–17 / OneUI)
 * showing Hijri date, live ticking Chronometer countdown to the next prayer (or Kerahat exit),
 * and the full day's prayer times (including Sabah Ezanı when shifted after İmsak) with
 * highlighted current/upcoming prayer slot.
 */
object OngoingPrayerNotificationHelper {

    const val NOTIFICATION_ID = 4100
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    private enum class BarSlot { IMSAK, SABAH, GUNES, OGLE, IKINDI, AKSAM, YATSI }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        PrayerAlarmScheduler.cancelStatusBarTick(appCtx)
        runCatching {
            NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID)
        }
    }

    fun update(context: Context) {
        val appCtx = context.applicationContext
        val app = appCtx as? NamazApp ?: return
        val settings = app.settingsRepository.current()
        if (!settings.persistentPrayerBarEnabled) {
            cancel(appCtx)
            return
        }
        if (!CountdownNotificationHelper.canPostNotifications(appCtx)) return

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

        val todaySabahZdt = settings.resolveSabahAdhanTime(today)
        val tomorrowSabahZdt = settings.resolveSabahAdhanTime(tomorrow)
        val todayImsakZdt = today.zonedDateTime(PrayerType.IMSAK)
        val showSabahColToday = todaySabahZdt.isAfter(todayImsakZdt)

        // Build chronological timeline for today to find the exact upcoming event & current active slot
        val todayEvents = buildList {
            add(BarSlot.IMSAK to todayImsakZdt)
            if (showSabahColToday) add(BarSlot.SABAH to todaySabahZdt)
            add(BarSlot.GUNES to today.zonedDateTime(PrayerType.GUNES))
            add(BarSlot.OGLE to today.zonedDateTime(PrayerType.OGLE))
            add(BarSlot.IKINDI to today.zonedDateTime(PrayerType.IKINDI))
            add(BarSlot.AKSAM to today.zonedDateTime(PrayerType.AKSAM))
            add(BarSlot.YATSI to today.zonedDateTime(PrayerType.YATSI))
        }

        var nextSlot = BarSlot.IMSAK
        var nextZdt = tomorrow.zonedDateTime(PrayerType.IMSAK)
        var currentSlot = BarSlot.YATSI
        var isTomorrow = true

        for (i in todayEvents.indices) {
            val (slot, zdt) = todayEvents[i]
            if (zdt.isAfter(nowZdt)) {
                nextSlot = slot
                nextZdt = zdt
                currentSlot = if (i > 0) todayEvents[i - 1].first else BarSlot.YATSI
                isTomorrow = false
                break
            }
        }

        val displayDay = if (isTomorrow) tomorrow else today
        val displaySabahZdt = if (isTomorrow) tomorrowSabahZdt else todaySabahZdt
        val showSabahCol = displaySabahZdt.isAfter(displayDay.zonedDateTime(PrayerType.IMSAK))

        val activeKerahat = KerahatCalculator.findActiveWindow(today, nowZdt)
        val silentStatus = AutoSilentManager.status.value
        val silentActive = silentStatus.isActive && silentStatus.restoreAtMillis > System.currentTimeMillis()

        val countdownTargetZdt = activeKerahat?.endZdt ?: nextZdt
        val nowWallMillis = System.currentTimeMillis()
        val targetWallMillis = countdownTargetZdt.toInstant().toEpochMilli()
        val remainingMillis = Duration.between(nowZdt, countdownTargetZdt).toMillis().coerceAtLeast(1_000L)
        val baseElapsed = SystemClock.elapsedRealtime() + remainingMillis

        // Dynamic 60 -> 1 minute crescent countdown in top status bar + progressive stage colors
        val (remainingMinCeil, nextTickMillis) = StatusBarCountdownIcon.computeMinuteAndNextTick(
            nowMillis = nowWallMillis,
            targetMillis = targetWallMillis
        )
        val inLast60Min = remainingMinCeil in 1..StatusBarCountdownIcon.MAX_COUNTDOWN_MINUTES
        val stageColor = if (activeKerahat != null) {
            ContextCompat.getColor(appCtx, R.color.notif_bar_kerahat)
        } else if (inLast60Min) {
            StatusBarCountdownIcon.stageColor(remainingMinCeil)
        } else {
            ContextCompat.getColor(appCtx, R.color.notif_bar_accent)
        }
        val coloredBadgeBitmap = if (inLast60Min) {
            StatusBarCountdownIcon.createColoredCrescentBadgeBitmap(remainingMinCeil)
        } else null

        if (nextTickMillis != null) {
            PrayerAlarmScheduler.scheduleStatusBarTick(appCtx, nextTickMillis)
        } else {
            PrayerAlarmScheduler.cancelStatusBarTick(appCtx)
        }

        val countdownPrefix = if (activeKerahat != null) {
            "Kerahat"
        } else {
            dativeLabel(nextSlot)
        }
        val nextShortLabel = shortLabel(nextSlot)
        val nextTimeStr = nextZdt.toLocalTime().format(TIME_FMT)
        val subTextHeader = if (inLast60Min && activeKerahat == null) {
            "${settings.location.displayTitle} • $nextShortLabel: $nextTimeStr (${remainingMinCeil} dk)"
        } else {
            "${settings.location.displayTitle} • $nextShortLabel: $nextTimeStr"
        }

        val footerText = when {
            silentActive -> {
                val restoreStr = Instant.ofEpochMilli(silentStatus.restoreAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(TIME_FMT)
                "Sessiz Mod Aktif (${silentStatus.prayerName}) • Bitiş: $restoreStr"
            }
            activeKerahat != null -> {
                "Kerahat Vakti (${activeKerahat.type.title}) • Çıkış: ${activeKerahat.end.format(TIME_FMT)}"
            }
            else -> null
        }

        val collapsed = RemoteViews(appCtx.packageName, R.layout.notification_prayer_bar_collapsed)
        val expanded = RemoteViews(appCtx.packageName, R.layout.notification_prayer_bar_expanded)

        val primaryColor = ContextCompat.getColor(appCtx, R.color.notif_bar_text_primary)
        val secondaryColor = ContextCompat.getColor(appCtx, R.color.notif_bar_text_secondary)
        val highlightColor = ContextCompat.getColor(appCtx, R.color.notif_bar_highlight_text)

        fun populate(rv: RemoteViews, includeFooter: Boolean) {
            if (coloredBadgeBitmap != null) {
                rv.setViewVisibility(R.id.nb_crescent_badge, View.VISIBLE)
                rv.setImageViewBitmap(R.id.nb_crescent_badge, coloredBadgeBitmap)
            } else {
                rv.setViewVisibility(R.id.nb_crescent_badge, View.GONE)
            }

            rv.setTextViewText(R.id.nb_left_info, displayDay.hijriDateText)
            rv.setTextViewText(R.id.nb_countdown_label, countdownPrefix)
            rv.setTextColor(R.id.nb_countdown, stageColor)
            rv.setChronometerCountDown(R.id.nb_countdown, true)
            rv.setChronometer(R.id.nb_countdown, baseElapsed, null, true)

            rv.setViewVisibility(R.id.nb_col_sabah, if (showSabahCol) View.VISIBLE else View.GONE)

            val slotData = listOf(
                SlotIds(BarSlot.IMSAK, R.id.nb_col_imsak, R.id.nb_lbl_imsak, R.id.nb_time_imsak, displayDay.times[PrayerType.IMSAK]?.format(TIME_FMT) ?: "--:--"),
                SlotIds(BarSlot.SABAH, R.id.nb_col_sabah, R.id.nb_lbl_sabah, R.id.nb_time_sabah, displaySabahZdt.toLocalTime().format(TIME_FMT)),
                SlotIds(BarSlot.GUNES, R.id.nb_col_gunes, R.id.nb_lbl_gunes, R.id.nb_time_gunes, displayDay.times[PrayerType.GUNES]?.format(TIME_FMT) ?: "--:--"),
                SlotIds(BarSlot.OGLE, R.id.nb_col_ogle, R.id.nb_lbl_ogle, R.id.nb_time_ogle, displayDay.times[PrayerType.OGLE]?.format(TIME_FMT) ?: "--:--"),
                SlotIds(BarSlot.IKINDI, R.id.nb_col_ikindi, R.id.nb_lbl_ikindi, R.id.nb_time_ikindi, displayDay.times[PrayerType.IKINDI]?.format(TIME_FMT) ?: "--:--"),
                SlotIds(BarSlot.AKSAM, R.id.nb_col_aksam, R.id.nb_lbl_aksam, R.id.nb_time_aksam, displayDay.times[PrayerType.AKSAM]?.format(TIME_FMT) ?: "--:--"),
                SlotIds(BarSlot.YATSI, R.id.nb_col_yatsi, R.id.nb_lbl_yatsi, R.id.nb_time_yatsi, displayDay.times[PrayerType.YATSI]?.format(TIME_FMT) ?: "--:--")
            )

            // Highlight the current prayer window (just like Ezan Vakti Pro highlights Yatsı at 19:42)
            val activeHighlightSlot = currentSlot
            for (item in slotData) {
                rv.setTextViewText(item.timeId, item.timeStr)
                val isActive = item.slot == activeHighlightSlot
                rv.setInt(
                    item.colId,
                    "setBackgroundResource",
                    if (isActive) R.drawable.bg_notif_active_slot else 0
                )
                rv.setTextColor(item.lblId, if (isActive) highlightColor else secondaryColor)
                rv.setTextColor(item.timeId, if (isActive) highlightColor else primaryColor)
            }

            if (includeFooter) {
                if (footerText != null) {
                    rv.setViewVisibility(R.id.nb_status_footer, View.VISIBLE)
                    rv.setTextViewText(R.id.nb_status_footer, footerText)
                } else {
                    rv.setViewVisibility(R.id.nb_status_footer, View.GONE)
                }
            }
        }

        populate(collapsed, includeFooter = false)
        populate(expanded, includeFooter = true)

        val openPi = PendingIntent.getActivity(
            appCtx,
            NOTIFICATION_ID,
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Android 14-17 "Clear All" (Temizle) protection: instantly re-post if user clears all notifications
        val deleteRestorePi = PendingIntent.getBroadcast(
            appCtx,
            NOTIFICATION_ID + 1,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_RESTORE_PRAYER_BAR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appCtx, NotificationChannels.CHANNEL_ONGOING_TIMES)
            .setColor(stageColor)
            .setSubText(subTextHeader)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPi)
            .setDeleteIntent(deleteRestorePi)

        if (inLast60Min) {
            val statusIcon = IconCompat.createWithBitmap(
                StatusBarCountdownIcon.createMonochromeStatusBarBitmap(remainingMinCeil)
            )
            builder.setSmallIcon(statusIcon)
        } else {
            builder.setSmallIcon(R.drawable.ic_stat_mosque)
        }

        val notification = builder.build().apply {
            flags = flags or Notification.FLAG_NO_CLEAR or Notification.FLAG_ONGOING_EVENT
        }

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
    }

    private data class SlotIds(
        val slot: BarSlot,
        val colId: Int,
        val lblId: Int,
        val timeId: Int,
        val timeStr: String
    )

    private fun shortLabel(slot: BarSlot): String = when (slot) {
        BarSlot.IMSAK -> "İmsak"
        BarSlot.SABAH -> "Sabah"
        BarSlot.GUNES -> "Güneş"
        BarSlot.OGLE -> "Öğle"
        BarSlot.IKINDI -> "İkindi"
        BarSlot.AKSAM -> "Akşam"
        BarSlot.YATSI -> "Yatsı"
    }

    private fun dativeLabel(slot: BarSlot): String = when (slot) {
        BarSlot.IMSAK -> "İmsak'a"
        BarSlot.SABAH -> "Sabaha"
        BarSlot.GUNES -> "Güneş'e"
        BarSlot.OGLE -> "Öğle'ye"
        BarSlot.IKINDI -> "İkindi'ye"
        BarSlot.AKSAM -> "Akşam'a"
        BarSlot.YATSI -> "Yatsı'ya"
    }
}

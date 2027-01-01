package com.namazvakti.app.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import com.namazvakti.app.model.NotificationBarTheme
import com.namazvakti.app.model.PrayerBarStyle
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.service.PrayerBarService
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class BuiltBarNotification(
    val notificationId: Int,
    val notification: Notification,
    val nextTickMillis: Long?,
    val targetMillis: Long
)

/**
 * Premium persistent Prayer Times Notification Bar (Android 8–17 / Samsung One UI):
 * - Protected against "Clear All" (Temizle) via PrayerBarService ForegroundService + FLAG_NO_CLEAR + restore
 * - Selectable themes: Emerald (Zümrüt), Night (Gece), System (Açık/Koyu)
 * - Always-visible color-coded crescent countdown badge + dynamic urgency progress bar
 *   (60–31 min Green -> 30–16 min Gold -> 15–6 min Orange -> 5–1 min Red)
 * - Live ticking Chronometer synced with screen-on ticks (0% CPU while screen is off)
 */
object OngoingPrayerNotificationHelper {

    const val NOTIFICATION_ID = 4100
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    private enum class BarSlot { IMSAK, SABAH, GUNES, OGLE, IKINDI, AKSAM, YATSI }

    fun cancel(context: Context) {
        val appCtx = context.applicationContext
        PrayerBarService.stop(appCtx)
        PrayerAlarmScheduler.cancelStatusBarTick(appCtx)
        runCatching {
            NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID)
        }
    }

    /**
     * Public entry point: routes active persistent notifications through [PrayerBarService]
     * so Android/OEM battery managers do not freeze minute ticks while the screen is on.
     * Falls back cleanly to direct [NotificationManagerCompat.notify] + AlarmManager if background
     * foreground-service launch is restricted by the OS.
     */
    fun update(context: Context, previewMinutesOverride: Int? = null) {
        val appCtx = context.applicationContext
        val app = appCtx as? NamazApp ?: return
        val settings = app.settingsRepository.current()
        if (!settings.persistentPrayerBarEnabled && previewMinutesOverride == null) {
            cancel(appCtx)
            LiveUpdateNowBarHelper.cancel(appCtx)
            return
        }
        if (!CountdownNotificationHelper.canPostNotifications(appCtx)) {
            PrayerBarService.stop(appCtx)
            return
        }

        // Keep strictly one active persistent notification via PrayerBarService
        if (PrayerBarService.syncOrStart(appCtx, previewMinutesOverride)) {
            return
        }

        // Fallback if OS blocks cold background FGS start (still updates notification & backup alarm)
        val built = buildActiveNotification(appCtx, previewMinutesOverride) ?: return
        try {
            NotificationManagerCompat.from(appCtx).notify(built.notificationId, built.notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        } catch (_: Throwable) {
            // Ignore OEM notification failures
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

    /**
     * Builds whichever single persistent notification is currently active (7-Prayer Card or Now Bar),
     * cancelling the inactive notification ID so NEVER 2 notifications or 2 status icons appear.
     */
    fun buildActiveNotification(
        context: Context,
        previewMinutesOverride: Int? = null
    ): BuiltBarNotification? {
        val appCtx = context.applicationContext
        val app = appCtx as? NamazApp ?: return null
        val settings = app.settingsRepository.current()
        if (!settings.persistentPrayerBarEnabled && previewMinutesOverride == null) {
            return null
        }
        if (!CountdownNotificationHelper.canPostNotifications(appCtx)) return null

        NotificationChannels.createAll(appCtx)

        if (settings.prayerBarStyle == PrayerBarStyle.NOW_BAR_LIVE && LiveUpdateNowBarHelper.isSupportedOnDevice()) {
            runCatching { NotificationManagerCompat.from(appCtx).cancel(NOTIFICATION_ID) }
            return LiveUpdateNowBarHelper.buildNotification(appCtx, previewMinutesOverride)
        }

        LiveUpdateNowBarHelper.cancel(appCtx)
        return buildPremiumCardNotification(appCtx, previewMinutesOverride)
    }

    private fun buildPremiumCardNotification(
        appCtx: Context,
        previewMinutesOverride: Int?
    ): BuiltBarNotification? {
        val app = appCtx as? NamazApp ?: return null
        val settings = app.settingsRepository.current()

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
        var prevZdt = today.zonedDateTime(PrayerType.YATSI)
        var currentSlot = BarSlot.YATSI
        var isTomorrow = true

        for (i in todayEvents.indices) {
            val (slot, zdt) = todayEvents[i]
            if (zdt.isAfter(nowZdt)) {
                nextSlot = slot
                nextZdt = zdt
                prevZdt = if (i > 0) todayEvents[i - 1].second else today.zonedDateTime(PrayerType.YATSI).minusDays(1)
                currentSlot = if (i > 0) todayEvents[i - 1].first else BarSlot.YATSI
                isTomorrow = false
                break
            }
        }

        val displayDay = if (isTomorrow) tomorrow else today
        val displaySabahZdt = if (isTomorrow) tomorrowSabahZdt else todaySabahZdt
        val showSabahCol = displaySabahZdt.isAfter(displayDay.zonedDateTime(PrayerType.IMSAK))

        val activeKerahat = if (previewMinutesOverride == null) KerahatCalculator.findActiveWindow(today, nowZdt) else null
        val silentStatus = AutoSilentManager.status.value
        val silentActive = silentStatus.isActive && silentStatus.restoreAtMillis > System.currentTimeMillis()

        val countdownTargetZdt = activeKerahat?.endZdt ?: nextZdt
        val nowWallMillis = System.currentTimeMillis()
        val realTargetWallMillis = countdownTargetZdt.toInstant().toEpochMilli()
        val effectiveRemainingMillis = if (previewMinutesOverride != null) {
            previewMinutesOverride * 60_000L
        } else {
            Duration.between(nowZdt, countdownTargetZdt).toMillis().coerceAtLeast(1_000L)
        }
        val baseElapsed = SystemClock.elapsedRealtime() + effectiveRemainingMillis

        val (realMinCeil, nextTickMillis) = StatusBarCountdownIcon.computeMinuteAndNextTick(
            nowMillis = nowWallMillis,
            targetMillis = realTargetWallMillis
        )
        val displayMinCeil = (previewMinutesOverride ?: realMinCeil).coerceAtLeast(1)
        val inLast60Min = displayMinCeil in 1..StatusBarCountdownIcon.MAX_COUNTDOWN_MINUTES

        val stageColor = if (activeKerahat != null) {
            StatusBarCountdownIcon.COLOR_ORANGE
        } else {
            StatusBarCountdownIcon.stageColor(displayMinCeil)
        }

        val progressFraction = if (inLast60Min) {
            ((60f - displayMinCeil.toFloat()) / 60f).coerceIn(0.05f, 1f)
        } else {
            val totalSec = Duration.between(prevZdt, nextZdt).seconds.coerceAtLeast(1L)
            val elapsedSec = Duration.between(prevZdt, nowZdt).seconds.coerceIn(0L, totalSec)
            (elapsedSec.toFloat() / totalSec.toFloat()).coerceIn(0.05f, 1f)
        }

        val badgeBitmap = StatusBarCountdownIcon.createColoredCrescentBadgeBitmap(
            remainingMinutes = displayMinCeil,
            colorOverride = if (activeKerahat != null) StatusBarCountdownIcon.COLOR_ORANGE else null
        )

        val countdownPrefix = if (activeKerahat != null) "Kerahat" else dativeLabel(nextSlot)
        val nextShortLabel = shortLabel(nextSlot)
        val nextTimeStr = nextZdt.toLocalTime().format(TIME_FMT)
        val cityShort = settings.location.province.ifBlank { settings.location.displayTitle }
        val subTextHeader = if (previewMinutesOverride != null) {
            "Test • ${displayMinCeil} dk"
        } else {
            "$cityShort • $nextShortLabel $nextTimeStr"
        }

        val footerText = when {
            previewMinutesOverride != null ->
                "Renk Testi: ${StatusBarCountdownIcon.stageLabelTr(displayMinCeil)} (${displayMinCeil} dk kaldı)"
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

        // Theme palette
        val theme = settings.notificationBarTheme
        val isDarkRichCard = theme == NotificationBarTheme.EMERALD || theme == NotificationBarTheme.NIGHT
        val cardBgRes = when (theme) {
            NotificationBarTheme.EMERALD -> R.drawable.bg_notif_card_emerald
            NotificationBarTheme.NIGHT -> R.drawable.bg_notif_card_night
            NotificationBarTheme.SYSTEM -> 0
        }
        val activeSlotBgRes = if (isDarkRichCard) R.drawable.bg_notif_active_slot_dark else R.drawable.bg_notif_active_slot

        val primaryColor = if (isDarkRichCard) Color.WHITE else ContextCompat.getColor(appCtx, R.color.notif_bar_text_primary)
        val secondaryColor = if (isDarkRichCard) Color.argb(205, 232, 245, 239) else ContextCompat.getColor(appCtx, R.color.notif_bar_text_secondary)
        val highlightColor = if (isDarkRichCard) Color.parseColor("#F6DF9E") else ContextCompat.getColor(appCtx, R.color.notif_bar_highlight_text)
        val countdownTextColor = when {
            inLast60Min || activeKerahat != null -> {
                // Brighten urgency tones slightly on dark rich cards so Green/Gold/Orange/Red pop crisply
                if (isDarkRichCard) brightUrgencyOnDark(displayMinCeil, activeKerahat != null) else stageColor
            }
            isDarkRichCard -> Color.parseColor("#F6DF9E")
            else -> ContextCompat.getColor(appCtx, R.color.notif_bar_accent)
        }
        val progressBitmapExpanded = StatusBarCountdownIcon.createSegmentedProgressBitmap(
            remainingMinutes = displayMinCeil,
            fallbackFraction = progressFraction,
            stageColor = stageColor,
            compact = false
        )
        val progressBitmapCollapsed = StatusBarCountdownIcon.createSegmentedProgressBitmap(
            remainingMinutes = displayMinCeil,
            fallbackFraction = progressFraction,
            stageColor = stageColor,
            compact = true
        )

        fun populate(rv: RemoteViews, isExpanded: Boolean) {
            rv.setInt(R.id.nb_root, "setBackgroundResource", cardBgRes)
            rv.setViewVisibility(R.id.nb_crescent_badge, View.VISIBLE)
            rv.setImageViewBitmap(R.id.nb_crescent_badge, badgeBitmap)
            rv.setImageViewBitmap(
                R.id.nb_progress_bar,
                if (isExpanded) progressBitmapExpanded else progressBitmapCollapsed
            )

            rv.setTextViewText(R.id.nb_left_info, displayDay.hijriDateText)
            rv.setTextColor(R.id.nb_left_info, if (isExpanded) primaryColor else secondaryColor)
            rv.setTextViewText(R.id.nb_countdown_label, countdownPrefix)
            rv.setTextColor(R.id.nb_countdown_label, if (isExpanded) secondaryColor else primaryColor)
            rv.setTextColor(R.id.nb_countdown, countdownTextColor)
            rv.setChronometerCountDown(R.id.nb_countdown, true)
            rv.setChronometer(R.id.nb_countdown, baseElapsed, null, true)

            if (isExpanded) {
                val subLine = when {
                    activeKerahat != null ->
                        "Kerahat çıkışı ${activeKerahat.end.format(TIME_FMT)} • $nextShortLabel $nextTimeStr"
                    inLast60Min ->
                        "Son $displayMinCeil dk • $nextShortLabel $nextTimeStr"
                    else ->
                        "$cityShort • $nextShortLabel $nextTimeStr"
                }
                rv.setTextViewText(R.id.nb_stage_sub, subLine)
                rv.setTextColor(R.id.nb_stage_sub, if (inLast60Min || activeKerahat != null) countdownTextColor else secondaryColor)
            }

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

            for (item in slotData) {
                rv.setTextViewText(item.timeId, item.timeStr)
                val isActive = item.slot == currentSlot
                rv.setInt(
                    item.colId,
                    "setBackgroundResource",
                    if (isActive) activeSlotBgRes else 0
                )
                rv.setTextColor(item.lblId, if (isActive) highlightColor else secondaryColor)
                rv.setTextColor(item.timeId, if (isActive) highlightColor else primaryColor)
            }

            if (isExpanded) {
                if (footerText != null) {
                    rv.setViewVisibility(R.id.nb_status_footer, View.VISIBLE)
                    rv.setTextViewText(R.id.nb_status_footer, footerText)
                    rv.setTextColor(R.id.nb_status_footer, countdownTextColor)
                } else {
                    rv.setViewVisibility(R.id.nb_status_footer, View.GONE)
                }
            }
        }

        populate(collapsed, isExpanded = false)
        populate(expanded, isExpanded = true)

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
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPi)
            .setDeleteIntent(deleteRestorePi)

        if (inLast60Min) {
            val statusIcon = IconCompat.createWithBitmap(
                StatusBarCountdownIcon.createMonochromeStatusBarBitmap(displayMinCeil)
            )
            builder.setSmallIcon(statusIcon)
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
            targetMillis = realTargetWallMillis
        )
    }

    private fun brightUrgencyOnDark(remainingMin: Int, isKerahat: Boolean): Int {
        if (isKerahat) return Color.parseColor("#FFB74D")
        return when {
            remainingMin <= 5 -> Color.parseColor("#FF6B6B")
            remainingMin <= 15 -> Color.parseColor("#FF9248")
            remainingMin <= 30 -> Color.parseColor("#FFD166")
            remainingMin <= 60 -> Color.parseColor("#4ADE80")
            else -> Color.parseColor("#F6DF9E")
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

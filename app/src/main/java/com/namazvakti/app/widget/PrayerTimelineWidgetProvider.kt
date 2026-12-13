package com.namazvakti.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.SystemClock
import android.widget.RemoteViews
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.R
import com.namazvakti.app.alarm.StatusBarCountdownIcon
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.model.PrayerType
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Slim 4x1 Lock-Screen / Home-Screen Timeline Capsule Widget (Pillars-inspired):
 * Shows a dynamic color-coded crescent countdown badge, next prayer name & time,
 * live ticking Chronometer, and a color-shifting urgency progress timeline bar.
 */
class PrayerTimelineWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == PrayerWidgetProvider.ACTION_WIDGET_REFRESH) {
            updateAll(context)
        }
    }

    companion object {
        private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

        fun updateAll(context: Context) {
            val appCtx = context.applicationContext
            val awm = AppWidgetManager.getInstance(appCtx) ?: return
            val ids = awm.getAppWidgetIds(ComponentName(appCtx, PrayerTimelineWidgetProvider::class.java))
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(appCtx, awm, id)
            }
        }

        fun requestPin(context: Context): Boolean {
            val awm = AppWidgetManager.getInstance(context) ?: return false
            if (!awm.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, PrayerTimelineWidgetProvider::class.java)
            return runCatching {
                awm.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val app = context.applicationContext as? NamazApp ?: return
            val settings = app.settingsRepository.current()
            val zone = runCatching { ZoneId.of(settings.location.timezoneId) }
                .getOrDefault(ZoneId.systemDefault())
            val nowZdt = ZonedDateTime.now(zone)
            val todayDate = LocalDate.now(zone)

            val today = app.prayerTimesRepository.getPrayerDayImmediate(todayDate, settings.location, settings.calculationMethod)
            val tomorrow = app.prayerTimesRepository.getPrayerDayImmediate(todayDate.plusDays(1), settings.location, settings.calculationMethod)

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

            val activeKerahat = KerahatCalculator.findActiveWindow(today, nowZdt)
            val targetZdt = activeKerahat?.endZdt ?: nextZdt
            val remainingMs = Duration.between(nowZdt, targetZdt).toMillis().coerceAtLeast(1_000L)
            val remMinCeil = StatusBarCountdownIcon.displayMinutes(remainingMs)

            val progressFraction = if (remMinCeil <= 60) {
                ((60f - remMinCeil.toFloat()) / 60f).coerceIn(0.05f, 1f)
            } else {
                val totalSec = Duration.between(prevZdt, nextZdt).seconds.coerceAtLeast(1L)
                val elapsedSec = Duration.between(prevZdt, nowZdt).seconds.coerceIn(0L, totalSec)
                (elapsedSec.toFloat() / totalSec.toFloat()).coerceIn(0.05f, 1f)
            }

            val barColor = when {
                activeKerahat != null -> Color.parseColor("#FFB74D")
                remMinCeil <= 5 -> Color.parseColor("#FF6B6B")
                remMinCeil <= 15 -> Color.parseColor("#FF9248")
                remMinCeil <= 30 -> Color.parseColor("#FFD166")
                remMinCeil <= 60 -> Color.parseColor("#4ADE80")
                else -> Color.parseColor("#F6DF9E")
            }

            val views = RemoteViews(context.packageName, R.layout.widget_prayer_timeline)
            views.setImageViewBitmap(
                R.id.tw_badge,
                StatusBarCountdownIcon.createColoredCrescentBadgeBitmap(
                    remainingMinutes = remMinCeil,
                    colorOverride = if (activeKerahat != null) StatusBarCountdownIcon.COLOR_ORANGE else null
                )
            )
            views.setImageViewBitmap(
                R.id.tw_progress,
                StatusBarCountdownIcon.createUrgencyProgressBitmap(
                    progressFraction = progressFraction,
                    stageColor = barColor,
                    trackColor = Color.argb(60, 255, 255, 255)
                )
            )

            if (activeKerahat != null) {
                views.setTextViewText(R.id.tw_title, "${activeKerahat.type.title} Çıkışına Kalan")
                views.setTextViewText(
                    R.id.tw_subtitle,
                    "${settings.location.displayTitle} • Çıkış ${activeKerahat.end.format(TIME_FMT)}"
                )
            } else {
                views.setTextViewText(R.id.tw_title, "$nextName Vaktine Kalan")
                views.setTextViewText(
                    R.id.tw_subtitle,
                    "${settings.location.displayTitle} • $nextName ${nextZdt.toLocalTime().format(TIME_FMT)} • ${today.hijriDateText}"
                )
            }

            views.setTextColor(R.id.tw_countdown, barColor)
            val baseElapsed = SystemClock.elapsedRealtime() + remainingMs
            views.setChronometerCountDown(R.id.tw_countdown, true)
            views.setChronometer(R.id.tw_countdown, baseElapsed, null, true)

            val openPi = PendingIntent.getActivity(
                context,
                8200,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tw_root, openPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}

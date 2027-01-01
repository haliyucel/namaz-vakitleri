package com.namazvakti.app.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.R
import com.namazvakti.app.domain.KerahatType
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.service.AdhanPlaybackService
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? NamazApp ?: return
        val settings = app.settingsRepository.current()
        val action = intent.action ?: return

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = runCatching {
            pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NamazVakitleri:AlarmWake")
                ?.apply {
                    setReferenceCounted(false)
                    acquire(10_000L)
                }
        }.getOrNull()
        var wakeLockTransferred = false

        try {
            when (action) {
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_DATE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
                ACTION_RESCHEDULE_DAILY -> {
                    NotificationChannels.createAll(context)
                    AutoSilentManager.handleBootRecovery(context, settings.restoreAlwaysLoud)
                    PrayerAlarmScheduler.rescheduleAll(context, settings, app.prayerTimesRepository)
                    AutoLocationManager.syncPassiveListener(context)
                    val zone = runCatching { ZoneId.of(settings.location.timezoneId) }
                        .getOrDefault(ZoneId.systemDefault())
                    val today = LocalDate.now(zone)
                    val tomorrow = today.plusDays(1)
                    val needsMonthlyPrefetch = !app.prayerTimesRepository.hasCachedMonth(
                        today, settings.location, settings.calculationMethod
                    ) || !app.prayerTimesRepository.hasCachedMonth(
                        tomorrow, settings.location, settings.calculationMethod
                    )
                    val needsTzLocationCheck =
                        action == Intent.ACTION_TIMEZONE_CHANGED && settings.autoLocationUpdateEnabled
                    if (needsTzLocationCheck || needsMonthlyPrefetch) {
                        val appCtx = context.applicationContext
                        val pending = goAsync()
                        wakeLockTransferred = true
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                withTimeoutOrNull(8_000L) {
                                    if (needsTzLocationCheck) {
                                        AutoLocationManager.checkAndUpdateIfMoved(
                                            context = appCtx,
                                            allowNetworkFallback = true,
                                            ignoreCooldown = true,
                                            postNotification = true
                                        )
                                    }
                                    if (needsMonthlyPrefetch) {
                                        val latest = app.settingsRepository.current()
                                        app.prayerTimesRepository.getOrFetchPrayerDay(
                                            date = today,
                                            location = latest.location,
                                            method = latest.calculationMethod,
                                            forceRefresh = false
                                        )
                                        if (tomorrow.monthValue != today.monthValue || tomorrow.year != today.year) {
                                            app.prayerTimesRepository.getOrFetchPrayerDay(
                                                date = tomorrow,
                                                location = latest.location,
                                                method = latest.calculationMethod,
                                                forceRefresh = false
                                            )
                                        }
                                        PrayerAlarmScheduler.rescheduleAll(appCtx, latest, app.prayerTimesRepository)
                                        PrayerWidgetProvider.updateAll(appCtx)
                                        PrayerTimelineWidgetProvider.updateAll(appCtx)
                                        OngoingPrayerNotificationHelper.update(appCtx)
                                    }
                                }
                            } finally {
                                runCatching {
                                    if (wakeLock?.isHeld == true) wakeLock.release()
                                }
                                runCatching { pending.finish() }
                            }
                        }
                    }
                }

                ACTION_WARN_15 -> {
                    val prayer = PrayerType.fromNameOrNull(intent.getStringExtra(EXTRA_PRAYER_TYPE)) ?: return
                    val timeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val targetMillis = intent.getLongExtra(EXTRA_TARGET_TIME_MILLIS, 0L)
                    val customLabel = intent.getStringExtra(EXTRA_EVENT_LABEL)
                    val titleText = if (customLabel != null) {
                        "${customLabel}na 15 Dakika Kaldı"
                    } else {
                        "${prayer.displayName} Vaktine 15 Dakika Kaldı"
                    }
                    val subtitleLabel = customLabel ?: "${prayer.displayName} vakti"
                    if (targetMillis > 0L) {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = CountdownNotificationHelper.prayerWarn15Id(prayer),
                            badge = "15 DK KALA • 1. UYARI",
                            title = titleText,
                            subtitle = "$subtitleLabel saat $timeText • 1. uyarı",
                            detail = "Hazırlık için 1. uyarı; vakit girene kadar bildirimde geri sayar.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.PRAYER,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    } else {
                        postWarningNotification(
                            context = context,
                            id = CountdownNotificationHelper.prayerWarn15Id(prayer),
                            title = titleText,
                            message = "$subtitleLabel saat $timeText. Hazırlık için 1. uyarı."
                        )
                    }
                }

                ACTION_WARN_5 -> {
                    val prayer = PrayerType.fromNameOrNull(intent.getStringExtra(EXTRA_PRAYER_TYPE)) ?: return
                    val timeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val targetMillis = intent.getLongExtra(EXTRA_TARGET_TIME_MILLIS, 0L)
                    val customLabel = intent.getStringExtra(EXTRA_EVENT_LABEL)
                    val titleText = if (customLabel != null) {
                        "${customLabel}na 5 Dakika Kaldı!"
                    } else {
                        "${prayer.displayName} Vaktine 5 Dakika Kaldı!"
                    }
                    val subtitleLabel = customLabel ?: "${prayer.displayName} vakti"
                    if (targetMillis > 0L) {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = CountdownNotificationHelper.prayerWarn5Id(prayer),
                            previousIdToCancel = CountdownNotificationHelper.prayerWarn15Id(prayer),
                            badge = "5 DK KALA • SON UYARI",
                            title = titleText,
                            subtitle = "$subtitleLabel saat $timeText • 2. ve son uyarı",
                            detail = "Abdest ve hazırlık için son uyarı; vakit girene kadar geri sayar.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.PRAYER,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    } else {
                        postWarningNotification(
                            context = context,
                            id = CountdownNotificationHelper.prayerWarn5Id(prayer),
                            title = titleText,
                            message = "$subtitleLabel saat $timeText. 2. ve son uyarı."
                        )
                    }
                }

                ACTION_KERAHAT_START -> {
                    val silentRefreshOnly = intent.getBooleanExtra(EXTRA_SILENT_REFRESH_ONLY, false)
                    if (!silentRefreshOnly) {
                        val kerahatName = intent.getStringExtra(EXTRA_KERAHAT_TYPE) ?: return
                        val kerahat = KerahatType.entries.firstOrNull { it.name == kerahatName } ?: return
                        val rangeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                        val endText = intent.getStringExtra(EXTRA_KERAHAT_END_TEXT) ?: ""
                        val targetMillis = intent.getLongExtra(EXTRA_TARGET_TIME_MILLIS, 0L)
                        if (targetMillis > 0L) {
                            val subtitle = if (endText.isNotEmpty()) {
                                "Çıkış: $endText ($rangeText)"
                            } else {
                                rangeText
                            }
                            CountdownNotificationHelper.postCountdownNotification(
                                context = context,
                                id = CountdownNotificationHelper.kerahatId(kerahat),
                                badge = "KERAHAT VAKTİ",
                                title = "${kerahat.title} Başladı",
                                subtitle = subtitle,
                                detail = "${kerahat.fiqhNote} ($rangeText)",
                                targetWallMillis = targetMillis,
                                style = CountdownNotificationStyle.KERAHAT,
                                enableFullScreen = settings.fullScreenWarningEnabled
                            )
                        } else {
                            postWarningNotification(
                                context = context,
                                id = CountdownNotificationHelper.kerahatId(kerahat),
                                title = "${kerahat.title} Başladı ($rangeText)",
                                message = kerahat.fiqhNote
                            )
                        }
                    }
                }

                ACTION_KERAHAT_END -> {
                    val kerahatName = intent.getStringExtra(EXTRA_KERAHAT_TYPE)
                    val kerahat = KerahatType.entries.firstOrNull { it.name == kerahatName }
                    if (kerahat != null) {
                        CountdownNotificationHelper.cancelKerahatCountdown(context, kerahat)
                    }
                }

                ACTION_FRIDAY_REMINDER -> {
                    val timeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val leadMins = intent.getIntExtra(EXTRA_FRIDAY_LEAD_MINUTES, settings.fridayReminderMinutesBefore)
                    val targetMillis = intent.getLongExtra(EXTRA_TARGET_TIME_MILLIS, 0L)
                    if (targetMillis > 0L) {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = CountdownNotificationHelper.FRIDAY_REMINDER_ID,
                            badge = "HAYIRLI CUMALAR",
                            title = "Cuma Namazına $leadMins dk Kaldı",
                            subtitle = "Öğle vakti saat $timeText",
                            detail = "${settings.location.displayTitle} için Cuma namazı hazırlık hatırlatıcısı.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.PRAYER,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    } else {
                        postWarningNotification(
                            context = context,
                            id = CountdownNotificationHelper.FRIDAY_REMINDER_ID,
                            title = "Hayırlı Cumalar • Cuma Namazına $leadMins dk Kaldı",
                            message = "${settings.location.displayTitle} için Cuma (Öğle) vakti saat $timeText. Hazırlık hatırlatıcısı."
                        )
                    }
                }

                ACTION_SAHUR_ALARM -> {
                    val imsakText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val leadMins = intent.getIntExtra(EXTRA_SAHUR_LEAD_MINUTES, settings.sahurMinutesBefore)
                    val targetMillis = intent.getLongExtra(EXTRA_TARGET_TIME_MILLIS, 0L)
                    if (targetMillis > 0L) {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = CountdownNotificationHelper.SAHUR_ALARM_ID,
                            badge = "SAHUR UYANMA ALARMI",
                            title = "Sahur Vakti • İmsak'a $leadMins dk Kaldı",
                            subtitle = "İmsak saati: $imsakText",
                            detail = "${settings.location.displayTitle} için sahur hazırlık uyarısı; imsak girene kadar geri sayar.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.PRAYER,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    } else {
                        postWarningNotification(
                            context = context,
                            id = CountdownNotificationHelper.SAHUR_ALARM_ID,
                            title = "Sahur Vakti • İmsak'a $leadMins dk Kaldı",
                            message = "${settings.location.displayTitle} için imsak vakti saat $imsakText."
                        )
                    }
                }

                ACTION_KANDIL_REMINDER -> {
                    val name = intent.getStringExtra(EXTRA_KANDIL_NAME) ?: "Mübarek Gün"
                    val hijri = intent.getStringExtra(EXTRA_KANDIL_HIJRI) ?: ""
                    val suffix = if (hijri.isNotBlank()) " ($hijri)" else ""
                    postWarningNotification(
                        context = context,
                        id = CountdownNotificationHelper.KANDIL_REMINDER_ID,
                        title = "Yarın $name",
                        message = "Yarın $name$suffix. Mübarek gün ve geceniz hayırlara vesile olsun."
                    )
                    PrayerAlarmScheduler.rescheduleAll(context, settings, app.prayerTimesRepository)
                }

                ACTION_TEST_WARNING -> {
                    val isKerahat = intent.getBooleanExtra(EXTRA_TEST_IS_KERAHAT, false)
                    val (nextId, prevId) = CountdownNotificationHelper.nextTestId(isKerahat)
                    val targetMillis = System.currentTimeMillis() + (if (isKerahat) 45L else 15L) * 60_000L
                    if (isKerahat) {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = nextId,
                            previousIdToCancel = prevId,
                            badge = "TEST • KERAHAT VAKTİ",
                            title = "Test • Kerahat Çıkmasına Kalan",
                            subtitle = "45 dk kerahat süresi • Çıkana kadar geri sayar",
                            detail = "Ses, titreşim, bildirim geri sayımı ve kilit ekranında tam ekran uyarısı çalışıyor.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.KERAHAT,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    } else {
                        CountdownNotificationHelper.postCountdownNotification(
                            context = context,
                            id = nextId,
                            previousIdToCancel = prevId,
                            badge = "TEST • 15 DK KALA",
                            title = "Test • Ezan Vaktine 15 Dakika Kaldı",
                            subtitle = "Özel uyarı tonu, titreşim ve canlı geri sayım",
                            detail = "Ekran kilitliyken tam ekran açılır; kapatınca geri sayım bildirimde devam eder.",
                            targetWallMillis = targetMillis,
                            style = CountdownNotificationStyle.PRAYER,
                            enableFullScreen = settings.fullScreenWarningEnabled
                        )
                    }
                }

                ACTION_PRAYER_TIME -> {
                    val prayer = PrayerType.fromNameOrNull(intent.getStringExtra(EXTRA_PRAYER_TYPE)) ?: return
                    val timeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val deferSabahAdhan = intent.getBooleanExtra(EXTRA_DEFER_SABAH_ADHAN, false)
                    val silentRefreshOnly = intent.getBooleanExtra(EXTRA_SILENT_REFRESH_ONLY, false)

                    if (silentRefreshOnly) {
                        // Widget & notification bar refresh handled below; avoid rescheduleAll() cancelling simultaneous alarms (e.g. Sabah Kerahat at Güneş)
                    } else if (deferSabahAdhan && prayer == PrayerType.IMSAK) {
                        val sabahTimeText = intent.getStringExtra(EXTRA_SABAH_ADHAN_TIME_TEXT) ?: ""
                        if (settings.hasAnyPreWarningFor(PrayerType.IMSAK) || settings.sahurAlarmEnabled) {
                            val suffix = if (sabahTimeText.isNotBlank()) " Sabah ezanı saat $sabahTimeText." else ""
                            postWarningNotification(
                                context = context,
                                id = PRAYER_ARRIVAL_NOTIF_ID,
                                title = "İmsak Vakti Girdi ($timeText)",
                                message = "${settings.location.displayTitle} için imsak vakti başladı.$suffix",
                                timeoutAfterMillis = 20L * 60_000L
                            )
                        }
                    } else {
                        // Clear pre-prayer & ending kerahat countdown notifications immediately on prayer arrival
                        CountdownNotificationHelper.cancelPrayerCountdown(context, prayer)

                        // 1. Auto-silent at prayer arrival using this prayer's configured duration (Cuma override on Fridays)
                        val zone = runCatching { ZoneId.of(settings.location.timezoneId) }
                            .getOrDefault(ZoneId.systemDefault())
                        val dayOfWeek = LocalDate.now(zone).dayOfWeek
                        val silentMinutes = settings.silentDurationFor(prayer, dayOfWeek)
                        val silentLabel = if (prayer == PrayerType.OGLE && dayOfWeek == DayOfWeek.FRIDAY) {
                            "Cuma"
                        } else {
                            prayer.displayName
                        }

                        val silenced = if (settings.autoSilentEnabled && prayer in settings.autoSilentPrayers) {
                            AutoSilentManager.enterSilentMode(
                                context = context,
                                prayerName = silentLabel,
                                durationSeconds = silentMinutes * 60L
                            )
                        } else false

                        // 2. Optional Adhan recitation for this prayer
                        val adhanStarted = if (settings.adhanEnabled && prayer.hasAdhan && prayer in settings.adhanEnabledPrayers) {
                            AdhanPlaybackService.start(context, prayer, isPreview = false)
                        } else false

                        // 3. Avoid duplicate notifications when Auto-Silent or Adhan already shows one;
                        // otherwise reuse a single rolling prayer-arrival notification ID with auto-dismiss.
                        if (!adhanStarted && !silenced) {
                            postWarningNotification(
                                context = context,
                                id = PRAYER_ARRIVAL_NOTIF_ID,
                                title = "${prayer.displayName} Vakti Girdi ($timeText)",
                                message = "${settings.location.displayTitle} için ${prayer.displayName.lowercase()} vakti.",
                                timeoutAfterMillis = 20L * 60_000L
                            )
                        } else if (silenced) {
                            NotificationManagerCompat.from(context).cancel(PRAYER_ARRIVAL_NOTIF_ID)
                        }
                    }
                }

                ACTION_SABAH_ADHAN -> {
                    val timeText = intent.getStringExtra(EXTRA_PRAYER_TIME_TEXT) ?: ""
                    val silentRefreshOnly = intent.getBooleanExtra(EXTRA_SILENT_REFRESH_ONLY, false)
                    if (!silentRefreshOnly) {
                        CountdownNotificationHelper.cancelPrayerCountdown(context, PrayerType.IMSAK)

                        val silentMinutes = settings.silentDurationFor(PrayerType.IMSAK)
                        val silenced = if (settings.autoSilentEnabled && PrayerType.IMSAK in settings.autoSilentPrayers) {
                            AutoSilentManager.enterSilentMode(
                                context = context,
                                prayerName = "Sabah",
                                durationSeconds = silentMinutes * 60L
                            )
                        } else false

                        val adhanStarted = if (settings.adhanEnabled && PrayerType.IMSAK in settings.adhanEnabledPrayers) {
                            AdhanPlaybackService.start(context, PrayerType.IMSAK, isPreview = false)
                        } else false

                        if (!adhanStarted && !silenced) {
                            postWarningNotification(
                                context = context,
                                id = PRAYER_ARRIVAL_NOTIF_ID,
                                title = "Sabah Ezanı Okundu ($timeText)",
                                message = "${settings.location.displayTitle} için sabah namazı vakti.",
                                timeoutAfterMillis = 20L * 60_000L
                            )
                        } else if (silenced) {
                            NotificationManagerCompat.from(context).cancel(PRAYER_ARRIVAL_NOTIF_ID)
                        }
                    }
                }

                ACTION_TEST_ENTER_SILENT -> {
                    val durationSec = intent.getLongExtra(EXTRA_TEST_DURATION_SECONDS, 15L).coerceIn(5L, 120L)
                    AutoSilentManager.enterSilentMode(
                        context = context,
                        prayerName = "Test",
                        durationSeconds = durationSec
                    )
                }

                ACTION_RESTORE_SOUND -> {
                    AutoSilentManager.restoreSoundMode(
                        context = context,
                        restoreAlwaysLoud = settings.restoreAlwaysLoud,
                        isManual = false
                    )
                }

                ACTION_MANUAL_RESTORE_SOUND -> {
                    AutoSilentManager.restoreSoundMode(
                        context = context,
                        restoreAlwaysLoud = settings.restoreAlwaysLoud,
                        isManual = true
                    )
                }

                ACTION_RESTORE_PRAYER_BAR -> {
                    if (settings.persistentPrayerBarEnabled) {
                        OngoingPrayerNotificationHelper.update(context)
                    }
                }

                ACTION_STATUS_BAR_TICK -> {
                    OngoingPrayerNotificationHelper.update(context)
                    PrayerTimelineWidgetProvider.updateAll(context)
                    PrayerWidgetProvider.updateAll(context)
                }
            }

            // Update Home Screen Widget & Persistent Prayer Bar when prayer/kerahat/silent/date/time changes
            if (action in setOf(
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_DATE_CHANGED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
                    ACTION_RESCHEDULE_DAILY,
                    ACTION_PRAYER_TIME,
                    ACTION_SABAH_ADHAN,
                    ACTION_KERAHAT_START,
                    ACTION_KERAHAT_END,
                    ACTION_RESTORE_SOUND,
                    ACTION_MANUAL_RESTORE_SOUND
                )
            ) {
                PrayerWidgetProvider.updateAll(context)
                PrayerTimelineWidgetProvider.updateAll(context)
                OngoingPrayerNotificationHelper.update(context)
            }
        } finally {
            if (!wakeLockTransferred) {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
            }
        }
    }

    private fun postWarningNotification(
        context: Context,
        id: Int,
        title: String,
        message: String,
        timeoutAfterMillis: Long = 0L
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationChannels.createAll(context)
        val openIntent = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, NotificationChannels.CHANNEL_WARNINGS)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSound(NotificationChannels.warningSoundUri(context))
            .setVibrate(longArrayOf(0, 350, 160, 350))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
        if (timeoutAfterMillis > 0L) {
            builder.setTimeoutAfter(timeoutAfterMillis)
        }
        val notif = builder.build()
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notif)
            CountdownNotificationHelper.triggerWarningVibration(context)
        }
    }

    companion object {
        private const val PRAYER_ARRIVAL_NOTIF_ID = 3300

        const val ACTION_WARN_15 = "com.namazvakti.app.ACTION_WARN_15"
        const val ACTION_WARN_5 = "com.namazvakti.app.ACTION_WARN_5"
        const val ACTION_KERAHAT_START = "com.namazvakti.app.ACTION_KERAHAT_START"
        const val ACTION_KERAHAT_END = "com.namazvakti.app.ACTION_KERAHAT_END"
        const val ACTION_FRIDAY_REMINDER = "com.namazvakti.app.ACTION_FRIDAY_REMINDER"
        const val ACTION_SAHUR_ALARM = "com.namazvakti.app.ACTION_SAHUR_ALARM"
        const val ACTION_KANDIL_REMINDER = "com.namazvakti.app.ACTION_KANDIL_REMINDER"
        const val ACTION_PRAYER_TIME = "com.namazvakti.app.ACTION_PRAYER_TIME"
        const val ACTION_SABAH_ADHAN = "com.namazvakti.app.ACTION_SABAH_ADHAN"
        const val ACTION_TEST_WARNING = "com.namazvakti.app.ACTION_TEST_WARNING"
        const val ACTION_TEST_ENTER_SILENT = "com.namazvakti.app.ACTION_TEST_ENTER_SILENT"
        const val ACTION_RESTORE_SOUND = "com.namazvakti.app.ACTION_RESTORE_SOUND"
        const val ACTION_MANUAL_RESTORE_SOUND = "com.namazvakti.app.ACTION_MANUAL_RESTORE_SOUND"
        const val ACTION_RESCHEDULE_DAILY = "com.namazvakti.app.ACTION_RESCHEDULE_DAILY"
        const val ACTION_RESTORE_PRAYER_BAR = "com.namazvakti.app.ACTION_RESTORE_PRAYER_BAR"
        const val ACTION_STATUS_BAR_TICK = "com.namazvakti.app.ACTION_STATUS_BAR_TICK"

        const val EXTRA_PRAYER_TYPE = "prayer_type"
        const val EXTRA_KERAHAT_TYPE = "kerahat_type"
        const val EXTRA_PRAYER_TIME_TEXT = "prayer_time_text"
        const val EXTRA_KERAHAT_END_TEXT = "kerahat_end_text"
        const val EXTRA_TARGET_TIME_MILLIS = "target_time_millis"
        const val EXTRA_FRIDAY_LEAD_MINUTES = "friday_lead_minutes"
        const val EXTRA_SAHUR_LEAD_MINUTES = "sahur_lead_minutes"
        const val EXTRA_KANDIL_NAME = "kandil_name"
        const val EXTRA_KANDIL_HIJRI = "kandil_hijri"
        const val EXTRA_EVENT_LABEL = "event_label"
        const val EXTRA_DEFER_SABAH_ADHAN = "defer_sabah_adhan"
        const val EXTRA_SABAH_ADHAN_TIME_TEXT = "sabah_adhan_time_text"
        const val EXTRA_SILENT_REFRESH_ONLY = "silent_refresh_only"
        const val EXTRA_TEST_DURATION_SECONDS = "test_duration_seconds"
        const val EXTRA_TEST_IS_KERAHAT = "test_is_kerahat"
    }
}

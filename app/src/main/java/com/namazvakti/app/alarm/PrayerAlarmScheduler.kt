package com.namazvakti.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.namazvakti.app.MainActivity
import com.namazvakti.app.data.PrayerTimesRepository
import com.namazvakti.app.data.ReligiousGuideData
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.domain.KerahatType
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object PrayerAlarmScheduler {

    private const val PREFS_STATE = "namaz_alarm_scheduler_state"
    private const val KEY_LAST_SIGNATURE = "last_sig"
    private const val KEY_LAST_BOOT_ELAPSED = "last_boot_ts"
    private const val REQ_RESTORE_SOUND = 9901
    private const val REQ_DAILY_RESCHEDULE = 9902
    private const val REQ_TEST_SILENT = 9903
    private const val REQ_TEST_WARNING = 9904
    private const val REQ_STATUS_BAR_TICK = 9905
    private val TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Returns false when today's exact alarms for [settings] were already registered since last reboot,
     * preventing a cold BroadcastReceiver process start (e.g. at Güneş 07:54:00) from cancelling
     * simultaneous alarms scheduled at the exact same second (such as Sabah Kerahat start).
     */
    fun needsColdStartReschedule(context: Context, settings: AppSettings): Boolean {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        val zone = runCatching { ZoneId.of(settings.location.timezoneId) }.getOrDefault(ZoneId.systemDefault())
        val expectedSig = buildScheduleSignature(LocalDate.now(zone), settings)
        val savedSig = prefs.getString(KEY_LAST_SIGNATURE, null) ?: return true
        if (savedSig != expectedSig) return true
        val savedBootEpoch = prefs.getLong(KEY_LAST_BOOT_ELAPSED, -1L)
        val currentBootEpoch = System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime()
        // If device rebooted (boot wall epoch shifted by > 2 minutes), reschedule is required
        return kotlin.math.abs(currentBootEpoch - savedBootEpoch) > 120_000L
    }

    private fun markRescheduled(context: Context, today: LocalDate, settings: AppSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_STATE, Context.MODE_PRIVATE)
        val bootEpoch = System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime()
        prefs.edit()
            .putString(KEY_LAST_SIGNATURE, buildScheduleSignature(today, settings))
            .putLong(KEY_LAST_BOOT_ELAPSED, bootEpoch)
            .apply()
    }

    private fun buildScheduleSignature(today: LocalDate, s: AppSettings): String =
        "${today}_${s.location.latitude}_${s.location.longitude}_${s.location.timezoneId}_" +
            "${s.calculationMethod.name}_${s.sabahAdhanMode.name}_${s.sabahAdhanDelayMinutes}_" +
            "${s.warn15MinEnabled}_${s.warn5MinEnabled}_${s.warn15EnabledPrayers.size}_${s.warn5EnabledPrayers.size}_" +
            "${s.adhanEnabled}_${s.adhanEnabledPrayers.size}_${s.autoSilentEnabled}_${s.autoSilentPrayers.size}_" +
            "${s.kerahatAlertEnabled}_${s.fridayReminderEnabled}_${s.sahurAlarmEnabled}_${s.kandilReminderEnabled}_" +
            "${s.persistentPrayerBarEnabled}"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return am.canScheduleExactAlarms()
    }

    fun rescheduleAll(
        context: Context,
        settings: AppSettings,
        prayerTimesRepository: PrayerTimesRepository
    ) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val zone = runCatching { ZoneId.of(settings.location.timezoneId) }.getOrDefault(ZoneId.systemDefault())
        val today = LocalDate.now(zone)
        val nowMillis = System.currentTimeMillis()

        // Cancel all existing 2-day prayer, kerahat & Friday alarms cleanly before scheduling fresh ones
        for (dayOffset in 0..1) {
            for (prayer in PrayerType.entries) {
                cancelAlarm(appCtx, am, requestCode(dayOffset, prayer, 1), PrayerAlarmReceiver.ACTION_WARN_15)
                cancelAlarm(appCtx, am, requestCode(dayOffset, prayer, 2), PrayerAlarmReceiver.ACTION_WARN_5)
                cancelAlarm(appCtx, am, requestCode(dayOffset, prayer, 3), PrayerAlarmReceiver.ACTION_PRAYER_TIME)
            }
            for (kerahat in KerahatType.entries) {
                cancelAlarm(appCtx, am, kerahatRequestCode(dayOffset, kerahat), PrayerAlarmReceiver.ACTION_KERAHAT_START)
                cancelAlarm(appCtx, am, kerahatEndRequestCode(dayOffset, kerahat), PrayerAlarmReceiver.ACTION_KERAHAT_END)
            }
            cancelAlarm(appCtx, am, fridayRequestCode(dayOffset), PrayerAlarmReceiver.ACTION_FRIDAY_REMINDER)
            cancelAlarm(appCtx, am, sahurRequestCode(dayOffset), PrayerAlarmReceiver.ACTION_SAHUR_ALARM)
            cancelAlarm(appCtx, am, sabahAdhanRequestCode(dayOffset), PrayerAlarmReceiver.ACTION_SABAH_ADHAN)
        }
        cancelAlarm(appCtx, am, REQ_KANDIL_REMINDER, PrayerAlarmReceiver.ACTION_KANDIL_REMINDER)

        val hasWidgets = hasActiveWidgets(appCtx)

        // Schedule today's remaining + tomorrow's prayers
        for (dayOffset in 0..1) {
            val targetDate = today.plusDays(dayOffset.toLong())
            val prayerDay = prayerTimesRepository.getPrayerDayImmediate(
                date = targetDate,
                location = settings.location,
                method = settings.calculationMethod
            )

            val sabahAdhanZdt = settings.resolveSabahAdhanTime(prayerDay)
            val imsakZdt = prayerDay.zonedDateTime(PrayerType.IMSAK)
            val isSabahShifted = sabahAdhanZdt.isAfter(imsakZdt)
            val sabahAdhanStr = sabahAdhanZdt.toLocalTime().format(TIME_FMT)

            for (prayer in PrayerType.entries) {
                val prayerZdt = prayerDay.zonedDateTime(prayer)
                val prayerMillis = prayerZdt.toInstant().toEpochMilli()
                val timeStr = prayerZdt.toLocalTime().format(TIME_FMT)

                // For İmsak when Sabah Ezanı is shifted later (e.g. +33 dk or Güneş - 60 dk),
                // pre-adhan warnings (15 dk / 5 dk) target the Sabah Ezanı timestamp.
                val warnTargetZdt = if (prayer == PrayerType.IMSAK && isSabahShifted) sabahAdhanZdt else prayerZdt
                val warnTargetMillis = warnTargetZdt.toInstant().toEpochMilli()
                val warnTimeStr = warnTargetZdt.toLocalTime().format(TIME_FMT)
                val warnLabel = if (prayer == PrayerType.IMSAK && isSabahShifted) "Sabah Ezanı" else null

                val warn15Enabled = settings.isWarn15EnabledFor(prayer)
                val warn5Enabled = settings.isWarn5EnabledFor(prayer)
                val anyWarnEnabled = warn15Enabled || warn5Enabled

                // 1. 15-minute first warning (per-prayer toggle + AlarmClock reliability)
                if (warn15Enabled) {
                    val trigger15 = warnTargetMillis - 15L * 60_000L
                    if (trigger15 > nowMillis + 2_000L) {
                        scheduleExact(
                            context = appCtx,
                            am = am,
                            reqCode = requestCode(dayOffset, prayer, 1),
                            action = PrayerAlarmReceiver.ACTION_WARN_15,
                            prayer = prayer,
                            prayerTimeText = warnTimeStr,
                            triggerAtMillis = trigger15,
                            targetTimeMillis = warnTargetMillis,
                            useAlarmClock = true,
                            eventLabel = warnLabel
                        )
                    }
                }

                // 2. 5-minute second warning (per-prayer toggle + AlarmClock reliability)
                if (warn5Enabled) {
                    val trigger5 = warnTargetMillis - 5L * 60_000L
                    if (trigger5 > nowMillis + 2_000L) {
                        scheduleExact(
                            context = appCtx,
                            am = am,
                            reqCode = requestCode(dayOffset, prayer, 2),
                            action = PrayerAlarmReceiver.ACTION_WARN_5,
                            prayer = prayer,
                            prayerTimeText = warnTimeStr,
                            triggerAtMillis = trigger5,
                            targetTimeMillis = warnTargetMillis,
                            useAlarmClock = true,
                            eventLabel = warnLabel
                        )
                    }
                }

                // 3. Prayer time arrival (when Sabah Adhan is shifted after İmsak, defer Sabah adhan/silent to ACTION_SABAH_ADHAN)
                val deferSabahAdhan = prayer == PrayerType.IMSAK && isSabahShifted
                val needsFgs = !deferSabahAdhan && (
                    (settings.adhanEnabled && prayer.hasAdhan && prayer in settings.adhanEnabledPrayers) ||
                        (settings.autoSilentEnabled && prayer in settings.autoSilentPrayers)
                    )
                val silentRefreshOnly = !needsFgs && !anyWarnEnabled && !deferSabahAdhan
                val needsArrival = needsFgs || anyWarnEnabled || deferSabahAdhan || settings.persistentPrayerBarEnabled || hasWidgets

                if (needsArrival && prayerMillis > nowMillis + 2_000L) {
                    scheduleExact(
                        context = appCtx,
                        am = am,
                        reqCode = requestCode(dayOffset, prayer, 3),
                        action = PrayerAlarmReceiver.ACTION_PRAYER_TIME,
                        prayer = prayer,
                        prayerTimeText = timeStr,
                        triggerAtMillis = prayerMillis,
                        targetTimeMillis = prayerMillis,
                        useAlarmClock = !deferSabahAdhan && !silentRefreshOnly,
                        deferSabahAdhan = deferSabahAdhan,
                        sabahAdhanTimeText = if (deferSabahAdhan) sabahAdhanStr else null,
                        silentRefreshOnly = silentRefreshOnly
                    )
                }
            }

            // 3.5 Dedicated Sabah Ezanı alarm when shifted after İmsak (e.g. +30 dk or Güneş - 60 dk)
            if (isSabahShifted) {
                val sabahMillis = sabahAdhanZdt.toInstant().toEpochMilli()
                val needsSabahAction =
                    (settings.adhanEnabled && PrayerType.IMSAK in settings.adhanEnabledPrayers) ||
                        (settings.autoSilentEnabled && PrayerType.IMSAK in settings.autoSilentPrayers) ||
                        settings.hasAnyPreWarningFor(PrayerType.IMSAK)
                val sabahSilentRefreshOnly = !needsSabahAction
                if ((needsSabahAction || settings.persistentPrayerBarEnabled || hasWidgets) && sabahMillis > nowMillis + 2_000L) {
                    scheduleExact(
                        context = appCtx,
                        am = am,
                        reqCode = sabahAdhanRequestCode(dayOffset),
                        action = PrayerAlarmReceiver.ACTION_SABAH_ADHAN,
                        prayer = PrayerType.IMSAK,
                        prayerTimeText = sabahAdhanStr,
                        triggerAtMillis = sabahMillis,
                        targetTimeMillis = sabahMillis,
                        useAlarmClock = !sabahSilentRefreshOnly,
                        eventLabel = "Sabah Ezanı",
                        silentRefreshOnly = sabahSilentRefreshOnly
                    )
                }
            }

            // 4. Kerahat start & end alarms (AlarmClock for start alert; lighter exact alarm for silent exit)
            for (window in KerahatCalculator.calculateWindows(prayerDay)) {
                val startMillis = window.startZdt.toInstant().toEpochMilli()
                val endMillis = window.endZdt.toInstant().toEpochMilli()
                val rangeText = "${window.start.format(TIME_FMT)} - ${window.end.format(TIME_FMT)}"
                val endText = window.end.format(TIME_FMT)

                if ((settings.kerahatAlertEnabled || settings.persistentPrayerBarEnabled || hasWidgets) && startMillis > nowMillis + 2_000L) {
                    val silentOnly = !settings.kerahatAlertEnabled
                    val intent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_KERAHAT_START
                        putExtra(PrayerAlarmReceiver.EXTRA_KERAHAT_TYPE, window.type.name)
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, rangeText)
                        putExtra(PrayerAlarmReceiver.EXTRA_KERAHAT_END_TEXT, endText)
                        putExtra(PrayerAlarmReceiver.EXTRA_TARGET_TIME_MILLIS, endMillis)
                        if (silentOnly) putExtra(PrayerAlarmReceiver.EXTRA_SILENT_REFRESH_ONLY, true)
                    }
                    val pi = PendingIntent.getBroadcast(
                        appCtx,
                        kerahatRequestCode(dayOffset, window.type),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setAlarmCompat(appCtx, am, startMillis, pi, useAlarmClock = !silentOnly)
                }

                // Schedule end alarm to clear Kerahat countdown & switch widget/bar back
                if ((settings.kerahatAlertEnabled || settings.persistentPrayerBarEnabled || hasWidgets || window.type == KerahatType.SABAH) && endMillis > nowMillis + 2_000L) {
                    val endIntent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_KERAHAT_END
                        putExtra(PrayerAlarmReceiver.EXTRA_KERAHAT_TYPE, window.type.name)
                    }
                    val endPi = PendingIntent.getBroadcast(
                        appCtx,
                        kerahatEndRequestCode(dayOffset, window.type),
                        endIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setAlarmCompat(appCtx, am, endMillis, endPi, useAlarmClock = false)
                }
            }

            // 5. Friday prayer (Cuma Namazı) reminder (AlarmClock for exact wake + live countdown)
            if (settings.fridayReminderEnabled && targetDate.dayOfWeek == DayOfWeek.FRIDAY) {
                val ogleZdt = prayerDay.zonedDateTime(PrayerType.OGLE)
                val ogleMillis = ogleZdt.toInstant().toEpochMilli()
                val leadMins = settings.fridayReminderMinutesBefore.toLong()
                val triggerFriday = ogleMillis - leadMins * 60_000L
                if (triggerFriday > nowMillis + 2_000L) {
                    val intent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_FRIDAY_REMINDER
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, ogleZdt.toLocalTime().format(TIME_FMT))
                        putExtra(PrayerAlarmReceiver.EXTRA_FRIDAY_LEAD_MINUTES, settings.fridayReminderMinutesBefore)
                        putExtra(PrayerAlarmReceiver.EXTRA_TARGET_TIME_MILLIS, ogleMillis)
                    }
                    val pi = PendingIntent.getBroadcast(
                        appCtx,
                        fridayRequestCode(dayOffset),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setAlarmCompat(appCtx, am, triggerFriday, pi, useAlarmClock = true)
                }
            }

            // 6. Sahur wake-up alarm (configured minutes before İmsak)
            if (settings.sahurAlarmEnabled) {
                val imsakZdt = prayerDay.zonedDateTime(PrayerType.IMSAK)
                val imsakMillis = imsakZdt.toInstant().toEpochMilli()
                val leadMins = settings.sahurMinutesBefore.coerceIn(20, 120)
                val triggerSahur = imsakMillis - leadMins.toLong() * 60_000L
                if (triggerSahur > nowMillis + 2_000L) {
                    val intent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                        action = PrayerAlarmReceiver.ACTION_SAHUR_ALARM
                        putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, imsakZdt.toLocalTime().format(TIME_FMT))
                        putExtra(PrayerAlarmReceiver.EXTRA_SAHUR_LEAD_MINUTES, leadMins)
                        putExtra(PrayerAlarmReceiver.EXTRA_TARGET_TIME_MILLIS, imsakMillis)
                    }
                    val pi = PendingIntent.getBroadcast(
                        appCtx,
                        sahurRequestCode(dayOffset),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    setAlarmCompat(appCtx, am, triggerSahur, pi, useAlarmClock = true)
                }
            }
        }

        // 7. Next Kandil / Blessed Day eve reminder (1 day before at 20:00 local time — works unlimited years!)
        if (settings.kandilReminderEnabled) {
            val nextEvent = ReligiousGuideData.upcomingReligiousDays(today, limit = 8)
                .mapNotNull { item ->
                    val eveMillis = item.date.minusDays(1)
                        .atTime(20, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                    if (eveMillis > nowMillis + 2_000L) item to eveMillis else null
                }
                .minByOrNull { it.second }

            if (nextEvent != null) {
                val (item, triggerMillis) = nextEvent
                val intent = Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                    action = PrayerAlarmReceiver.ACTION_KANDIL_REMINDER
                    putExtra(PrayerAlarmReceiver.EXTRA_KANDIL_NAME, item.name)
                    putExtra(PrayerAlarmReceiver.EXTRA_KANDIL_HIJRI, item.hijriNote)
                }
                val pi = PendingIntent.getBroadcast(
                    appCtx,
                    REQ_KANDIL_REMINDER,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setAlarmCompat(appCtx, am, triggerMillis, pi, useAlarmClock = false)
            }
        }

        // Daily rollover reschedule at 00:01 tomorrow (lightweight exact alarm)
        val nextMidnight = today.plusDays(1).atTime(0, 1).atZone(zone).toInstant().toEpochMilli()
        val dailyPi = PendingIntent.getBroadcast(
            appCtx,
            REQ_DAILY_RESCHEDULE,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_RESCHEDULE_DAILY
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(appCtx, am, nextMidnight, dailyPi, useAlarmClock = false)
        markRescheduled(appCtx, today, settings)
    }

    fun scheduleSilentTest(
        context: Context,
        delaySeconds: Long = 3L,
        silentDurationSeconds: Long = 15L
    ) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1000L
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_TEST_SILENT,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_TEST_ENTER_SILENT
                putExtra(PrayerAlarmReceiver.EXTRA_TEST_DURATION_SECONDS, silentDurationSeconds)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(appCtx, am, triggerAt, pi, useAlarmClock = true)
    }

    fun scheduleWarningTest(
        context: Context,
        delaySeconds: Long = 3L,
        isKerahat: Boolean = false
    ) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1000L
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_TEST_WARNING + if (isKerahat) 1 else 0,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_TEST_WARNING
                putExtra(PrayerAlarmReceiver.EXTRA_TEST_IS_KERAHAT, isKerahat)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(appCtx, am, triggerAt, pi, useAlarmClock = true)
    }

    fun scheduleRestoreSound(context: Context, triggerAtMillis: Long) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_RESTORE_SOUND,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_RESTORE_SOUND
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(appCtx, am, triggerAtMillis, pi, useAlarmClock = true)
    }

    fun cancelRestoreSound(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_RESTORE_SOUND,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_RESTORE_SOUND
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    /** Lightweight exact alarm for the 60->1 min status-bar crescent countdown (zero AlarmClock icon). */
    fun scheduleStatusBarTick(context: Context, triggerAtMillis: Long) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = PendingIntent.getBroadcast(
            appCtx,
            REQ_STATUS_BAR_TICK,
            Intent(appCtx, PrayerAlarmReceiver::class.java).apply {
                action = PrayerAlarmReceiver.ACTION_STATUS_BAR_TICK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(appCtx, am, triggerAtMillis, pi, useAlarmClock = false)
    }

    fun cancelStatusBarTick(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        cancelAlarm(appCtx, am, REQ_STATUS_BAR_TICK, PrayerAlarmReceiver.ACTION_STATUS_BAR_TICK)
    }

    private fun scheduleExact(
        context: Context,
        am: AlarmManager,
        reqCode: Int,
        action: String,
        prayer: PrayerType,
        prayerTimeText: String,
        triggerAtMillis: Long,
        targetTimeMillis: Long,
        useAlarmClock: Boolean,
        eventLabel: String? = null,
        deferSabahAdhan: Boolean = false,
        sabahAdhanTimeText: String? = null,
        silentRefreshOnly: Boolean = false
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TYPE, prayer.name)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME_TEXT, prayerTimeText)
            putExtra(PrayerAlarmReceiver.EXTRA_TARGET_TIME_MILLIS, targetTimeMillis)
            if (eventLabel != null) {
                putExtra(PrayerAlarmReceiver.EXTRA_EVENT_LABEL, eventLabel)
            }
            if (deferSabahAdhan) {
                putExtra(PrayerAlarmReceiver.EXTRA_DEFER_SABAH_ADHAN, true)
            }
            if (sabahAdhanTimeText != null) {
                putExtra(PrayerAlarmReceiver.EXTRA_SABAH_ADHAN_TIME_TEXT, sabahAdhanTimeText)
            }
            if (silentRefreshOnly) {
                putExtra(PrayerAlarmReceiver.EXTRA_SILENT_REFRESH_ONLY, true)
            }
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmCompat(context, am, triggerAtMillis, pi, useAlarmClock = useAlarmClock)
    }

    private fun cancelAlarm(context: Context, am: AlarmManager, reqCode: Int, action: String) {
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            Intent(context, PrayerAlarmReceiver::class.java).apply { this.action = action },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun setAlarmCompat(
        context: Context,
        am: AlarmManager,
        triggerAtMillis: Long,
        pi: PendingIntent,
        useAlarmClock: Boolean
    ) {
        if (canScheduleExactAlarms(context)) {
            if (useAlarmClock) {
                // Only FGS-launching alarms use setAlarmClock (required for Android 17 AudioHardening / BFGS)
                val showPi = PendingIntent.getActivity(
                    context,
                    9999,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching {
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showPi), pi)
                }.onFailure {
                    runCatching {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                    }.onFailure {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                    }
                }
            } else {
                // Lighter exact alarm for notification-only alerts (preserves Deep Doze battery)
                runCatching {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }.onFailure {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun hasActiveWidgets(context: Context): Boolean = runCatching {
        val mgr = AppWidgetManager.getInstance(context)
        val hasMain = mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java)).isNotEmpty()
        val hasTimeline = mgr.getAppWidgetIds(ComponentName(context, PrayerTimelineWidgetProvider::class.java)).isNotEmpty()
        hasMain || hasTimeline
    }.getOrDefault(false)

    private fun requestCode(dayOffset: Int, prayer: PrayerType, eventKind: Int): Int =
        1000 + dayOffset * 100 + prayer.ordinal * 10 + eventKind

    private fun kerahatRequestCode(dayOffset: Int, kerahat: KerahatType): Int =
        2500 + dayOffset * 10 + kerahat.ordinal

    private fun kerahatEndRequestCode(dayOffset: Int, kerahat: KerahatType): Int =
        2550 + dayOffset * 10 + kerahat.ordinal

    private fun fridayRequestCode(dayOffset: Int): Int =
        2600 + dayOffset

    private fun sahurRequestCode(dayOffset: Int): Int =
        2700 + dayOffset

    private fun sabahAdhanRequestCode(dayOffset: Int): Int =
        2750 + dayOffset

    private const val REQ_KANDIL_REMINDER = 2800
}

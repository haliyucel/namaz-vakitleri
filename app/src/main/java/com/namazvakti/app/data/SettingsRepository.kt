package com.namazvakti.app.data

import android.content.Context
import android.content.SharedPreferences
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.CalculationMethod
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.model.NotificationBarTheme
import com.namazvakti.app.model.PrayerBarStyle
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.model.SabahAdhanMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun current(): AppSettings = _settings.value

    fun update(transform: (AppSettings) -> AppSettings): AppSettings = synchronized(this) {
        val next = transform(_settings.value)
        save(next)
        _settings.value = next
        next
    }

    private fun load(): AppSettings {
        val defaultLoc = LocationInfo.DEFAULT_ISTANBUL
        val location = LocationInfo(
            country = prefs.getString(KEY_LOC_COUNTRY, defaultLoc.country) ?: defaultLoc.country,
            countryCode = prefs.getString(KEY_LOC_COUNTRY_CODE, defaultLoc.countryCode) ?: defaultLoc.countryCode,
            province = prefs.getString(KEY_LOC_PROVINCE, defaultLoc.province) ?: defaultLoc.province,
            district = prefs.getString(KEY_LOC_DISTRICT, defaultLoc.district) ?: defaultLoc.district,
            latitude = java.lang.Double.longBitsToDouble(
                prefs.getLong(KEY_LOC_LAT, java.lang.Double.doubleToRawLongBits(defaultLoc.latitude))
            ),
            longitude = java.lang.Double.longBitsToDouble(
                prefs.getLong(KEY_LOC_LON, java.lang.Double.doubleToRawLongBits(defaultLoc.longitude))
            ),
            timezoneId = prefs.getString(KEY_LOC_TZ, defaultLoc.timezoneId) ?: defaultLoc.timezoneId,
            isGpsDetected = prefs.getBoolean(KEY_LOC_IS_GPS, false)
        )

        val legacySilentMinutes = prefs.getInt(KEY_AUTO_SILENT_MINUTES, 20)
            .coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
        val hasPerPrayerSilent = prefs.getBoolean(KEY_AUTO_SILENT_PER_PRAYER_MIGRATED, false)
        val perPrayerDurations = PrayerType.ADHAN_PRAYERS.associateWith { prayer ->
            val fallback = if (!hasPerPrayerSilent && legacySilentMinutes != 20) {
                legacySilentMinutes
            } else {
                AppSettings.DEFAULT_SILENT_DURATIONS[prayer] ?: legacySilentMinutes
            }
            prefs.getInt(silentDurationKey(prayer), fallback)
                .coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
        }
        val fridayFallback = if (!hasPerPrayerSilent && legacySilentMinutes > AppSettings.DEFAULT_FRIDAY_SILENT_MINUTES) {
            legacySilentMinutes
        } else {
            AppSettings.DEFAULT_FRIDAY_SILENT_MINUTES
        }
        val fridaySilentMinutes = prefs.getInt(KEY_AUTO_SILENT_FRIDAY_MINUTES, fridayFallback)
            .coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)

        val legacyAlertPrayers = loadPrayerSet(KEY_ALERT_PRAYERS, PrayerType.entries.toSet())
        val warn15Prayers = if (prefs.contains(KEY_WARN_15_PRAYERS)) {
            loadPrayerSet(KEY_WARN_15_PRAYERS, legacyAlertPrayers)
        } else {
            legacyAlertPrayers
        }
        val warn5Prayers = if (prefs.contains(KEY_WARN_5_PRAYERS)) {
            loadPrayerSet(KEY_WARN_5_PRAYERS, legacyAlertPrayers)
        } else {
            legacyAlertPrayers
        }
        val sabahMode = SabahAdhanMode.fromNameOrDefault(
            prefs.getString(KEY_SABAH_ADHAN_MODE, SabahAdhanMode.DIYANET_BEFORE_SUNRISE.name)
        )
        val sabahDelay = prefs.getInt(KEY_SABAH_ADHAN_DELAY, AppSettings.DEFAULT_SABAH_ADHAN_DELAY_MINUTES)
            .coerceIn(AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES, AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES)

        return AppSettings(
            location = location,
            calculationMethod = CalculationMethod.fromNameOrDefault(
                prefs.getString(KEY_CALC_METHOD, CalculationMethod.DIYANET.name)
            ),
            warn15MinEnabled = prefs.getBoolean(KEY_WARN_15, true),
            warn5MinEnabled = prefs.getBoolean(KEY_WARN_5, true),
            warn15EnabledPrayers = warn15Prayers,
            warn5EnabledPrayers = warn5Prayers,
            fullScreenWarningEnabled = prefs.getBoolean(KEY_FULL_SCREEN_WARNING, true),
            kerahatAlertEnabled = prefs.getBoolean(KEY_KERAHAT_ALERT, true),
            fridayReminderEnabled = prefs.getBoolean(KEY_FRIDAY_REMINDER, true),
            fridayReminderMinutesBefore = prefs.getInt(KEY_FRIDAY_MINUTES, 60).coerceIn(15, 180),
            ramadanFastingModeEnabled = prefs.getBoolean(KEY_RAMADAN_FASTING_MODE, false),
            sahurAlarmEnabled = prefs.getBoolean(KEY_SAHUR_ALARM_ENABLED, false),
            sahurMinutesBefore = prefs.getInt(KEY_SAHUR_MINUTES_BEFORE, 60).coerceIn(20, 120),
            kandilReminderEnabled = prefs.getBoolean(KEY_KANDIL_REMINDER_ENABLED, true),
            persistentPrayerBarEnabled = prefs.getBoolean(KEY_PERSISTENT_PRAYER_BAR, true),
            prayerBarStyle = PrayerBarStyle.fromNameOrDefault(
                prefs.getString(KEY_PRAYER_BAR_STYLE, PrayerBarStyle.PREMIUM_CARD.name)
            ),
            notificationBarTheme = NotificationBarTheme.fromNameOrDefault(
                prefs.getString(KEY_NOTIF_BAR_THEME, NotificationBarTheme.EMERALD.name)
            ),
            liveUpdateChipEnabled = prefs.getBoolean(KEY_LIVE_UPDATE_CHIP, false),
            floatingBadgeEnabled = prefs.getBoolean(KEY_FLOATING_BADGE_ENABLED, false),
            floatingBadgeOnlyLast60Min = prefs.getBoolean(KEY_FLOATING_BADGE_ONLY_60, false),
            autoLocationUpdateEnabled = prefs.getBoolean(KEY_AUTO_LOCATION_ENABLED, true),
            autoLocationThresholdKm = prefs.getInt(
                KEY_AUTO_LOCATION_THRESHOLD_KM,
                AppSettings.DEFAULT_AUTO_LOCATION_THRESHOLD_KM
            ).coerceIn(
                AppSettings.MIN_AUTO_LOCATION_THRESHOLD_KM,
                AppSettings.MAX_AUTO_LOCATION_THRESHOLD_KM
            ),
            backgroundAutoLocationEnabled = prefs.getBoolean(KEY_BG_AUTO_LOCATION_ENABLED, false),
            sabahAdhanMode = sabahMode,
            sabahAdhanDelayMinutes = sabahDelay,
            alertEnabledPrayers = warn15Prayers + warn5Prayers,
            adhanEnabled = prefs.getBoolean(KEY_ADHAN_ENABLED, false),
            adhanEnabledPrayers = loadPrayerSet(KEY_ADHAN_PRAYERS, PrayerType.ADHAN_PRAYERS.toSet()),
            autoSilentEnabled = prefs.getBoolean(KEY_AUTO_SILENT_ENABLED, true),
            autoSilentDurationMinutes = legacySilentMinutes,
            autoSilentDurationsByPrayer = perPrayerDurations,
            fridaySilentDurationMinutes = fridaySilentMinutes,
            autoSilentPrayers = loadPrayerSet(KEY_AUTO_SILENT_PRAYERS, PrayerType.ADHAN_PRAYERS.toSet()),
            restoreAlwaysLoud = prefs.getBoolean(KEY_RESTORE_ALWAYS_LOUD, true)
        )
    }

    private fun save(s: AppSettings) {
        val editor = prefs.edit()
            .putString(KEY_LOC_COUNTRY, s.location.country)
            .putString(KEY_LOC_COUNTRY_CODE, s.location.countryCode)
            .putString(KEY_LOC_PROVINCE, s.location.province)
            .putString(KEY_LOC_DISTRICT, s.location.district)
            .putLong(KEY_LOC_LAT, java.lang.Double.doubleToRawLongBits(s.location.latitude))
            .putLong(KEY_LOC_LON, java.lang.Double.doubleToRawLongBits(s.location.longitude))
            .putString(KEY_LOC_TZ, s.location.timezoneId)
            .putBoolean(KEY_LOC_IS_GPS, s.location.isGpsDetected)
            .putString(KEY_CALC_METHOD, s.calculationMethod.name)
            .putBoolean(KEY_WARN_15, s.warn15MinEnabled)
            .putBoolean(KEY_WARN_5, s.warn5MinEnabled)
            .putStringSet(KEY_WARN_15_PRAYERS, s.warn15EnabledPrayers.map { it.name }.toSet())
            .putStringSet(KEY_WARN_5_PRAYERS, s.warn5EnabledPrayers.map { it.name }.toSet())
            .putBoolean(KEY_FULL_SCREEN_WARNING, s.fullScreenWarningEnabled)
            .putBoolean(KEY_KERAHAT_ALERT, s.kerahatAlertEnabled)
            .putBoolean(KEY_FRIDAY_REMINDER, s.fridayReminderEnabled)
            .putInt(KEY_FRIDAY_MINUTES, s.fridayReminderMinutesBefore)
            .putBoolean(KEY_RAMADAN_FASTING_MODE, s.ramadanFastingModeEnabled)
            .putBoolean(KEY_SAHUR_ALARM_ENABLED, s.sahurAlarmEnabled)
            .putInt(KEY_SAHUR_MINUTES_BEFORE, s.sahurMinutesBefore.coerceIn(20, 120))
            .putBoolean(KEY_KANDIL_REMINDER_ENABLED, s.kandilReminderEnabled)
            .putBoolean(KEY_PERSISTENT_PRAYER_BAR, s.persistentPrayerBarEnabled)
            .putString(KEY_PRAYER_BAR_STYLE, s.prayerBarStyle.name)
            .putString(KEY_NOTIF_BAR_THEME, s.notificationBarTheme.name)
            .putBoolean(KEY_LIVE_UPDATE_CHIP, s.liveUpdateChipEnabled)
            .putBoolean(KEY_FLOATING_BADGE_ENABLED, s.floatingBadgeEnabled)
            .putBoolean(KEY_FLOATING_BADGE_ONLY_60, s.floatingBadgeOnlyLast60Min)
            .putBoolean(KEY_AUTO_LOCATION_ENABLED, s.autoLocationUpdateEnabled)
            .putInt(
                KEY_AUTO_LOCATION_THRESHOLD_KM,
                s.autoLocationThresholdKm.coerceIn(
                    AppSettings.MIN_AUTO_LOCATION_THRESHOLD_KM,
                    AppSettings.MAX_AUTO_LOCATION_THRESHOLD_KM
                )
            )
            .putBoolean(KEY_BG_AUTO_LOCATION_ENABLED, s.backgroundAutoLocationEnabled)
            .putString(KEY_SABAH_ADHAN_MODE, s.sabahAdhanMode.name)
            .putInt(
                KEY_SABAH_ADHAN_DELAY,
                s.sabahAdhanDelayMinutes.coerceIn(
                    AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                    AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES
                )
            )
            .putStringSet(KEY_ALERT_PRAYERS, (s.warn15EnabledPrayers + s.warn5EnabledPrayers).map { it.name }.toSet())
            .putBoolean(KEY_ADHAN_ENABLED, s.adhanEnabled)
            .putStringSet(KEY_ADHAN_PRAYERS, s.adhanEnabledPrayers.map { it.name }.toSet())
            .putBoolean(KEY_AUTO_SILENT_ENABLED, s.autoSilentEnabled)
            .putInt(KEY_AUTO_SILENT_MINUTES, s.autoSilentDurationMinutes)
            .putBoolean(KEY_AUTO_SILENT_PER_PRAYER_MIGRATED, true)
            .putInt(
                KEY_AUTO_SILENT_FRIDAY_MINUTES,
                s.fridaySilentDurationMinutes.coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
            )
            .putStringSet(KEY_AUTO_SILENT_PRAYERS, s.autoSilentPrayers.map { it.name }.toSet())
            .putBoolean(KEY_RESTORE_ALWAYS_LOUD, s.restoreAlwaysLoud)

        for (prayer in PrayerType.ADHAN_PRAYERS) {
            editor.putInt(silentDurationKey(prayer), s.silentDurationFor(prayer))
        }
        editor.apply()
    }

    private fun silentDurationKey(prayer: PrayerType): String = "${KEY_AUTO_SILENT_PRAYER_PREFIX}${prayer.name}"

    private fun loadPrayerSet(key: String, default: Set<PrayerType>): Set<PrayerType> {
        val raw = prefs.getStringSet(key, null) ?: return default
        return raw.mapNotNull { PrayerType.fromNameOrNull(it) }.toSet()
    }

    companion object {
        private const val PREFS_NAME = "namaz_vakitleri_settings"
        private const val KEY_LOC_COUNTRY = "loc_country"
        private const val KEY_LOC_COUNTRY_CODE = "loc_country_code"
        private const val KEY_LOC_PROVINCE = "loc_province"
        private const val KEY_LOC_DISTRICT = "loc_district"
        private const val KEY_LOC_LAT = "loc_lat"
        private const val KEY_LOC_LON = "loc_lon"
        private const val KEY_LOC_TZ = "loc_tz"
        private const val KEY_LOC_IS_GPS = "loc_is_gps"
        private const val KEY_CALC_METHOD = "calc_method"
        private const val KEY_WARN_15 = "warn_15"
        private const val KEY_WARN_5 = "warn_5"
        private const val KEY_WARN_15_PRAYERS = "warn_15_prayers"
        private const val KEY_WARN_5_PRAYERS = "warn_5_prayers"
        private const val KEY_FULL_SCREEN_WARNING = "full_screen_warning"
        private const val KEY_KERAHAT_ALERT = "kerahat_alert"
        private const val KEY_FRIDAY_REMINDER = "friday_reminder"
        private const val KEY_FRIDAY_MINUTES = "friday_minutes"
        private const val KEY_RAMADAN_FASTING_MODE = "ramadan_fasting_mode"
        private const val KEY_SAHUR_ALARM_ENABLED = "sahur_alarm_enabled"
        private const val KEY_SAHUR_MINUTES_BEFORE = "sahur_minutes_before"
        private const val KEY_KANDIL_REMINDER_ENABLED = "kandil_reminder_enabled"
        private const val KEY_PERSISTENT_PRAYER_BAR = "persistent_prayer_bar"
        private const val KEY_PRAYER_BAR_STYLE = "prayer_bar_style"
        private const val KEY_NOTIF_BAR_THEME = "notif_bar_theme"
        private const val KEY_LIVE_UPDATE_CHIP = "live_update_chip"
        private const val KEY_FLOATING_BADGE_ENABLED = "floating_badge_enabled"
        private const val KEY_FLOATING_BADGE_ONLY_60 = "floating_badge_only_60"
        private const val KEY_AUTO_LOCATION_ENABLED = "auto_location_enabled"
        private const val KEY_AUTO_LOCATION_THRESHOLD_KM = "auto_location_threshold_km"
        private const val KEY_BG_AUTO_LOCATION_ENABLED = "bg_auto_location_enabled"
        private const val KEY_SABAH_ADHAN_MODE = "sabah_adhan_mode"
        private const val KEY_SABAH_ADHAN_DELAY = "sabah_adhan_delay_min"
        private const val KEY_ALERT_PRAYERS = "alert_prayers"
        private const val KEY_ADHAN_ENABLED = "adhan_enabled"
        private const val KEY_ADHAN_PRAYERS = "adhan_prayers"
        private const val KEY_AUTO_SILENT_ENABLED = "auto_silent_enabled"
        private const val KEY_AUTO_SILENT_MINUTES = "auto_silent_minutes"
        private const val KEY_AUTO_SILENT_PER_PRAYER_MIGRATED = "auto_silent_per_prayer_migrated"
        private const val KEY_AUTO_SILENT_PRAYER_PREFIX = "auto_silent_min_"
        private const val KEY_AUTO_SILENT_FRIDAY_MINUTES = "auto_silent_min_FRIDAY"
        private const val KEY_AUTO_SILENT_PRAYERS = "auto_silent_prayers"
        private const val KEY_RESTORE_ALWAYS_LOUD = "restore_always_loud"
    }
}

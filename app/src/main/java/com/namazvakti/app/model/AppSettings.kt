package com.namazvakti.app.model

import com.namazvakti.app.domain.HijriCalendarConverter
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime

enum class SabahAdhanMode(val label: String) {
    AFTER_IMSAK("İmsak'tan sonra (+dk)"),
    DIYANET_BEFORE_SUNRISE("Güneş'ten 1 saat önce");

    companion object {
        fun fromNameOrDefault(name: String?): SabahAdhanMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DIYANET_BEFORE_SUNRISE
    }
}

enum class NotificationBarTheme(val label: String) {
    SYSTEM("Sistem"),
    EMERALD("Zümrüt"),
    NIGHT("Gece");

    companion object {
        fun fromNameOrDefault(name: String?): NotificationBarTheme =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EMERALD
    }
}

enum class PrayerBarStyle(val label: String) {
    PREMIUM_CARD("7 Vakit Kartı"),
    NOW_BAR_LIVE("Samsung Now Bar");

    companion object {
        fun fromNameOrDefault(name: String?): PrayerBarStyle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: PREMIUM_CARD
    }
}

data class AppSettings(
    val location: LocationInfo = LocationInfo.DEFAULT_ISTANBUL,
    val calculationMethod: CalculationMethod = CalculationMethod.DIYANET,
    val warn15MinEnabled: Boolean = true,
    val warn5MinEnabled: Boolean = true,
    val warn15EnabledPrayers: Set<PrayerType> = PrayerType.entries.toSet(),
    val warn5EnabledPrayers: Set<PrayerType> = PrayerType.entries.toSet(),
    val fullScreenWarningEnabled: Boolean = true,
    val kerahatAlertEnabled: Boolean = true,
    val fridayReminderEnabled: Boolean = true,
    val fridayReminderMinutesBefore: Int = 60,
    val ramadanFastingModeEnabled: Boolean = false,
    val sahurAlarmEnabled: Boolean = false,
    val sahurMinutesBefore: Int = 60,
    val kandilReminderEnabled: Boolean = true,
    val persistentPrayerBarEnabled: Boolean = true,
    val prayerBarStyle: PrayerBarStyle = PrayerBarStyle.PREMIUM_CARD,
    val notificationBarTheme: NotificationBarTheme = NotificationBarTheme.EMERALD,
    val liveUpdateChipEnabled: Boolean = false,
    val floatingBadgeEnabled: Boolean = false,
    val floatingBadgeOnlyLast60Min: Boolean = false,
    val autoLocationUpdateEnabled: Boolean = true,
    val autoLocationThresholdKm: Int = DEFAULT_AUTO_LOCATION_THRESHOLD_KM,
    val backgroundAutoLocationEnabled: Boolean = false,
    val sabahAdhanMode: SabahAdhanMode = SabahAdhanMode.DIYANET_BEFORE_SUNRISE,
    val sabahAdhanDelayMinutes: Int = DEFAULT_SABAH_ADHAN_DELAY_MINUTES,
    val alertEnabledPrayers: Set<PrayerType> = PrayerType.entries.toSet(),
    val adhanEnabled: Boolean = false,
    val adhanEnabledPrayers: Set<PrayerType> = PrayerType.ADHAN_PRAYERS.toSet(),
    val autoSilentEnabled: Boolean = true,
    val autoSilentDurationMinutes: Int = 20,
    val autoSilentDurationsByPrayer: Map<PrayerType, Int> = DEFAULT_SILENT_DURATIONS,
    val fridaySilentDurationMinutes: Int = DEFAULT_FRIDAY_SILENT_MINUTES,
    val autoSilentPrayers: Set<PrayerType> = PrayerType.ADHAN_PRAYERS.toSet(),
    val restoreAlwaysLoud: Boolean = true
) {
    fun isWarn15EnabledFor(prayer: PrayerType): Boolean =
        warn15MinEnabled && prayer in warn15EnabledPrayers

    fun isWarn5EnabledFor(prayer: PrayerType): Boolean =
        warn5MinEnabled && prayer in warn5EnabledPrayers

    fun hasAnyPreWarningFor(prayer: PrayerType): Boolean =
        isWarn15EnabledFor(prayer) || isWarn5EnabledFor(prayer)

    fun withWarn15ForPrayer(prayer: PrayerType, enabled: Boolean): AppSettings {
        val base = if (enabled && !warn15MinEnabled) mutableSetOf() else warn15EnabledPrayers.toMutableSet()
        if (enabled) base.add(prayer) else base.remove(prayer)
        val masterOn = if (enabled) true else base.isNotEmpty()
        return copy(
            warn15MinEnabled = masterOn,
            warn15EnabledPrayers = base,
            alertEnabledPrayers = (if (masterOn) base else emptySet()) +
                (if (warn5MinEnabled) warn5EnabledPrayers else emptySet())
        )
    }

    fun withWarn5ForPrayer(prayer: PrayerType, enabled: Boolean): AppSettings {
        val base = if (enabled && !warn5MinEnabled) mutableSetOf() else warn5EnabledPrayers.toMutableSet()
        if (enabled) base.add(prayer) else base.remove(prayer)
        val masterOn = if (enabled) true else base.isNotEmpty()
        return copy(
            warn5MinEnabled = masterOn,
            warn5EnabledPrayers = base,
            alertEnabledPrayers = (if (warn15MinEnabled) warn15EnabledPrayers else emptySet()) +
                (if (masterOn) base else emptySet())
        )
    }

    /**
     * Resolves the effective Sabah (morning) adhan timestamp for [prayerDay].
     * - [SabahAdhanMode.DIYANET_BEFORE_SUNRISE]: 60 minutes before sunrise outside Ramadan,
     *   exact İmsak time during Ramadan (matching Turkey Diyanet mosque practice).
     * - [SabahAdhanMode.AFTER_IMSAK]: exact [sabahAdhanDelayMinutes] after İmsak.
     * Always clamped to [İmsak, Güneş - 5 dk] so it never fires before İmsak or after sunrise.
     */
    fun resolveSabahAdhanTime(prayerDay: PrayerDay): ZonedDateTime {
        val imsakZdt = prayerDay.zonedDateTime(PrayerType.IMSAK)
        val gunesZdt = prayerDay.zonedDateTime(PrayerType.GUNES)
        val latestSafe = gunesZdt.minusMinutes(5)
        val maxAllowed = if (latestSafe.isAfter(imsakZdt)) latestSafe else imsakZdt

        val raw = when (sabahAdhanMode) {
            SabahAdhanMode.DIYANET_BEFORE_SUNRISE -> {
                if (HijriCalendarConverter.isRamadan(prayerDay.date)) {
                    imsakZdt
                } else {
                    gunesZdt.minusMinutes(DIYANET_SABAH_BEFORE_SUNRISE_MINUTES.toLong())
                }
            }
            SabahAdhanMode.AFTER_IMSAK -> {
                val offset = sabahAdhanDelayMinutes.coerceIn(MIN_SABAH_ADHAN_DELAY_MINUTES, MAX_SABAH_ADHAN_DELAY_MINUTES)
                imsakZdt.plusMinutes(offset.toLong())
            }
        }
        return when {
            raw.isBefore(imsakZdt) -> imsakZdt
            raw.isAfter(maxAllowed) -> maxAllowed
            else -> raw
        }
    }

    fun effectiveSabahAdhanDelayMinutes(prayerDay: PrayerDay): Long {
        val imsakZdt = prayerDay.zonedDateTime(PrayerType.IMSAK)
        val sabahZdt = resolveSabahAdhanTime(prayerDay)
        return Duration.between(imsakZdt, sabahZdt).toMinutes().coerceAtLeast(0L)
    }
    /**
     * Returns the configured silent duration (minutes) for [prayer] on [dayOfWeek].
     * On Fridays, Öğle automatically uses [fridaySilentDurationMinutes] for Cuma prayer.
     */
    fun silentDurationFor(prayer: PrayerType, dayOfWeek: DayOfWeek = DayOfWeek.MONDAY): Int {
        if (prayer == PrayerType.OGLE && dayOfWeek == DayOfWeek.FRIDAY) {
            return fridaySilentDurationMinutes.coerceIn(MIN_SILENT_MINUTES, MAX_SILENT_MINUTES)
        }
        val raw = autoSilentDurationsByPrayer[prayer]
            ?: DEFAULT_SILENT_DURATIONS[prayer]
            ?: autoSilentDurationMinutes
        return raw.coerceIn(MIN_SILENT_MINUTES, MAX_SILENT_MINUTES)
    }

    fun withPrayerSilentDuration(prayer: PrayerType, minutes: Int): AppSettings {
        val clamped = minutes.coerceIn(MIN_SILENT_MINUTES, MAX_SILENT_MINUTES)
        val updated = autoSilentDurationsByPrayer.toMutableMap().apply {
            put(prayer, clamped)
        }
        return copy(autoSilentDurationsByPrayer = updated)
    }

    companion object {
        const val MIN_SILENT_MINUTES = 5
        const val MAX_SILENT_MINUTES = 180
        const val DEFAULT_FRIDAY_SILENT_MINUTES = 45
        const val MIN_SABAH_ADHAN_DELAY_MINUTES = 0
        const val MAX_SABAH_ADHAN_DELAY_MINUTES = 90
        const val DEFAULT_SABAH_ADHAN_DELAY_MINUTES = 30
        const val DIYANET_SABAH_BEFORE_SUNRISE_MINUTES = 60
        const val DEFAULT_AUTO_LOCATION_THRESHOLD_KM = 25
        const val MIN_AUTO_LOCATION_THRESHOLD_KM = 10
        const val MAX_AUTO_LOCATION_THRESHOLD_KM = 150

        val DEFAULT_SILENT_DURATIONS: Map<PrayerType, Int> = mapOf(
            PrayerType.IMSAK to 20,
            PrayerType.OGLE to 20,
            PrayerType.IKINDI to 20,
            PrayerType.AKSAM to 15,
            PrayerType.YATSI to 25
        )
    }
}

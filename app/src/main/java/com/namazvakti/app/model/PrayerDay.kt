package com.namazvakti.app.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class PrayerDay(
    val date: LocalDate,
    val timezoneId: String,
    val hijriDateText: String,
    val times: Map<PrayerType, LocalTime>,
    val sourceLabel: String
) {
    fun zonedDateTime(type: PrayerType): ZonedDateTime {
        val zone = runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault())
        val time = times[type] ?: LocalTime.MIDNIGHT
        val aksam = times[PrayerType.AKSAM]
        val resolvedDate = if (type == PrayerType.YATSI && aksam != null && time.isBefore(aksam)) {
            date.plusDays(1)
        } else {
            date
        }
        return ZonedDateTime.of(resolvedDate, time, zone)
    }
}

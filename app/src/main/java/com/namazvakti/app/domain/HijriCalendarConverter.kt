package com.namazvakti.app.domain

import java.time.LocalDate
import kotlin.math.floor

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int
) {
    val monthNameTr: String
        get() = HijriCalendarConverter.monthNameTr(month)

    fun formatTurkish(): String = "$day $monthNameTr $year"
}

/**
 * Bidirectional Tabular/Kuwaiti Hijri <-> Gregorian calendar converter
 * matching the exact Julian Day formulation used in PrayerTimeCalculator.
 */
object HijriCalendarConverter {

    val HIJRI_MONTHS_TR: List<String> = listOf(
        "Muharrem", "Safer", "Rebiülevvel", "Rebiülahir",
        "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Şaban",
        "Ramazan", "Şevval", "Zilkade", "Zilhicce"
    )

    const val RAMADAN_MONTH = 9

    fun monthNameTr(month: Int): String =
        HIJRI_MONTHS_TR[(month - 1).coerceIn(0, 11)]

    fun gregorianToHijri(date: LocalDate): HijriDate {
        val jd = gregorianToJd(date.year, date.monthValue, date.dayOfMonth)
        return jdToHijri(jd)
    }

    fun hijriToGregorian(year: Int, month: Int, day: Int): LocalDate {
        val safeYear = year.coerceIn(1, 2500)
        val safeMonth = month.coerceIn(1, 12)
        val safeDay = day.coerceIn(1, 30)
        val jd = hijriToJd(safeYear, safeMonth, safeDay)
        return jdToGregorian(jd)
    }

    fun isRamadan(date: LocalDate): Boolean =
        gregorianToHijri(date).month == RAMADAN_MONTH

    fun findNextRamadanStart(fromDate: LocalDate): LocalDate {
        val h = gregorianToHijri(fromDate)
        val targetHijriYear = if (h.month < RAMADAN_MONTH || (h.month == RAMADAN_MONTH && h.day == 1)) {
            h.year
        } else {
            h.year + 1
        }
        return hijriToGregorian(targetHijriYear, RAMADAN_MONTH, 1)
    }

    private fun gregorianToJd(year: Int, month: Int, day: Int): Long {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return (floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5).toLong() + 1L
    }

    private fun jdToHijri(jd: Long): HijriDate {
        val l0 = jd - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l2) / 709L).toInt().coerceIn(1, 12)
        val day = (l2 - (709L * month) / 24L).toInt().coerceIn(1, 30)
        val year = (30L * n + j - 30L).toInt()
        return HijriDate(year = year, month = month, day = day)
    }

    private fun hijriToJd(year: Int, month: Int, day: Int): Long {
        val y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        return ((11L * y + 3L) / 30L) + 354L * y + 30L * m - ((m - 1L) / 2L) + d + 1948440L - 385L
    }

    private fun jdToGregorian(jd: Long): LocalDate {
        val l = jd + 68569L
        val n = (4L * l) / 146097L
        val l1 = l - (146097L * n + 3L) / 4L
        val i = (4000L * (l1 + 1L)) / 1461001L
        val l2 = l1 - (1461L * i) / 4L + 31L
        val j = (80L * l2) / 2447L
        val day = (l2 - (2447L * j) / 80L).toInt()
        val l3 = j / 11L
        val month = (j + 2L - 12L * l3).toInt()
        val year = (100L * (n - 49L) + i + l3).toInt()
        return LocalDate.of(year, month.coerceIn(1, 12), day.coerceIn(1, 31))
    }
}

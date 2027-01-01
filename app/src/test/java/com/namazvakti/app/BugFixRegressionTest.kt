package com.namazvakti.app

import com.namazvakti.app.alarm.StatusBarCountdownIcon
import com.namazvakti.app.data.ReligiousGuideData
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.domain.PrayerTimeCalculator
import com.namazvakti.app.domain.ZekatCalculator
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.CalculationMethod
import com.namazvakti.app.model.PrayerDay
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.update.UpdateVersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class BugFixRegressionTest {

    @Test
    fun `post-midnight yatsi resolves to next calendar date`() {
        val date = LocalDate.of(2026, 6, 21)
        val day = PrayerDay(
            date = date,
            timezoneId = "Europe/Paris",
            hijriDateText = "6 Muharrem 1448",
            times = mapOf(
                PrayerType.IMSAK to LocalTime.of(3, 30),
                PrayerType.GUNES to LocalTime.of(5, 46),
                PrayerType.OGLE to LocalTime.of(13, 52),
                PrayerType.IKINDI to LocalTime.of(18, 8),
                PrayerType.AKSAM to LocalTime.of(21, 58),
                PrayerType.YATSI to LocalTime.of(1, 8)
            ),
            sourceLabel = "Test"
        )
        val aksamZdt = day.zonedDateTime(PrayerType.AKSAM)
        val yatsiZdt = day.zonedDateTime(PrayerType.YATSI)
        assertEquals(date.plusDays(1), yatsiZdt.toLocalDate())
        assertTrue(yatsiZdt.isAfter(aksamZdt))
    }

    @Test
    fun `polar latitude midnight sun and polar night never produce NaN or 00_00`() {
        val summer = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 6, 21),
            latitude = 69.6492,
            longitude = 18.9553,
            timezoneId = "Europe/Oslo",
            method = CalculationMethod.MWL
        )
        assertTrue(summer.times[PrayerType.GUNES] != LocalTime.MIDNIGHT)
        assertTrue(summer.times[PrayerType.AKSAM] != LocalTime.MIDNIGHT)

        val winter = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 12, 21),
            latitude = 69.6492,
            longitude = 18.9553,
            timezoneId = "Europe/Oslo",
            method = CalculationMethod.MWL
        )
        assertTrue(winter.times[PrayerType.GUNES] != LocalTime.MIDNIGHT)
        assertTrue(winter.times[PrayerType.AKSAM] != LocalTime.MIDNIGHT)
    }

    @Test
    fun `turkish amount parser handles thousands dots and decimal commas`() {
        assertEquals(300_000.0, ZekatCalculator.parseTurkishAmount("300.000"), 0.001)
        assertEquals(1_250_000.0, ZekatCalculator.parseTurkishAmount("1.250.000"), 0.001)
        assertEquals(300_000.50, ZekatCalculator.parseTurkishAmount("300.000,50"), 0.001)
        assertEquals(3_200.0, ZekatCalculator.parseTurkishAmount("3.200"), 0.001)
        assertEquals(80.18, ZekatCalculator.parseTurkishAmount("80,18"), 0.001)
        assertEquals(80.18, ZekatCalculator.parseTurkishAmount("80.18"), 0.001)
        assertEquals(0.0, ZekatCalculator.parseTurkishAmount(""), 0.001)
    }

    @Test
    fun `warn15 single prayer toggle after master off enables only that prayer`() {
        val masterOff = AppSettings().copy(warn15MinEnabled = false)
        val singleOn = masterOff.withWarn15ForPrayer(PrayerType.OGLE, true)
        assertTrue(singleOn.warn15MinEnabled)
        assertEquals(setOf(PrayerType.OGLE), singleOn.warn15EnabledPrayers)

        val allOffAgain = singleOn.withWarn15ForPrayer(PrayerType.OGLE, false)
        assertFalse(allOffAgain.warn15MinEnabled)
        assertTrue(allOffAgain.warn15EnabledPrayers.isEmpty())
    }

    @Test
    fun `version comparator allows stable release to upgrade matching prerelease`() {
        assertTrue(UpdateVersionComparator.isNewer("v1.2.5", "1.2.5-beta1"))
        assertFalse(UpdateVersionComparator.isNewer("v1.2.5-beta1", "1.2.5"))
        assertTrue(UpdateVersionComparator.isNewer("v1.2.5-beta2", "1.2.5-beta1"))
        assertFalse(UpdateVersionComparator.isNewer("v1.2.5", "1.2.5"))
    }

    @Test
    fun `last second before prayer returns 1 minute instead of 0`() {
        val target = 1_800_000_000_000L
        val (min, tick) = StatusBarCountdownIcon.computeMinuteAndNextTick(target - 500L, target)
        assertEquals(1, min)
        assertEquals(target + 500L, tick)
    }

    @Test
    fun `religious days calendar extends well beyond 2028 and auto-generates unlimited future years`() {
        val all = ReligiousGuideData.religiousDays
        assertTrue("Calendar must include full 2028–2040", all.last().date.year >= 2040)
        // Official 2027–2030 Diyanet Ramadan start dates
        assertTrue(all.any { it.name == "Ramazan Başlangıcı" && it.date == LocalDate.of(2027, 2, 8) && !it.isEstimated })
        assertTrue(all.any { it.name == "Ramazan Başlangıcı" && it.date == LocalDate.of(2028, 1, 28) && !it.isEstimated })
        assertTrue(all.any { it.name == "Ramazan Başlangıcı" && it.date == LocalDate.of(2029, 1, 16) && !it.isEstimated })
        assertTrue(all.any { it.name == "Ramazan Başlangıcı" && it.date == LocalDate.of(2030, 1, 5) && !it.isEstimated })
        assertTrue(all.any { it.name == "Ramazan Başlangıcı" && it.date == LocalDate.of(2030, 12, 26) && !it.isEstimated })
        // Seamless automatic continuation in 2031+
        assertTrue(all.any { it.date.year == 2031 && it.isEstimated })
        assertTrue(all.any { it.date.year == 2035 && it.isEstimated })
        // Dynamic upcoming query still yields dates even in year 2055
        val future2055 = ReligiousGuideData.upcomingReligiousDays(LocalDate.of(2055, 1, 1), limit = 10)
        assertEquals(10, future2055.size)
        assertTrue(future2055.all { !it.date.isBefore(LocalDate.of(2055, 1, 1)) })
        // Official Diyanet Ramadan window matches 2028 exact span
        assertTrue(HijriCalendarConverter.isRamadan(LocalDate.of(2028, 1, 28)))
        assertFalse(HijriCalendarConverter.isRamadan(LocalDate.of(2028, 1, 27)))
        assertTrue(HijriCalendarConverter.isRamadan(LocalDate.of(2028, 2, 25)))
        assertFalse(HijriCalendarConverter.isRamadan(LocalDate.of(2028, 2, 26)))
    }

    @Test
    fun `daylight duration delta lengthens in spring shortens in autumn and ignores DST jump`() {
        // Spring equinox in Istanbul: days lengthen by ~2-3 min/day
        val mar20 = PrayerTimeCalculator.calculate(LocalDate.of(2027, 3, 20), 41.0082, 28.9784, "Europe/Istanbul")
        val mar21 = PrayerTimeCalculator.calculate(LocalDate.of(2027, 3, 21), 41.0082, 28.9784, "Europe/Istanbul")
        val springInfo = PrayerTimeCalculator.computeDaylightChange(mar21, mar20)
        assertTrue("Spring day should lengthen, got ${springInfo.deltaMinutesFromPreviousDay}", springInfo.deltaMinutesFromPreviousDay in 2L..4L)
        assertTrue(springInfo.formattedDeltaTr().contains("uzadı"))

        // Autumn equinox in Istanbul: days shorten by ~2-3 min/day
        val sep22 = PrayerTimeCalculator.calculate(LocalDate.of(2027, 9, 22), 41.0082, 28.9784, "Europe/Istanbul")
        val sep23 = PrayerTimeCalculator.calculate(LocalDate.of(2027, 9, 23), 41.0082, 28.9784, "Europe/Istanbul")
        val autumnInfo = PrayerTimeCalculator.computeDaylightChange(sep23, sep22)
        assertTrue("Autumn day should shorten, got ${autumnInfo.deltaMinutesFromPreviousDay}", autumnInfo.deltaMinutesFromPreviousDay in -4L..-2L)
        assertTrue(autumnInfo.formattedDeltaTr().contains("kısaldı"))

        // Berlin DST spring-forward Sunday (2027-03-28): daylight delta must be ~+4 min, NOT +64 min!
        val berlinSat = PrayerTimeCalculator.calculate(LocalDate.of(2027, 3, 27), 52.52, 13.405, "Europe/Berlin", CalculationMethod.DIYANET)
        val berlinSun = PrayerTimeCalculator.calculate(LocalDate.of(2027, 3, 28), 52.52, 13.405, "Europe/Berlin", CalculationMethod.DIYANET)
        val dstInfo = PrayerTimeCalculator.computeDaylightChange(berlinSun, berlinSat)
        assertTrue("DST day must not add 60 min, got ${dstInfo.deltaMinutesFromPreviousDay}", dstInfo.deltaMinutesFromPreviousDay in 2L..6L)
    }
}

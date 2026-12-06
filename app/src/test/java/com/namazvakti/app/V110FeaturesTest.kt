package com.namazvakti.app

import com.namazvakti.app.data.IslamicLibraryData
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.domain.NisapBasis
import com.namazvakti.app.domain.QiblaCalculator
import com.namazvakti.app.domain.ZekatCalculator
import com.namazvakti.app.domain.ZekatInput
import com.namazvakti.app.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class V110FeaturesTest {

    @Test
    fun hijriGregorianRoundTripMatchesAcrossYears() {
        val sampleDates = listOf(
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2026, 2, 19),
            LocalDate.of(2026, 3, 20),
            LocalDate.of(2026, 12, 6),
            LocalDate.of(2027, 2, 8),
            LocalDate.of(2028, 2, 29)
        )
        for (date in sampleDates) {
            val hijri = HijriCalendarConverter.gregorianToHijri(date)
            assertTrue("Hijri month in range for $date", hijri.month in 1..12)
            assertTrue("Hijri day in range for $date", hijri.day in 1..30)
            val roundTrip = HijriCalendarConverter.hijriToGregorian(hijri.year, hijri.month, hijri.day)
            assertEquals("Round-trip date mismatch for $date -> $hijri", date, roundTrip)
        }
    }

    @Test
    fun ramadanDetectionAndNextStartAreConsistent() {
        val start2027 = HijriCalendarConverter.findNextRamadanStart(LocalDate.of(2026, 12, 6))
        assertTrue(start2027.isAfter(LocalDate.of(2026, 12, 6)))
        assertTrue(HijriCalendarConverter.isRamadan(start2027))
        assertTrue(HijriCalendarConverter.isRamadan(start2027.plusDays(15)))
        assertFalse(HijriCalendarConverter.isRamadan(start2027.minusDays(5)))
    }

    @Test
    fun zekatCalculatorEnforcesGoldAndSilverNisapAndFitre() {
        // Below 80.18g gold nisap (80.18 * 3000 = 240,540 TL)
        val below = ZekatCalculator.calculate(
            ZekatInput(
                goldGrams = 50.0,
                goldPricePerGram = 3000.0,
                cashTl = 50_000.0,
                debtsTl = 10_000.0,
                nisapBasis = NisapBasis.GOLD,
                fitrePerPerson = 180.0,
                householdCount = 4
            )
        )
        assertFalse(below.isZekatRequired)
        assertEquals(0.0, below.zekatAmount, 0.01)
        assertEquals(720.0, below.fitreTotal, 0.01)
        assertEquals(720.0, below.grandTotal, 0.01)

        // Above gold nisap: 100g * 3000 + 200,000 - 100,000 = 400,000 TL -> 2.5% = 10,000 TL
        val above = ZekatCalculator.calculate(
            ZekatInput(
                goldGrams = 100.0,
                goldPricePerGram = 3000.0,
                cashTl = 200_000.0,
                debtsTl = 100_000.0,
                nisapBasis = NisapBasis.GOLD,
                fitrePerPerson = 200.0,
                householdCount = 3
            )
        )
        assertTrue(above.isZekatRequired)
        assertEquals(400_000.0, above.netWealth, 0.01)
        assertEquals(10_000.0, above.zekatAmount, 0.01)
        assertEquals(600.0, above.fitreTotal, 0.01)
        assertEquals(10_600.0, above.grandTotal, 0.01)

        // Silver nisap (561.2g * 40 = 22,448 TL) triggers with 30,000 TL cash
        val silver = ZekatCalculator.calculate(
            ZekatInput(
                cashTl = 30_000.0,
                silverPricePerGram = 40.0,
                nisapBasis = NisapBasis.SILVER,
                householdCount = 0
            )
        )
        assertTrue(silver.isZekatRequired)
        assertEquals(750.0, silver.zekatAmount, 0.01)
    }

    @Test
    fun solarPositionAndGeodesicLineForIstanbul() {
        // June 21 10:06 UTC (~13:06 TRT, solar noon in Istanbul 29°E) -> Sun near due South (~180°), high altitude (~72°)
        val noonUtc = Instant.from(LocalDate.of(2026, 6, 21).atTime(10, 6).atOffset(ZoneOffset.UTC))
        val sunNoon = QiblaCalculator.solarPosition(noonUtc.toEpochMilli(), 41.0082, 28.9784)
        assertTrue(sunNoon.isDaylight)
        assertEquals(180.0, sunNoon.azimuthDeg, 6.0)
        assertTrue("Summer noon altitude should exceed 65 deg, got ${sunNoon.altitudeDeg}", sunNoon.altitudeDeg > 65.0)

        // Midnight in Istanbul (22:00 UTC) -> Sun below horizon
        val midnightUtc = Instant.from(LocalDate.of(2026, 6, 21).atTime(22, 0).atOffset(ZoneOffset.UTC))
        val sunNight = QiblaCalculator.solarPosition(midnightUtc.toEpochMilli(), 41.0082, 28.9784)
        assertFalse(sunNight.isDaylight)

        // Geodesic great-circle points start at user and end at Kaaba
        val pts = QiblaCalculator.geodesicPointsToKaaba(41.0082, 28.9784, steps = 20)
        assertEquals(21, pts.size)
        assertEquals(41.0082, pts.first().first, 0.001)
        assertEquals(28.9784, pts.first().second, 0.001)
        assertEquals(QiblaCalculator.KAABA_LAT, pts.last().first, 0.001)
        assertEquals(QiblaCalculator.KAABA_LON, pts.last().second, 0.001)
    }

    @Test
    fun islamicLibraryDataIsCompleteAndWellFormed() {
        assertEquals(99, IslamicLibraryData.esmaulHusna.size)
        assertEquals((1..99).toList(), IslamicLibraryData.esmaulHusna.map { it.number })
        assertTrue(IslamicLibraryData.esmaulHusna.all {
            it.arabic.isNotBlank() && it.nameTr.isNotBlank() && it.meaningTr.isNotBlank()
        })

        assertTrue(IslamicLibraryData.namazDualari.size >= 8)
        assertTrue(IslamicLibraryData.kisaSureler.size >= 12)
        assertTrue(IslamicLibraryData.morningEveningDhikrs.size >= 7)

        for (prayer in PrayerType.ADHAN_PRAYERS) {
            val steps = IslamicLibraryData.tesbihatForPrayer(prayer)
            assertTrue("Tesbihat steps missing for $prayer", steps.size >= 6)
        }

        val w1 = IslamicLibraryData.dailyWisdomFor(LocalDate.of(2026, 12, 6))
        val w2 = IslamicLibraryData.dailyWisdomFor(LocalDate.of(2026, 12, 6))
        assertEquals(w1, w2)
        assertTrue(w1.ayahText.isNotBlank() && w1.hadithText.isNotBlank() && w1.duaText.isNotBlank())
    }
}

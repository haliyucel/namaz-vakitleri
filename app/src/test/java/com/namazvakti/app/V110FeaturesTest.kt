package com.namazvakti.app

import com.namazvakti.app.data.IslamicLibraryData
import com.namazvakti.app.data.NearbyMosque
import com.namazvakti.app.data.NearbyMosquesRepository
import com.namazvakti.app.data.OsmTileMath
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.domain.NisapBasis
import com.namazvakti.app.domain.PrayerTimeCalculator
import com.namazvakti.app.domain.QiblaCalculator
import com.namazvakti.app.domain.ZekatCalculator
import com.namazvakti.app.domain.ZekatInput
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.CalculationMethod
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.model.SabahAdhanMode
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

    @Test
    fun sabahAdhanTimingWorksForKastamonuRamadanAndCustomDelay() {
        // Kastamonu on Dec 6, 2026 (outside Ramadan): Diyanet Güneş - 60 dk ≈ 06:49-06:50
        val kastamonuDec6 = PrayerTimeCalculator.calculate(
            date = LocalDate.of(2026, 12, 6),
            latitude = 41.3887,
            longitude = 33.7827,
            timezoneId = "Europe/Istanbul",
            method = CalculationMethod.DIYANET
        )
        val diyanetSettings = AppSettings(sabahAdhanMode = SabahAdhanMode.DIYANET_BEFORE_SUNRISE)
        val diyanetSabah = diyanetSettings.resolveSabahAdhanTime(kastamonuDec6)
        val gunes = kastamonuDec6.zonedDateTime(PrayerType.GUNES)
        val imsak = kastamonuDec6.zonedDateTime(PrayerType.IMSAK)
        assertEquals(gunes.minusMinutes(60), diyanetSabah)
        assertTrue("Expected positive delay after İmsak", diyanetSettings.effectiveSabahAdhanDelayMinutes(kastamonuDec6) in 20L..50L)

        // During Ramadan, Diyanet mode automatically falls back to exact İmsak (+0 dk)
        val ramadanStart = HijriCalendarConverter.findNextRamadanStart(LocalDate.of(2026, 12, 6))
        val kastamonuRamadan = PrayerTimeCalculator.calculate(
            date = ramadanStart.plusDays(3),
            latitude = 41.3887,
            longitude = 33.7827,
            timezoneId = "Europe/Istanbul",
            method = CalculationMethod.DIYANET
        )
        assertEquals(
            kastamonuRamadan.zonedDateTime(PrayerType.IMSAK),
            diyanetSettings.resolveSabahAdhanTime(kastamonuRamadan)
        )
        assertEquals(0L, diyanetSettings.effectiveSabahAdhanDelayMinutes(kastamonuRamadan))

        // Custom AFTER_IMSAK mode: +0, +33, and +90 (clamped before Güneş - 5 dk)
        val zeroSettings = AppSettings(sabahAdhanMode = SabahAdhanMode.AFTER_IMSAK, sabahAdhanDelayMinutes = 0)
        assertEquals(imsak, zeroSettings.resolveSabahAdhanTime(kastamonuDec6))

        val plus33Settings = AppSettings(sabahAdhanMode = SabahAdhanMode.AFTER_IMSAK, sabahAdhanDelayMinutes = 33)
        assertEquals(imsak.plusMinutes(33), plus33Settings.resolveSabahAdhanTime(kastamonuDec6))
        assertEquals(33L, plus33Settings.effectiveSabahAdhanDelayMinutes(kastamonuDec6))

        val clampedSettings = AppSettings(sabahAdhanMode = SabahAdhanMode.AFTER_IMSAK, sabahAdhanDelayMinutes = 120)
        assertFalse(clampedSettings.resolveSabahAdhanTime(kastamonuDec6).isAfter(gunes.minusMinutes(5)))
    }

    @Test
    fun perPrayer15MinAnd5MinWarningsToggleIndependently() {
        val base = AppSettings()
        assertTrue(base.isWarn15EnabledFor(PrayerType.GUNES))
        assertTrue(base.isWarn5EnabledFor(PrayerType.GUNES))

        // Disable 15m for GUNES only; 5m for GUNES and both for AKSAM stay on
        val s1 = base.withWarn15ForPrayer(PrayerType.GUNES, false)
        assertFalse(s1.isWarn15EnabledFor(PrayerType.GUNES))
        assertTrue(s1.isWarn5EnabledFor(PrayerType.GUNES))
        assertTrue(s1.hasAnyPreWarningFor(PrayerType.GUNES))
        assertTrue(s1.isWarn15EnabledFor(PrayerType.AKSAM))

        // Disable both 15m and 5m for IMSAK
        val s2 = s1
            .withWarn15ForPrayer(PrayerType.IMSAK, false)
            .withWarn5ForPrayer(PrayerType.IMSAK, false)
        assertFalse(s2.hasAnyPreWarningFor(PrayerType.IMSAK))
        assertTrue(s2.isWarn15EnabledFor(PrayerType.OGLE))
        assertTrue(s2.isWarn5EnabledFor(PrayerType.OGLE))

        // Master switch off disables all 15m; toggling one prayer back on re-enables master switch
        val s3 = s2.copy(warn15MinEnabled = false)
        assertFalse(s3.isWarn15EnabledFor(PrayerType.AKSAM))
        assertTrue(s3.isWarn5EnabledFor(PrayerType.AKSAM))

        val s4 = s3.withWarn15ForPrayer(PrayerType.IMSAK, true)
        assertTrue(s4.warn15MinEnabled)
        assertTrue(s4.isWarn15EnabledFor(PrayerType.IMSAK))
    }

    @Test
    fun nearbyMosquesParsingDistanceDeduplicationAndTileProjection() {
        val originLat = 41.3800
        val originLon = 33.7760

        val nominatimJson = """
            [
              {
                "place_id": "101",
                "lat": "41.37728",
                "lon": "33.77522",
                "category": "amenity",
                "type": "place_of_worship",
                "name": "Nasrullah Camii",
                "display_name": "Nasrullah Camii, Hepkebirler Mahallesi, Kastamonu",
                "address": {"neighbourhood": "Hepkebirler", "road": "Nasrullah Meydanı", "town": "Kastamonu"}
              },
              {
                "place_id": "102",
                "lat": "41.38380",
                "lon": "33.77763",
                "category": "highway",
                "type": "residential",
                "name": "Cami Sokak",
                "display_name": "Cami Sokak, Kastamonu"
              }
            ]
        """.trimIndent()

        val parsedNom = NearbyMosquesRepository.parseNominatimResponse(nominatimJson, originLat, originLon, 2000)
        assertEquals(1, parsedNom.size)
        assertEquals("Nasrullah Camii", parsedNom.first().name)
        assertTrue(parsedNom.first().address.contains("Hepkebirler"))
        assertTrue(parsedNom.first().distanceMeters in 250..400)
        assertTrue(parsedNom.first().walkingMinutes >= 3)

        val overpassJson = """
            {
              "elements": [
                {
                  "type": "way",
                  "id": 201,
                  "center": {"lat": 41.37730, "lon": 33.77520},
                  "tags": {"name": "Cami / Mescit"}
                },
                {
                  "type": "node",
                  "id": 202,
                  "lat": 41.38380,
                  "lon": 33.77763,
                  "tags": {"name": "İsmail Bey Camii", "addr:neighbourhood": "İsmailbey"}
                }
              ]
            }
        """.trimIndent()

        val parsedOsm = NearbyMosquesRepository.parseOverpassResponse(overpassJson, originLat, originLon, 2000)
        assertEquals(2, parsedOsm.size)

        val photonJson = """
            {
              "features": [
                {
                  "geometry": {"coordinates": [33.77103, 41.37988]},
                  "properties": {"osm_id": 301, "osm_key": "amenity", "osm_value": "place_of_worship", "name": "Honsalar Camii", "district": "Honsalar", "city": "Kastamonu"}
                },
                {
                  "geometry": {"coordinates": [33.77120, 41.37990]},
                  "properties": {"osm_id": 302, "osm_key": "highway", "osm_value": "residential", "name": "Cami Caddesi"}
                }
              ]
            }
        """.trimIndent()
        val parsedPhoton = NearbyMosquesRepository.parsePhotonResponse(photonJson, originLat, originLon, 2000)
        assertEquals(1, parsedPhoton.size)
        assertEquals("Honsalar Camii", parsedPhoton.first().name)

        // Merging deduplicates the overlapping 5m entry and keeps the named Nasrullah Camii
        val merged = NearbyMosquesRepository.deduplicateAndSort(parsedNom + parsedOsm + parsedPhoton, 2000)
        assertEquals(3, merged.size)
        assertEquals("Nasrullah Camii", merged[0].name)
        assertTrue(merged[0].distanceMeters <= merged[1].distanceMeters)
        assertTrue(merged[1].distanceMeters <= merged[2].distanceMeters)

        // Web Mercator round-trip precision
        val (tx, ty) = OsmTileMath.latLonToTileFractional(41.37728, 33.77522, 15)
        val (rLat, rLon) = OsmTileMath.tileFractionalToLatLon(tx, ty, 15)
        assertEquals(41.37728, rLat, 0.0001)
        assertEquals(33.77522, rLon, 0.0001)
    }
}

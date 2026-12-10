package com.namazvakti.app

import com.namazvakti.app.alarm.AutoLocationPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoLocationPolicyTest {

    @Test
    fun `does not switch when movement is under threshold`() {
        // Kastamonu center to ~10 km away
        val (shouldSwitch, distKm) = AutoLocationPolicy.shouldSwitchLocation(
            savedLat = 41.3887,
            savedLon = 33.7827,
            newLat = 41.4500,
            newLon = 33.8600,
            accuracyMeters = 500f,
            thresholdKm = 25
        )
        assertFalse(shouldSwitch)
        assertTrue(distKm < 25.0)
    }

    @Test
    fun `switches when user travels to another city beyond threshold`() {
        // Kastamonu to Ankara (~180 km)
        val (shouldSwitch, distKm) = AutoLocationPolicy.shouldSwitchLocation(
            savedLat = 41.3887,
            savedLon = 33.7827,
            newLat = 39.9334,
            newLon = 32.8597,
            accuracyMeters = 1200f,
            thresholdKm = 25
        )
        assertTrue(shouldSwitch)
        assertTrue(distKm > 150.0)
    }

    @Test
    fun `ignores overly coarse or invalid coordinates`() {
        val (tooCoarse, _) = AutoLocationPolicy.shouldSwitchLocation(
            savedLat = 41.0082,
            savedLon = 28.9784,
            newLat = 39.9334,
            newLon = 32.8597,
            accuracyMeters = 15_000f,
            thresholdKm = 25
        )
        assertFalse(tooCoarse)

        val (zeroCoords, _) = AutoLocationPolicy.shouldSwitchLocation(
            savedLat = 41.0082,
            savedLon = 28.9784,
            newLat = 0.0,
            newLon = 0.0,
            accuracyMeters = 50f,
            thresholdKm = 25
        )
        assertFalse(zeroCoords)
    }
}

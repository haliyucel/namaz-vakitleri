package com.namazvakti.app.alarm

import android.media.AudioManager
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.PrayerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CountdownTimingTest {

    @Test
    fun distinctWarningIdsPreventOneUiSoundThrottling() {
        for (prayer in PrayerType.entries) {
            assertNotEquals(
                CountdownNotificationHelper.prayerWarn15Id(prayer),
                CountdownNotificationHelper.prayerWarn5Id(prayer)
            )
        }
        assertTrue(AppSettings().fullScreenWarningEnabled)
    }

    @Test
    fun computesFifteenMinutePrayerCountdown() {
        val nowWall = 1_700_000_000_000L
        val targetWall = nowWall + 15L * 60_000L
        val nowElapsed = 500_000L

        val timing = CountdownTiming.compute(nowWall, targetWall, nowElapsed)
        assertNotNull(timing)
        assertEquals(900_000L, timing!!.remainingMillis)
        assertEquals(500_000L + 900_000L, timing.chronometerBaseElapsed)
        assertEquals(900_000L, timing.timeoutAfterMillis)
    }

    @Test
    fun computesFortyFiveMinuteKerahatCountdown() {
        val nowWall = 1_700_000_000_000L
        val targetWall = nowWall + 45L * 60_000L
        val nowElapsed = 123_456L

        val timing = CountdownTiming.compute(nowWall, targetWall, nowElapsed)
        assertNotNull(timing)
        assertEquals(2_700_000L, timing!!.remainingMillis)
        assertEquals(123_456L + 2_700_000L, timing.chronometerBaseElapsed)
        assertEquals(2_700_000L, timing.timeoutAfterMillis)
    }

    @Test
    fun rejectsExpiredOrTooShortTargetsToPreventNegativeTimers() {
        val nowWall = 1_700_000_000_000L
        val nowElapsed = 10_000L

        assertNull(CountdownTiming.compute(nowWall, nowWall - 5_000L, nowElapsed))
        assertNull(CountdownTiming.compute(nowWall, nowWall, nowElapsed))
        assertNull(CountdownTiming.compute(nowWall, nowWall + 1_000L, nowElapsed))
    }

    @Test
    fun autoSilentRestorePreservesExactPreviousVolumeLevels() {
        // Low ring/notif and muted system (0) must stay EXACTLY 3, 1, 0 — never boosted to 70%
        val planNormal = AutoSilentManager.buildRestorePlan(
            prevRingerMode = AudioManager.RINGER_MODE_NORMAL,
            prevRingVol = 3,
            prevNotifVol = 1,
            prevSysVol = 0,
            restoreAlwaysLoud = true
        )
        assertEquals(AudioManager.RINGER_MODE_NORMAL, planNormal.targetRingerMode)
        assertEquals(3, planNormal.ringVolume)
        assertEquals(1, planNormal.notifVolume)
        assertEquals(0, planNormal.sysVolume)

        // Prior vibrate with restoreAlwaysLoud=true switches to NORMAL without overriding volume levels
        val planFromVibrate = AutoSilentManager.buildRestorePlan(
            prevRingerMode = AudioManager.RINGER_MODE_VIBRATE,
            prevRingVol = -1,
            prevNotifVol = -1,
            prevSysVol = -1,
            restoreAlwaysLoud = true
        )
        assertEquals(AudioManager.RINGER_MODE_NORMAL, planFromVibrate.targetRingerMode)
        assertNull(planFromVibrate.ringVolume)
        assertNull(planFromVibrate.notifVolume)
        assertNull(planFromVibrate.sysVolume)

        // Prior vibrate with restoreAlwaysLoud=false returns to VIBRATE untouched
        val planKeepVibrate = AutoSilentManager.buildRestorePlan(
            prevRingerMode = AudioManager.RINGER_MODE_VIBRATE,
            prevRingVol = 0,
            prevNotifVol = 0,
            prevSysVol = 0,
            restoreAlwaysLoud = false
        )
        assertEquals(AudioManager.RINGER_MODE_VIBRATE, planKeepVibrate.targetRingerMode)
        assertNull(planKeepVibrate.ringVolume)
    }

    @Test
    fun statusBarCountdownStagesAndTickSchedulingAreExact() {
        assertEquals(StatusBarCountdownIcon.COLOR_CALM_EMERALD, StatusBarCountdownIcon.stageColor(61))
        assertEquals(StatusBarCountdownIcon.COLOR_GREEN, StatusBarCountdownIcon.stageColor(60))
        assertEquals(StatusBarCountdownIcon.COLOR_GREEN, StatusBarCountdownIcon.stageColor(31))
        assertEquals(StatusBarCountdownIcon.COLOR_GOLD, StatusBarCountdownIcon.stageColor(30))
        assertEquals(StatusBarCountdownIcon.COLOR_GOLD, StatusBarCountdownIcon.stageColor(16))
        assertEquals(StatusBarCountdownIcon.COLOR_ORANGE, StatusBarCountdownIcon.stageColor(15))
        assertEquals(StatusBarCountdownIcon.COLOR_ORANGE, StatusBarCountdownIcon.stageColor(6))
        assertEquals(StatusBarCountdownIcon.COLOR_RED, StatusBarCountdownIcon.stageColor(5))
        assertEquals(StatusBarCountdownIcon.COLOR_RED, StatusBarCountdownIcon.stageColor(1))

        val target = 1_800_000_000_000L
        // 90 minutes left -> 1 single wakeup scheduled when the countdown reads 60:59
        val (min90, tick90) = StatusBarCountdownIcon.computeMinuteAndNextTick(target - 90L * 60_000L, target)
        assertEquals(90, min90)
        assertEquals(target - 61L * 60_000L + 500L, tick90)

        // 59m 59.5s left -> displays 59 (same as live 59:59), next tick at 58:59
        val (min59, tick59) = StatusBarCountdownIcon.computeMinuteAndNextTick(target - 60L * 60_000L + 500L, target)
        assertEquals(59, min59)
        assertEquals(target - 59L * 60_000L + 500L, tick59)

        // Live countdown 31:29 -> crescent must also show 31 (not 32)
        val (min31, tick31) = StatusBarCountdownIcon.computeMinuteAndNextTick(target - (31L * 60_000L + 29_000L), target)
        assertEquals(31, min31)
        assertEquals(target - 31L * 60_000L + 500L, tick31)

        // 45s left -> displays 1, no further tick (prayer arrival handles 00:00)
        val (min1, tick1) = StatusBarCountdownIcon.computeMinuteAndNextTick(target - 45_000L, target)
        assertEquals(1, min1)
        assertNull(tick1)
    }
}

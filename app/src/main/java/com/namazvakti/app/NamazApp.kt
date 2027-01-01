package com.namazvakti.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.namazvakti.app.alarm.AutoLocationManager
import com.namazvakti.app.alarm.AutoSilentManager
import com.namazvakti.app.alarm.NotificationChannels
import com.namazvakti.app.alarm.OngoingPrayerNotificationHelper
import com.namazvakti.app.alarm.PrayerAlarmScheduler
import com.namazvakti.app.data.KazaRepository
import com.namazvakti.app.data.LocationRepository
import com.namazvakti.app.data.NearbyMosquesRepository
import com.namazvakti.app.data.PrayerTimesRepository
import com.namazvakti.app.data.SettingsRepository
import com.namazvakti.app.service.PrayerBarService
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider

class NamazApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var locationRepository: LocationRepository
        private set
    lateinit var prayerTimesRepository: PrayerTimesRepository
        private set
    lateinit var kazaRepository: KazaRepository
        private set
    lateinit var nearbyMosquesRepository: NearbyMosquesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.createAll(this)
        settingsRepository = SettingsRepository(this)
        locationRepository = LocationRepository(this)
        prayerTimesRepository = PrayerTimesRepository(this)
        kazaRepository = KazaRepository(this)
        nearbyMosquesRepository = NearbyMosquesRepository(this)

        AutoSilentManager.syncState(this)
        val currentSettings = settingsRepository.current()
        if (PrayerAlarmScheduler.needsColdStartReschedule(this, currentSettings)) {
            PrayerAlarmScheduler.rescheduleAll(
                context = this,
                settings = currentSettings,
                prayerTimesRepository = prayerTimesRepository
            )
        }
        PrayerWidgetProvider.updateAll(this)
        PrayerTimelineWidgetProvider.updateAll(this)
        OngoingPrayerNotificationHelper.update(this)
        AutoLocationManager.syncPassiveListener(this)
        registerLiveRefreshReceiver()
    }

    /**
     * Keeps home-screen widgets fresh on screen-on / unlock / TIME_TICK, and acts as a backup
     * for the persistent prayer bar if PrayerBarService is not currently running.
     */
    private fun registerLiveRefreshReceiver() {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val barOn = settingsRepository.current().persistentPrayerBarEnabled
                runCatching {
                    if (barOn && !PrayerBarService.isRunning) {
                        OngoingPrayerNotificationHelper.update(context)
                    }
                    PrayerTimelineWidgetProvider.updateAll(context)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_TIME_TICK)
        }
        runCatching {
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }
}

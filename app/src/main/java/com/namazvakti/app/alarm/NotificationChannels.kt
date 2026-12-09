package com.namazvakti.app.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri

object NotificationChannels {
    private const val LEGACY_CHANNEL_WARNINGS_V1 = "prayer_warnings"
    private const val LEGACY_CHANNEL_WARNINGS_V2 = "prayer_warnings_v2"
    const val CHANNEL_WARNINGS = "prayer_warnings_v3"
    const val CHANNEL_ADHAN = "adhan_playback"
    const val CHANNEL_AUTO_SILENT = "auto_silent_status"
    private const val LEGACY_CHANNEL_ONGOING_V1 = "ongoing_prayer_bar"
    const val CHANNEL_ONGOING_TIMES = "ongoing_prayer_bar_v2"
    const val CHANNEL_LIVE_UPDATES = "live_prayer_updates"

    /**
     * Always use resource NAME (never integer R.raw.* ID) so cached Android NotificationChannel
     * sound URIs never break across APK upgrades when resource IDs shift.
     */
    fun warningSoundUri(context: Context): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/uyari_tonu")

    fun createAll(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        // Delete older channels so upgraded installs immediately pick up stable sound URI + vibration
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_WARNINGS_V1) }
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_WARNINGS_V2) }
        runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_ONGOING_V1) }

        val warningSound = warningSoundUri(context)
        val warningAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val warnings = NotificationChannel(
            CHANNEL_WARNINGS,
            "Ezan ve Kerahat Uyarıları",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "15 dk / 5 dk ezan uyarıları, Cuma hatırlatıcısı, kerahat vakti ve tam ekran geri sayım"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 350, 160, 350, 160, 450)
            enableLights(true)
            setSound(warningSound, warningAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val adhan = NotificationChannel(
            CHANNEL_ADHAN,
            "Vakit Ezanı Okuma",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Vakit girdiğinde okunan ezan ve durdurma kontrolü"
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val silent = NotificationChannel(
            CHANNEL_AUTO_SILENT,
            "Otomatik Sessiz Mod Durumu",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Namaz vaktinde sessize alma durumu"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val ongoingBar = NotificationChannel(
            CHANNEL_ONGOING_TIMES,
            "Bildirim Çubuğu Vakit Kartı",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Bildirim ekranında canlı geri sayım, Hicri tarih ve günün namaz vakitleri"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val liveUpdates = NotificationChannel(
            CHANNEL_LIVE_UPDATES,
            "Canlı Vakit Sayacı (Now Bar / Üst Hap)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Android 16+ ve Samsung Now Bar için canlı geri sayım ve renkli ilerleme çubuğu"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        nm.createNotificationChannels(listOf(warnings, adhan, silent, ongoingBar, liveUpdates))
    }
}

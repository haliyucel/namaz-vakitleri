package com.namazvakti.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.namazvakti.app.BuildConfig
import com.namazvakti.app.alarm.LiveUpdateNowBarHelper
import com.namazvakti.app.alarm.StatusBarCountdownIcon
import com.namazvakti.app.data.ReleaseNotesData
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.CalculationMethod
import com.namazvakti.app.model.NotificationBarTheme
import com.namazvakti.app.model.PrayerBarStyle
import com.namazvakti.app.model.PrayerDay
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.model.SabahAdhanMode
import com.namazvakti.app.ui.theme.AmberWarn
import androidx.compose.ui.graphics.Color
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private sealed interface SilentEditTarget {
    data class Prayer(val prayer: PrayerType) : SilentEditTarget
    data object Friday : SilentEditTarget
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    todayPrayers: PrayerDay,
    hasDndPermission: Boolean,
    hasFullScreenPermission: Boolean,
    hasOverlayPermission: Boolean,
    hasPromotedNotifPermission: Boolean,
    hasLocationPermission: Boolean,
    hasBackgroundLocationPermission: Boolean,
    hasBatteryExemption: Boolean,
    onRequestBatteryExemption: () -> Unit,
    activeColorPreviewMinutes: Int?,
    currentlyPlayingAdhan: PrayerType?,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onPreviewAdhan: (PrayerType) -> Unit,
    onStopAdhan: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenPromotedNotifSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestBackgroundLocationPermission: () -> Unit,
    onPreviewColorStage: (Int?) -> Unit,
    onTestWarningNotification: () -> Unit,
    onTestKerahatNotification: () -> Unit,
    onTestAutoSilent15Sec: () -> Unit,
    onAddHomeWidget: () -> Unit,
    onAddTimelineWidget: () -> Unit
) {
    val context = LocalContext.current
    var editingSilentTarget by remember { mutableStateOf<SilentEditTarget?>(null) }
    var showSabahDelayPicker by remember { mutableStateOf(false) }
    var showReleaseNotesDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val todayImsakStr = todayPrayers.zonedDateTime(PrayerType.IMSAK).toLocalTime().format(timeFmt)
    val todayGunesStr = todayPrayers.zonedDateTime(PrayerType.GUNES).toLocalTime().format(timeFmt)
    val resolvedSabahZdt = remember(todayPrayers, settings.sabahAdhanMode, settings.sabahAdhanDelayMinutes) {
        settings.resolveSabahAdhanTime(todayPrayers)
    }
    val resolvedSabahStr = resolvedSabahZdt.toLocalTime().format(timeFmt)
    val effectiveSabahDelay = remember(todayPrayers, settings.sabahAdhanMode, settings.sabahAdhanDelayMinutes) {
        settings.effectiveSabahAdhanDelayMinutes(todayPrayers)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Pre-Adhan Warnings (15 min & 5 min)
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.NotificationsActive,
                title = "Ezan Öncesi Uyarılar"
            ) {
                SwitchRow(
                    title = "15 dakika önce 1. uyarı",
                    subtitle = "Ezan vaktine 15 dk kala uyarır ve bildirimde vakte kadar geri sayar",
                    checked = settings.warn15MinEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { s ->
                            val nextSet = if (enabled && s.warn15EnabledPrayers.isEmpty()) {
                                PrayerType.entries.toSet()
                            } else s.warn15EnabledPrayers
                            s.copy(
                                warn15MinEnabled = enabled,
                                warn15EnabledPrayers = nextSet,
                                alertEnabledPrayers = (if (enabled) nextSet else emptySet()) +
                                    (if (s.warn5MinEnabled) s.warn5EnabledPrayers else emptySet())
                            )
                        }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "5 dakika önce 2. uyarı",
                    subtitle = "Ezan vaktine 5 dk kala son uyarıyı verir ve bildirimde geri sayar",
                    checked = settings.warn5MinEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { s ->
                            val nextSet = if (enabled && s.warn5EnabledPrayers.isEmpty()) {
                                PrayerType.entries.toSet()
                            } else s.warn5EnabledPrayers
                            s.copy(
                                warn5MinEnabled = enabled,
                                warn5EnabledPrayers = nextSet,
                                alertEnabledPrayers = (if (s.warn15MinEnabled) s.warn15EnabledPrayers else emptySet()) +
                                    (if (enabled) nextSet else emptySet())
                            )
                        }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "Tam ekran uyarı (15 dk / 5 dk)",
                    subtitle = "Ekran kapalı/kilitliyken tam ekran canlı sayaç açar; ekran açıkken üst bildirim + Tam Ekran butonu gösterir",
                    checked = settings.fullScreenWarningEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(fullScreenWarningEnabled = enabled) }
                    }
                )
                if (settings.fullScreenWarningEnabled && !hasFullScreenPermission) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarn,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Kilit ekranında tam ekran açılması için tam ekran bildirim izni verin",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FilledTonalButton(onClick = onOpenFullScreenSettings) {
                            Text("İzin Ver")
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "Kerahat vakti girdiğinde uyar",
                    subtitle = "Sabah, Öğle ve Akşam kerahat vakti başladığında uyarır ve çıkana kadar geri sayar",
                    checked = settings.kerahatAlertEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(kerahatAlertEnabled = enabled) }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "Cuma namazı hatırlatıcısı",
                    subtitle = "Cuma günleri öğle vaktinden ${settings.fridayReminderMinutesBefore} dk önce hatırlatır",
                    checked = settings.fridayReminderEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(fridayReminderEnabled = enabled) }
                    }
                )
                if (settings.fridayReminderEnabled) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(30, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = settings.fridayReminderMinutesBefore == mins,
                                onClick = {
                                    onUpdateSettings { it.copy(fridayReminderMinutesBefore = mins) }
                                },
                                label = { Text("$mins dk önce") }
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "Sahur uyanma alarmı",
                    subtitle = "İmsak vaktinden ${settings.sahurMinutesBefore} dk önce tam ekran alarm ve bildirimle uyandırır",
                    checked = settings.sahurAlarmEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(sahurAlarmEnabled = enabled) }
                    }
                )
                if (settings.sahurAlarmEnabled) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(30, 45, 60, 75, 90).forEach { mins ->
                            FilterChip(
                                selected = settings.sahurMinutesBefore == mins,
                                onClick = {
                                    onUpdateSettings { it.copy(sahurMinutesBefore = mins) }
                                },
                                label = { Text("$mins dk önce") }
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                SwitchRow(
                    title = "Kandil ve mübarek gün hatırlatıcısı",
                    subtitle = "Diyanet takvimindeki kandil ve mübarek günlerden 1 gün önce akşam 20:00'de uyarır",
                    checked = settings.kandilReminderEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(kandilReminderEnabled = enabled) }
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vakitlere göre 15 dk / 5 dk uyarıları",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Her vakit için 15 dk ve 5 dk uyarısını ayrı ayrı açıp kapatabilirsiniz",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = {
                            val allEnabled = PrayerType.entries.all {
                                settings.isWarn15EnabledFor(it) && settings.isWarn5EnabledFor(it)
                            }
                            onUpdateSettings { s ->
                                if (allEnabled) {
                                    s.copy(
                                        warn15MinEnabled = false,
                                        warn5MinEnabled = false,
                                        warn15EnabledPrayers = emptySet(),
                                        warn5EnabledPrayers = emptySet(),
                                        alertEnabledPrayers = emptySet()
                                    )
                                } else {
                                    val all = PrayerType.entries.toSet()
                                    s.copy(
                                        warn15MinEnabled = true,
                                        warn5MinEnabled = true,
                                        warn15EnabledPrayers = all,
                                        warn5EnabledPrayers = all,
                                        alertEnabledPrayers = all
                                    )
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        val allEnabled = PrayerType.entries.all {
                            settings.isWarn15EnabledFor(it) && settings.isWarn5EnabledFor(it)
                        }
                        Text(
                            text = if (allEnabled) "Tümünü Kapat" else "Tümünü Aç",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                PrayerType.entries.forEachIndexed { idx, prayer ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                    val warn15On = settings.isWarn15EnabledFor(prayer)
                    val warn5On = settings.isWarn5EnabledFor(prayer)
                    val label = if (prayer == PrayerType.IMSAK) "Sabah (İmsak)" else prayer.displayName
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (warn15On || warn5On) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (prayer == PrayerType.IMSAK && effectiveSabahDelay > 0L) {
                                Text(
                                    text = "Sabah Ezanı ($resolvedSabahStr) öncesi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = warn15On,
                                onClick = {
                                    onUpdateSettings { it.withWarn15ForPrayer(prayer, !warn15On) }
                                },
                                label = { Text("15 dk", style = MaterialTheme.typography.labelMedium) }
                            )
                            FilterChip(
                                selected = warn5On,
                                onClick = {
                                    onUpdateSettings { it.withWarn5ForPrayer(prayer, !warn5On) }
                                },
                                label = { Text("5 dk", style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestWarningNotification,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ezan Uyarısı Test", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onTestKerahatNotification,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Kerahat Test", maxLines = 1)
                    }
                }
            }
        }

        // 1.5 Sabah Ezanı Timing (İmsak + dk OR Diyanet Güneş - 60 dk)
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Schedule,
                title = "Sabah Ezanı Zamanlaması"
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (effectiveSabahDelay > 0L) {
                                "Bugün (${settings.location.displayTitle}): Sabah Ezanı $resolvedSabahStr (+$effectiveSabahDelay dk)"
                            } else {
                                "Bugün (${settings.location.displayTitle}): İmsak ile aynı saatte ($todayImsakStr)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "İmsak: $todayImsakStr • Güneş: $todayGunesStr",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = settings.sabahAdhanMode == SabahAdhanMode.AFTER_IMSAK,
                        onClick = {
                            onUpdateSettings { it.copy(sabahAdhanMode = SabahAdhanMode.AFTER_IMSAK) }
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {},
                        label = { Text("İmsak'tan +dk", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    SegmentedButton(
                        selected = settings.sabahAdhanMode == SabahAdhanMode.DIYANET_BEFORE_SUNRISE,
                        onClick = {
                            onUpdateSettings { it.copy(sabahAdhanMode = SabahAdhanMode.DIYANET_BEFORE_SUNRISE) }
                        },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {},
                        label = { Text("Güneş'ten 1 sa önce", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (settings.sabahAdhanMode == SabahAdhanMode.AFTER_IMSAK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "İmsak'tan kaç dakika sonra",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Süreye dokunarak 1 dakikalık ince ayar yapabilirsiniz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(
                                onClick = {
                                    onUpdateSettings { s ->
                                        s.copy(
                                            sabahAdhanDelayMinutes = (s.sabahAdhanDelayMinutes - 5)
                                                .coerceIn(
                                                    AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                                                    AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES
                                                )
                                        )
                                    }
                                },
                                enabled = settings.sabahAdhanDelayMinutes > AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "5 dk azalt", modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showSabahDelayPicker = true }
                            ) {
                                Text(
                                    text = if (settings.sabahAdhanDelayMinutes == 0) "0 dk" else "+${settings.sabahAdhanDelayMinutes} dk",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            FilledTonalIconButton(
                                onClick = {
                                    onUpdateSettings { s ->
                                        s.copy(
                                            sabahAdhanDelayMinutes = (s.sabahAdhanDelayMinutes + 5)
                                                .coerceIn(
                                                    AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                                                    AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES
                                                )
                                        )
                                    }
                                },
                                enabled = settings.sabahAdhanDelayMinutes < AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "5 dk artır", modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 20, 30, 35, 40, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = settings.sabahAdhanDelayMinutes == mins,
                                onClick = {
                                    onUpdateSettings { it.copy(sabahAdhanDelayMinutes = mins) }
                                },
                                label = { Text(if (mins == 0) "0 dk (İmsak)" else "+$mins dk") }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Türkiye Diyanet cami usulü: Ramazan dışında sabah ezanı Güneş'ten 60 dk önce, Ramazan'da ise İmsak vaktinde okunur. Sabah ezanı, sabah 15/5 dk uyarıları ve sabah sessiz modu bu saate göre otomatik çalışır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2. Optional Adhan Recitation (Per Vakit Makam + Preview)
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.VolumeUp,
                title = "Vaktin Ezanını Okuma (İsteğe Bağlı)"
            ) {
                SwitchRow(
                    title = "Vakit girdiğinde ezan oku",
                    subtitle = "Her vakit kendi Türk makamında ezan okur (çevrimdışı çalışır)",
                    checked = settings.adhanEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(adhanEnabled = enabled) }
                    }
                )
                if (settings.adhanEnabled) {
                    Spacer(Modifier.height(6.dp))
                    PrayerType.ADHAN_PRAYERS.forEach { prayer ->
                        val enabled = prayer in settings.adhanEnabledPrayers
                        val isPlaying = currentlyPlayingAdhan == prayer
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prayer.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = prayer.makamName ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isPlaying) onStopAdhan() else onPreviewAdhan(prayer)
                                }
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Durdur" else "Dinle",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { on ->
                                    onUpdateSettings { s ->
                                        val next = s.adhanEnabledPrayers.toMutableSet()
                                        if (on) next.add(prayer) else next.remove(prayer)
                                        s.copy(adhanEnabledPrayers = next)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Auto-Silent & Auto-Restore Sound Mode (Silent Mode only, NOT Do Not Disturb)
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.VolumeOff,
                title = "Otomatik Sessiz Mod"
            ) {
                SwitchRow(
                    title = "Namaz vaktinde telefonu sessize al",
                    subtitle = "Rahatsız Etme modunu açmadan telefonu doğrudan sessize alır, süre bitince sesliye döndürür",
                    checked = settings.autoSilentEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoSilentEnabled = enabled) }
                    }
                )

                Spacer(Modifier.height(8.dp))
                // Silent mode permission status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (hasDndPermission) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (hasDndPermission) MaterialTheme.colorScheme.primary else AmberWarn,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hasDndPermission) "Tam sessiz mod izni verildi (Rahatsız Etme açılmaz)"
                            else "Tam sessiz (titreşimsiz) mod için ses kontrol izni verin",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (!hasDndPermission) {
                        FilledTonalButton(onClick = onOpenDndSettings) {
                            Text("İzin Ver")
                        }
                    }
                }

                if (settings.autoSilentEnabled) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // Per-Prayer Silent Duration Header + Recommended Reset
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vakitlere göre sessiz süreleri",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Süreye dokunarak ince ayar yapabilirsiniz",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        autoSilentDurationsByPrayer = AppSettings.DEFAULT_SILENT_DURATIONS,
                                        fridaySilentDurationMinutes = AppSettings.DEFAULT_FRIDAY_SILENT_MINUTES
                                    )
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Önerilen", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    PrayerType.ADHAN_PRAYERS.forEachIndexed { idx, prayer ->
                        val enabled = prayer in settings.autoSilentPrayers
                        val mins = settings.silentDurationFor(prayer)
                        val label = if (prayer == PrayerType.IMSAK) "Sabah (İmsak)" else prayer.displayName

                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                        PrayerSilentDurationRow(
                            title = label,
                            subtitle = if (enabled) null else "Sessize alma kapalı",
                            minutes = mins,
                            enabled = enabled,
                            showToggle = true,
                            onToggle = { on ->
                                onUpdateSettings { s ->
                                    val next = s.autoSilentPrayers.toMutableSet()
                                    if (on) next.add(prayer) else next.remove(prayer)
                                    s.copy(autoSilentPrayers = next)
                                }
                            },
                            onStepMinutes = { delta ->
                                onUpdateSettings { s ->
                                    s.withPrayerSilentDuration(prayer, s.silentDurationFor(prayer) + delta)
                                }
                            },
                            onOpenDialog = { editingSilentTarget = SilentEditTarget.Prayer(prayer) }
                        )
                    }

                    // Dedicated Cuma (Friday Öğle) silent duration row when Öğle auto-silent is active
                    if (PrayerType.OGLE in settings.autoSilentPrayers) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        PrayerSilentDurationRow(
                            title = "Cuma (Öğle)",
                            subtitle = "Cuma günleri öğle yerine uygulanır",
                            minutes = settings.fridaySilentDurationMinutes,
                            enabled = true,
                            showToggle = false,
                            onToggle = {},
                            onStepMinutes = { delta ->
                                onUpdateSettings { s ->
                                    s.copy(
                                        fridaySilentDurationMinutes = (s.fridaySilentDurationMinutes + delta)
                                            .coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
                                    )
                                }
                            },
                            onOpenDialog = { editingSilentTarget = SilentEditTarget.Friday }
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SwitchRow(
                        title = "Süre bitince her zaman sesli moda al",
                        subtitle = "Açıkken telefonu normal sesliye çevirir; kapalıyken namaz öncesi moda döner",
                        checked = settings.restoreAlwaysLoud,
                        onCheckedChange = { on ->
                            onUpdateSettings { it.copy(restoreAlwaysLoud = on) }
                        }
                    )

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onTestAutoSilent15Sec,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("15 Saniye Sessiz Modu Test Et")
                    }
                }
            }
        }

        // 4. Calculation Method
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Calculate,
                title = "Hesaplama Yöntemi"
            ) {
                CalculationMethod.entries.forEach { method ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdateSettings { it.copy(calculationMethod = method) }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.calculationMethod == method,
                            onClick = {
                                onUpdateSettings { it.copy(calculationMethod = method) }
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = method.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = method.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 4.5 Hybrid Ultra-Low-Battery Automatic Location Updater
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.MyLocation,
                title = "Otomatik Konum Güncelleme"
            ) {
                SwitchRow(
                    title = "Şehir değişince konumu otomatik güncelle",
                    subtitle = "Uygulama açılınca ve saat dilimi değişince GPS açmadan son konuma bakar (~%0 pil)",
                    checked = settings.autoLocationUpdateEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(autoLocationUpdateEnabled = enabled) }
                        if (enabled && !hasLocationPermission) {
                            onRequestLocationPermission()
                        }
                    }
                )
                if (settings.autoLocationUpdateEnabled) {
                    if (!hasLocationPermission) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = AmberWarn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Şehir değişimini algılamak için konum izni verin",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            FilledTonalButton(onClick = onRequestLocationPermission) {
                                Text("İzin Ver")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Otomatik güncelleme mesafe eşiği (${settings.autoLocationThresholdKm} km):",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15, 25, 50, 100).forEach { km ->
                            FilterChip(
                                selected = settings.autoLocationThresholdKm == km,
                                onClick = {
                                    onUpdateSettings { it.copy(autoLocationThresholdKm = km) }
                                },
                                label = { Text(if (km == 25) "25 km (Önerilen)" else "$km km") }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    SwitchRow(
                        title = "Uygulama kapalıyken de arka planda güncelle",
                        subtitle = "Pasif konum dinler (GPS uyandırmaz, günde <%0,1 pil). 'Her zaman izin ver' gerekir.",
                        checked = settings.backgroundAutoLocationEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(backgroundAutoLocationEnabled = enabled) }
                            if (enabled && !hasBackgroundLocationPermission) {
                                onRequestBackgroundLocationPermission()
                            }
                        }
                    )
                    if (settings.backgroundAutoLocationEnabled) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (hasBackgroundLocationPermission) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (hasBackgroundLocationPermission) MaterialTheme.colorScheme.primary else AmberWarn,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (hasBackgroundLocationPermission)
                                        "Arka plan pasif konum dinleyicisi aktif (GPS açmadan çalışır)"
                                    else
                                        "Arka planda şehir değişimi için 'Her zaman izin ver' seçeneğini açın",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (!hasBackgroundLocationPermission) {
                                FilledTonalButton(onClick = onRequestBackgroundLocationPermission) {
                                    Text("İzin Aç")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Premium Notification Card, Samsung Now Bar, Floating Colored Pill & Widgets
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Widgets,
                title = "Bildirim Kartı, Now Bar ve Widget'lar"
            ) {
                // 5.1 Unified Single Persistent Prayer Bar (NEVER duplicates!)
                SwitchRow(
                    title = "Bildirim çubuğu vakit kartı",
                    subtitle = "Temizle korumalı tek bildirim ve üst çubukta tek hilal geri sayım simgesi",
                    checked = settings.persistentPrayerBarEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(persistentPrayerBarEnabled = enabled) }
                    }
                )
                if (settings.persistentPrayerBarEnabled) {
                    if (LiveUpdateNowBarHelper.isSupportedOnDevice()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Bildirim stili (her zaman tek bildirim görünür):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            PrayerBarStyle.entries.forEachIndexed { idx, style ->
                                SegmentedButton(
                                    selected = settings.prayerBarStyle == style,
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                prayerBarStyle = style,
                                                liveUpdateChipEnabled = (style == PrayerBarStyle.NOW_BAR_LIVE)
                                            )
                                        }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(idx, PrayerBarStyle.entries.size),
                                    icon = {},
                                    label = { Text(style.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }

                    if (settings.prayerBarStyle == PrayerBarStyle.PREMIUM_CARD || !LiveUpdateNowBarHelper.isSupportedOnDevice()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "7 Vakit Kartı teması:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            NotificationBarTheme.entries.forEachIndexed { idx, theme ->
                                SegmentedButton(
                                    selected = settings.notificationBarTheme == theme,
                                    onClick = {
                                        onUpdateSettings { it.copy(notificationBarTheme = theme) }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(idx, NotificationBarTheme.entries.size),
                                    icon = {},
                                    label = { Text(theme.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    } else if (!hasPromotedNotifPermission) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Samsung Now Bar / üst çubuk hapı için 'Canlı güncellemeler' iznini açın",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            FilledTonalButton(onClick = onOpenPromotedNotifSettings) {
                                Text("İzin Aç")
                            }
                        }
                    }
                }

                // 5.3 Floating Real-Color Crescent Countdown Pill
                if (settings.persistentPrayerBarEnabled && !hasBatteryExemption) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarn,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Pil kısıtlaması açık: ekran kapalıyken hilaldeki dakika gecikebilir. Kısıtlamayı kaldırın.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FilledTonalButton(onClick = onRequestBatteryExemption) {
                            Text("Kaldır")
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SwitchRow(
                    title = "Ekran üstü gerçek renkli yüzen hilal rozeti",
                    subtitle = "Üst köşede sürüklenebilir, Yeşil → Altın → Turuncu → Kırmızı renk değiştiren mini kapsül",
                    checked = settings.floatingBadgeEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasOverlayPermission) {
                            onUpdateSettings { it.copy(floatingBadgeEnabled = true) }
                            onOpenOverlaySettings()
                        } else {
                            onUpdateSettings { it.copy(floatingBadgeEnabled = enabled) }
                        }
                    }
                )
                if (settings.floatingBadgeEnabled && !hasOverlayPermission) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarn,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Yüzen renkli hilal rozeti için 'Diğer uygulamaların üzerinde göster' izni verin",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        FilledTonalButton(onClick = onOpenOverlaySettings) {
                            Text("İzin Ver")
                        }
                    }
                }
                if (settings.floatingBadgeEnabled) {
                    SwitchRow(
                        title = "Yüzen rozeti yalnızca son 60 dk göster",
                        subtitle = "Kapalıyken her zaman görünür; açıkken namaza 60 dk kala otomatik belirir",
                        checked = settings.floatingBadgeOnlyLast60Min,
                        onCheckedChange = { only60 ->
                            onUpdateSettings { it.copy(floatingBadgeOnlyLast60Min = only60) }
                        }
                    )
                }

                // 5.4 Instant 4-Color Urgency Preview Test
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Anında 4 Renk Geçişi Testi (Bildirim, Now Bar ve Yüzen Rozet)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Namaz vaktini beklemeden 60→30→15→5 dk renklerini canlı test edin:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val stages = listOf(
                        45 to ("45 dk Yeşil" to Color(StatusBarCountdownIcon.COLOR_GREEN)),
                        22 to ("22 dk Altın" to Color(StatusBarCountdownIcon.COLOR_GOLD)),
                        10 to ("10 dk Turuncu" to Color(StatusBarCountdownIcon.COLOR_ORANGE)),
                        3 to ("3 dk Kırmızı" to Color(StatusBarCountdownIcon.COLOR_RED))
                    )
                    stages.forEach { (mins, pair) ->
                        val (label, dotColor) = pair
                        FilterChip(
                            selected = activeColorPreviewMinutes == mins,
                            onClick = { onPreviewColorStage(mins) },
                            leadingIcon = {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = dotColor,
                                    modifier = Modifier.size(10.dp)
                                ) {}
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                    if (activeColorPreviewMinutes != null) {
                        FilterChip(
                            selected = false,
                            onClick = { onPreviewColorStage(null) },
                            label = { Text("Canlıya Dön", style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                // 5.5 Home Screen & Lock Screen Widgets
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(
                    text = "Ana Ekran ve Kilit Ekranı Widget'ları",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAddHomeWidget,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("6 Vakit Widget", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onAddTimelineWidget,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text("Zaman Çizelgesi", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // 6. Sürüm Notları & Öneri / İstek Gönderme
        item {
            val latestEntry = ReleaseNotesData.entries.first()
            SettingsSectionCard(
                icon = Icons.Rounded.NewReleases,
                title = "Sürüm Notları ve İstek Gönder"
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mevcut Sürüm: v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Yapımcı: ${ReleaseNotesData.DEVELOPER_NAME} • ${latestEntry.date}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${latestEntry.version} — ${latestEntry.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                latestEntry.changes.forEach { bullet ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "• ",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showReleaseNotesDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tüm Sürümler", maxLines = 1)
                    }
                    Button(
                        onClick = { showFeedbackDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("İstek Gönder", maxLines = 1)
                    }
                }
            }
        }
    }

    val activeEdit = editingSilentTarget
    if (activeEdit != null) {
        val title = when (activeEdit) {
            is SilentEditTarget.Prayer -> {
                val pName = if (activeEdit.prayer == PrayerType.IMSAK) "Sabah (İmsak)" else activeEdit.prayer.displayName
                "$pName Sessiz Süresi"
            }
            SilentEditTarget.Friday -> "Cuma Namazı Sessiz Süresi"
        }
        val initialMinutes = when (activeEdit) {
            is SilentEditTarget.Prayer -> settings.silentDurationFor(activeEdit.prayer)
            SilentEditTarget.Friday -> settings.fridaySilentDurationMinutes
        }
        val presets = when (activeEdit) {
            SilentEditTarget.Friday -> listOf(30, 40, 45, 50, 60, 75, 90)
            is SilentEditTarget.Prayer -> listOf(10, 15, 20, 25, 30, 45, 60, 90)
        }
        val note = when (activeEdit) {
            SilentEditTarget.Friday -> "Cuma günleri Öğle vakti yerine otomatik uygulanır."
            is SilentEditTarget.Prayer -> if (activeEdit.prayer == PrayerType.YATSI) {
                "Teravih veya özel geceler için 180 dk'ya kadar ayarlayabilirsiniz."
            } else {
                "Vakit girdiğinde telefon bu süre boyunca sessizde kalır."
            }
        }
        SilentDurationPickerDialog(
            title = title,
            note = note,
            initialMinutes = initialMinutes,
            presets = presets,
            onDismiss = { editingSilentTarget = null },
            onConfirm = { chosenMinutes ->
                onUpdateSettings { s ->
                    when (activeEdit) {
                        is SilentEditTarget.Prayer -> s.withPrayerSilentDuration(activeEdit.prayer, chosenMinutes)
                        SilentEditTarget.Friday -> s.copy(
                            fridaySilentDurationMinutes = chosenMinutes.coerceIn(
                                AppSettings.MIN_SILENT_MINUTES,
                                AppSettings.MAX_SILENT_MINUTES
                            )
                        )
                    }
                }
                editingSilentTarget = null
            }
        )
    }

    if (showSabahDelayPicker) {
        SabahDelayPickerDialog(
            initialMinutes = settings.sabahAdhanDelayMinutes,
            todayImsakText = todayImsakStr,
            onDismiss = { showSabahDelayPicker = false },
            onConfirm = { chosenMinutes ->
                onUpdateSettings {
                    it.copy(
                        sabahAdhanMode = SabahAdhanMode.AFTER_IMSAK,
                        sabahAdhanDelayMinutes = chosenMinutes.coerceIn(
                            AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                            AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES
                        )
                    )
                }
                showSabahDelayPicker = false
            }
        )
    }

    if (showReleaseNotesDialog) {
        ReleaseNotesHistoryDialog(
            onDismiss = { showReleaseNotesDialog = false },
            onOpenFeedback = {
                showReleaseNotesDialog = false
                showFeedbackDialog = true
            }
        )
    }

    if (showFeedbackDialog) {
        FeedbackRequestDialog(
            locationTitle = settings.location.displayTitle,
            onDismiss = { showFeedbackDialog = false },
            onSend = { category, senderName, message ->
                showFeedbackDialog = false
                sendFeedbackEmail(
                    context = context,
                    category = category,
                    senderName = senderName,
                    message = message,
                    locationTitle = settings.location.displayTitle
                )
            }
        )
    }
}

@Composable
private fun ReleaseNotesHistoryDialog(
    onDismiss: () -> Unit,
    onOpenFeedback: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Sürüm Notları", fontWeight = FontWeight.Bold)
                Text(
                    text = "Tüm detaylı değişiklik geçmişi (v${BuildConfig.VERSION_NAME})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReleaseNotesData.entries.forEachIndexed { idx, entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (idx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (idx == 0) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.version,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = entry.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            entry.changes.forEach { change ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "• ",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = change,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Kapat")
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenFeedback) {
                Text("İstek Gönder")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackRequestDialog(
    locationTitle: String,
    onDismiss: () -> Unit,
    onSend: (category: String, senderName: String, message: String) -> Unit
) {
    val categories = listOf("Yeni Özellik", "Hata Bildirimi", "Öneri / Görüş")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var senderName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Öneri / İstek Gönder", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "İsteğiniz ${ReleaseNotesData.DEVELOPER_NAME} (${ReleaseNotesData.DEVELOPER_EMAIL}) adresine hazır e-posta olarak açılır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                OutlinedTextField(
                    value = senderName,
                    onValueChange = { senderName = it.take(50) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("Adınız (isteğe bağlı)") }
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(1000) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 110.dp),
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("İstek, öneri veya hata açıklaması") },
                    placeholder = { Text("Eklenmesini istediğiniz özelliği veya karşılaştığınız durumu yazın...") }
                )
                Text(
                    text = "Otomatik eklenecek bilgi: Sürüm v${BuildConfig.VERSION_NAME}, $locationTitle, ${Build.MANUFACTURER} ${Build.MODEL}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(selectedCategory, senderName.trim(), message.trim()) },
                enabled = message.trim().length >= 3
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("E-posta Gönder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

private fun sendFeedbackEmail(
    context: Context,
    category: String,
    senderName: String,
    message: String,
    locationTitle: String
) {
    val subject = "[Namaz Vakitleri v${BuildConfig.VERSION_NAME}] $category"
    val body = buildString {
        if (senderName.isNotBlank()) {
            appendLine("Gönderen: $senderName")
        }
        appendLine("Kategori: $category")
        appendLine()
        appendLine(message)
        appendLine()
        appendLine("---")
        appendLine("Uygulama Sürümü: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Seçili Konum: $locationTitle")
        appendLine("Cihaz: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})")
    }

    val mailtoUri = Uri.parse(
        "mailto:${ReleaseNotesData.DEVELOPER_EMAIL}" +
            "?subject=${Uri.encode(subject)}" +
            "&body=${Uri.encode(body)}"
    )
    val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    runCatching {
        context.startActivity(emailIntent)
    }.onFailure {
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(ReleaseNotesData.DEVELOPER_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(fallbackIntent, "E-posta ile Gönder"))
        }.onFailure {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("İstek", "$subject\n\n$body"))
            Toast.makeText(
                context,
                "E-posta uygulaması bulunamadı. Mesaj panoya kopyalandı; ${ReleaseNotesData.DEVELOPER_EMAIL} adresine gönderebilirsiniz.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SabahDelayPickerDialog(
    initialMinutes: Int,
    todayImsakText: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var minutes by remember(initialMinutes) {
        mutableIntStateOf(
            initialMinutes.coerceIn(
                AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES,
                AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sabah Ezanı Gecikmesi", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "İmsak ($todayImsakText) vaktinden kaç dakika sonra sabah ezanı okunacağını seçin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes - 1).coerceAtLeast(AppSettings.MIN_SABAH_ADHAN_DELAY_MINUTES) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "1 dk azalt")
                    }
                    Text(
                        text = if (minutes == 0) "0 dk" else "+$minutes dk",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes + 1).coerceAtMost(AppSettings.MAX_SABAH_ADHAN_DELAY_MINUTES) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "1 dk artır")
                    }
                }
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = { minutes = it.roundToInt().coerceIn(0, 90) },
                    valueRange = 0f..90f
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 15, 20, 30, 33, 35, 45, 60).forEach { preset ->
                        FilterChip(
                            selected = minutes == preset,
                            onClick = { minutes = preset },
                            label = { Text(if (preset == 0) "0 dk" else "+$preset dk") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(minutes) }) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun PrayerSilentDurationRow(
    title: String,
    subtitle: String?,
    minutes: Int,
    enabled: Boolean,
    showToggle: Boolean,
    onToggle: (Boolean) -> Unit,
    onStepMinutes: (Int) -> Unit,
    onOpenDialog: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (enabled) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = { onStepMinutes(-5) },
                    enabled = minutes > AppSettings.MIN_SILENT_MINUTES,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "5 dk azalt", modifier = Modifier.size(15.dp))
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenDialog() }
                ) {
                    Text(
                        text = "$minutes dk",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                FilledTonalIconButton(
                    onClick = { onStepMinutes(5) },
                    enabled = minutes < AppSettings.MAX_SILENT_MINUTES,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "5 dk artır", modifier = Modifier.size(15.dp))
                }
            }
        }
        if (showToggle) {
            Spacer(Modifier.width(8.dp))
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SilentDurationPickerDialog(
    title: String,
    note: String,
    initialMinutes: Int,
    presets: List<Int>,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var minutes by remember(initialMinutes) {
        mutableIntStateOf(
            initialMinutes.coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes - 1).coerceAtLeast(AppSettings.MIN_SILENT_MINUTES) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "1 dk azalt")
                    }
                    Text(
                        text = "$minutes dk",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { minutes = (minutes + 1).coerceAtMost(AppSettings.MAX_SILENT_MINUTES) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "1 dk artır")
                    }
                }
                Slider(
                    value = minutes.coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES).toFloat(),
                    onValueChange = { v ->
                        val rounded = (v / 5f).roundToInt() * 5
                        minutes = rounded.coerceIn(AppSettings.MIN_SILENT_MINUTES, AppSettings.MAX_SILENT_MINUTES)
                    },
                    valueRange = AppSettings.MIN_SILENT_MINUTES.toFloat()..AppSettings.MAX_SILENT_MINUTES.toFloat(),
                    steps = ((AppSettings.MAX_SILENT_MINUTES - AppSettings.MIN_SILENT_MINUTES) / 5) - 1
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = minutes == preset,
                            onClick = { minutes = preset },
                            label = { Text("$preset dk") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(minutes) }) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.namazvakti.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.namazvakti.app.BuildConfig
import com.namazvakti.app.alarm.AutoSilentStatus
import com.namazvakti.app.data.DailyWisdom
import com.namazvakti.app.data.IslamicLibraryData
import com.namazvakti.app.data.PrayerTimesRepository
import com.namazvakti.app.domain.DaylightChangeInfo
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.domain.KerahatWindow
import com.namazvakti.app.domain.PrayerTimeCalculator
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.PrayerDay
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.update.GitHubUpdateManager
import com.namazvakti.app.update.UpdateUiState
import kotlin.math.roundToInt
import com.namazvakti.app.ui.theme.AmberWarn
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.EmeraldLight
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PermissionSummary(
    val hasNotification: Boolean,
    val hasExactAlarm: Boolean,
    val hasDndPolicy: Boolean,
    val hasFullScreenIntent: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    settings: AppSettings,
    todayPrayers: PrayerDay,
    tomorrowPrayers: PrayerDay,
    prayerTimesRepository: PrayerTimesRepository,
    nowEpochMillis: Long,
    isRefreshing: Boolean,
    currentlyPlayingAdhan: PrayerType?,
    autoSilentStatus: AutoSilentStatus,
    permissions: PermissionSummary,
    updateState: UpdateUiState,
    onOpenLocationPicker: () -> Unit,
    onRefresh: () -> Unit,
    onOpenImsakiye: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onToggleFastingMode: (Boolean) -> Unit,
    onInstallDownloadedUpdate: () -> Unit,
    onStopAdhan: () -> Unit,
    onManualRestoreSound: () -> Unit,
    onRequestNotificationPerm: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit
) {
    val context = LocalContext.current
    var selectedCustomDate by remember { mutableStateOf<LocalDate?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedDate = selectedCustomDate ?: todayPrayers.date
    val isViewingToday = selectedDate == todayPrayers.date
    val isViewingTomorrow = selectedDate == tomorrowPrayers.date

    // Instant local/cached prayer day for any selected date + background official Diyanet month sync
    var customPrayerDay by remember(selectedDate, settings.location, settings.calculationMethod, todayPrayers, tomorrowPrayers) {
        mutableStateOf(
            when {
                isViewingToday -> todayPrayers
                isViewingTomorrow -> tomorrowPrayers
                else -> prayerTimesRepository.getPrayerDayImmediate(
                    date = selectedDate,
                    location = settings.location,
                    method = settings.calculationMethod
                )
            }
        )
    }
    var customPrevPrayerDay by remember(selectedDate, settings.location, settings.calculationMethod, todayPrayers) {
        mutableStateOf(
            if (selectedDate.minusDays(1) == todayPrayers.date) {
                todayPrayers
            } else {
                prayerTimesRepository.getPrayerDayImmediate(
                    date = selectedDate.minusDays(1),
                    location = settings.location,
                    method = settings.calculationMethod
                )
            }
        )
    }

    LaunchedEffect(selectedDate, settings.location, settings.calculationMethod) {
        if (!isViewingToday && !isViewingTomorrow) {
            val fetched = prayerTimesRepository.getOrFetchPrayerDay(
                date = selectedDate,
                location = settings.location,
                method = settings.calculationMethod,
                forceRefresh = false
            )
            val prevDate = selectedDate.minusDays(1)
            val fetchedPrev = if (prevDate == todayPrayers.date) {
                todayPrayers
            } else {
                prayerTimesRepository.getOrFetchPrayerDay(
                    date = prevDate,
                    location = settings.location,
                    method = settings.calculationMethod,
                    forceRefresh = false
                )
            }
            customPrayerDay = fetched
            customPrevPrayerDay = fetchedPrev
        }
    }

    var yesterdayPrayers by remember(todayPrayers, settings.location, settings.calculationMethod) {
        mutableStateOf(
            prayerTimesRepository.getPrayerDayImmediate(
                date = todayPrayers.date.minusDays(1),
                location = settings.location,
                method = settings.calculationMethod
            )
        )
    }
    LaunchedEffect(todayPrayers.date, settings.location, settings.calculationMethod) {
        val prevDate = todayPrayers.date.minusDays(1)
        if (!prayerTimesRepository.hasCachedMonth(prevDate, settings.location, settings.calculationMethod)) {
            yesterdayPrayers = prayerTimesRepository.getOrFetchPrayerDay(
                date = prevDate,
                location = settings.location,
                method = settings.calculationMethod,
                forceRefresh = false
            )
        }
    }
    val todayDaylightInfo = remember(todayPrayers, yesterdayPrayers) {
        PrayerTimeCalculator.computeDaylightChange(todayPrayers, yesterdayPrayers)
    }

    val displayedDay = when {
        isViewingToday -> todayPrayers
        isViewingTomorrow -> tomorrowPrayers
        else -> customPrayerDay
    }
    val displayedDaylightInfo = remember(displayedDay, customPrevPrayerDay, isViewingToday, todayDaylightInfo) {
        if (isViewingToday) {
            todayDaylightInfo
        } else {
            PrayerTimeCalculator.computeDaylightChange(displayedDay, customPrevPrayerDay)
        }
    }

    val zone = remember(todayPrayers.timezoneId) {
        runCatching { ZoneId.of(todayPrayers.timezoneId) }.getOrDefault(ZoneId.systemDefault())
    }
    val nowZdt = Instant.ofEpochMilli(nowEpochMillis).atZone(zone)
    val countdownInfo = remember(todayPrayers, tomorrowPrayers, nowEpochMillis / 1000L) {
        computeNextPrayer(todayPrayers, tomorrowPrayers, nowZdt)
    }
    val isRamadanNow = remember(todayPrayers.date) {
        HijriCalendarConverter.isRamadan(todayPrayers.date)
    }
    val showFastingCard = isRamadanNow || settings.ramadanFastingModeEnabled
    val fastingCountdown = remember(todayPrayers, tomorrowPrayers, nowEpochMillis / 1000L, showFastingCard) {
        if (showFastingCard) computeFastingCountdown(todayPrayers, tomorrowPrayers, nowZdt) else null
    }
    val dailyWisdom = remember(todayPrayers.date) {
        IslamicLibraryData.dailyWisdomFor(todayPrayers.date)
    }

    val kerahatWindows = remember(displayedDay) {
        KerahatCalculator.calculateWindows(displayedDay)
    }
    val activeKerahat = remember(todayPrayers, nowEpochMillis / 1000L) {
        KerahatCalculator.findActiveWindow(todayPrayers, nowZdt)
    }
    val nextKerahat = remember(todayPrayers, tomorrowPrayers, nowEpochMillis / 60_000L) {
        KerahatCalculator.findNextWindow(todayPrayers, tomorrowPrayers, nowZdt)
    }
    val trLocale = remember { Locale("tr", "TR") }
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", trLocale) }
    val shortDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", trLocale) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    if (showDatePicker) {
        val initialUtcMillis = remember(selectedDate) {
            selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMs = datePickerState.selectedDateMillis
                        if (pickedMs != null) {
                            val picked = Instant.ofEpochMilli(pickedMs).atZone(ZoneOffset.UTC).toLocalDate()
                            selectedCustomDate = if (picked == todayPrayers.date) null else picked
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Seç")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            selectedCustomDate = null
                            showDatePicker = false
                        }
                    ) {
                        Text("Bugün")
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("İptal")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Top Developer Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Namaz Vakitleri",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Yapımcı: ${GitHubUpdateManager.DEVELOPER_NAME} • v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 1. Hero Card (turns amber-warning immediately when inside Kerahat time!)
        item {
            HeroCountdownCard(
                settings = settings,
                dateText = todayPrayers.date.format(dateFmt),
                hijriText = todayPrayers.hijriDateText,
                daylightInfo = todayDaylightInfo,
                countdown = countdownInfo,
                activeKerahat = activeKerahat,
                nextKerahat = nextKerahat,
                nowZdt = nowZdt,
                timeFmt = timeFmt,
                isRefreshing = isRefreshing,
                onOpenLocationPicker = onOpenLocationPicker,
                onRefresh = onRefresh
            )
        }

        // 1.2 Quick Action Row: Aylık İmsakiye | Oruç Sayacı | Yakın Camiler
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionPill(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.CalendarMonth,
                    label = "İmsakiye",
                    active = false,
                    onClick = onOpenImsakiye
                )
                QuickActionPill(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.NightsStay,
                    label = when {
                        isRamadanNow -> "Ramazan"
                        showFastingCard -> "Oruç Açık"
                        else -> "Oruç Sayacı"
                    },
                    active = showFastingCard,
                    onClick = {
                        if (isRamadanNow) {
                            onOpenImsakiye()
                        } else {
                            onToggleFastingMode(!settings.ramadanFastingModeEnabled)
                        }
                    }
                )
                QuickActionPill(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Mosque,
                    label = "Yakın Camiler",
                    active = false,
                    onClick = onOpenNearbyMosques
                )
            }
        }

        // 1.3 Live Ramadan / Fasting Countdown Card (İftar / Sahur Sayacı)
        if (fastingCountdown != null) {
            item {
                RamadanFastingCard(
                    info = fastingCountdown,
                    isRamadan = isRamadanNow,
                    sahurAlarmEnabled = settings.sahurAlarmEnabled,
                    sahurMinutesBefore = settings.sahurMinutesBefore,
                    timeFmt = timeFmt,
                    onOpenImsakiye = onOpenImsakiye
                )
            }
        }

        // 1.5 Automatic Update Download / Install Banner (no GitHub branding)
        val pendingRelease = updateState.availableRelease
        if (pendingRelease != null && (updateState.isDownloading || updateState.downloadedApkPath != null)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (updateState.isDownloading) {
                                        "Güncelleme İndiriliyor (${pendingRelease.tagName})"
                                    } else {
                                        "Güncelleme Kuruluma Hazır (${pendingRelease.tagName})"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                val sub = if (updateState.isDownloading) {
                                    val p = updateState.progressFraction
                                    if (p != null) {
                                        "Otomatik indiriliyor • %${(p * 100f).roundToInt()}"
                                    } else {
                                        "Otomatik indiriliyor..."
                                    }
                                } else {
                                    "Kurulumu tamamlamak için dokunun"
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            if (!updateState.isDownloading && updateState.downloadedApkPath != null) {
                                FilledTonalButton(onClick = onInstallDownloadedUpdate) {
                                    Text("Yükle")
                                }
                            }
                        }
                        if (updateState.isDownloading) {
                            val p = updateState.progressFraction
                            if (p != null) {
                                LinearProgressIndicator(
                                    progress = { p },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }

        // 2. Active Adhan Banner
        if (currentlyPlayingAdhan != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = GoldSoft
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${currentlyPlayingAdhan.displayName} Ezanı Okunuyor",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = currentlyPlayingAdhan.makamName ?: "",
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        FilledTonalButton(
                            onClick = onStopAdhan,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Durdur")
                        }
                    }
                }
            }
        }

        // 3. Active Auto-Silent Banner
        if (autoSilentStatus.isActive && autoSilentStatus.restoreAtMillis > nowEpochMillis) {
            item {
                val remSec = ((autoSilentStatus.restoreAtMillis - nowEpochMillis) / 1000L).coerceAtLeast(0L)
                val remMin = remSec / 60
                val remS = remSec % 60
                val restoreStr = Instant.ofEpochMilli(autoSilentStatus.restoreAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(timeFmt)

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Otomatik Sessiz Mod Aktif (${autoSilentStatus.prayerName})",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Sesli moda dönüş: %s (%02d:%02d kaldı)",
                                    restoreStr, remMin, remS
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(onClick = onManualRestoreSound) {
                            Text("Sesliye Al")
                        }
                    }
                }
            }
        }

        // 4. Missing Permission Helper Banner (only visible if a required permission is missing)
        val needsNotif = !permissions.hasNotification
        val needsExact = !permissions.hasExactAlarm
        val needsDnd = settings.autoSilentEnabled && !permissions.hasDndPolicy
        val needsFullScreen = settings.fullScreenWarningEnabled && !permissions.hasFullScreenIntent
        if (needsNotif || needsExact || needsDnd || needsFullScreen) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = AmberWarn.copy(alpha = 0.13f)
                    ),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarn,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Uyarı ve sessiz mod için izin gerekiyor",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (needsNotif) {
                            PermissionActionRow(
                                text = "15 dk ve 5 dk uyarıları için bildirim izni",
                                buttonLabel = "İzin Ver",
                                onClick = onRequestNotificationPerm
                            )
                        }
                        if (needsFullScreen) {
                            PermissionActionRow(
                                text = "15 dk / 5 dk kilit ekranı tam ekran uyarısı için izin",
                                buttonLabel = "Ayarları Aç",
                                onClick = onOpenFullScreenSettings
                            )
                        }
                        if (needsDnd) {
                            PermissionActionRow(
                                text = "Tam sessiz mod (titreşimsiz) için ses kontrol izni",
                                buttonLabel = "Ayarları Aç",
                                onClick = onOpenDndSettings
                            )
                        }
                        if (needsExact) {
                            PermissionActionRow(
                                text = "Tam dakikalı ezan alarmı için kesin alarm izni",
                                buttonLabel = "Ayarları Aç",
                                onClick = onOpenExactAlarmSettings
                            )
                        }
                    }
                }
            }
        }

        // 5. Flexible Day Selector (Bugün / Yarın / Any Date Picker + Day Stepper)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isViewingToday -> "Günün Namaz Vakitleri"
                            isViewingTomorrow -> "Yarının Vakitleri"
                            selectedDate == todayPrayers.date.minusDays(1) -> "Dünün Vakitleri"
                            else -> "${selectedDate.format(shortDateFmt)} Vakitleri"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DayPill(
                                label = "Bugün",
                                selected = isViewingToday,
                                onClick = { selectedCustomDate = null }
                            )
                            DayPill(
                                label = "Yarın",
                                selected = isViewingTomorrow,
                                onClick = { selectedCustomDate = todayPrayers.date.plusDays(1) }
                            )
                            DayPill(
                                label = "Tarih",
                                selected = !isViewingToday && !isViewingTomorrow,
                                onClick = { showDatePicker = true }
                            )
                        }
                    }
                }

                // Step-by-day bar & tap-to-pick calendar date + daylight delta for the viewed day
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isViewingToday) 0.6.dp else 1.2.dp,
                        color = if (isViewingToday) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else GoldAccent
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val prev = selectedDate.minusDays(1)
                                selectedCustomDate = if (prev == todayPrayers.date) null else prev
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Önceki gün"
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = displayedDay.date.format(dateFmt),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${displayedDay.hijriDateText} • Gündüz ${displayedDaylightInfo.formattedDuration()} (${displayedDaylightInfo.formattedDeltaTr()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = selectedDate.plusDays(1)
                                selectedCustomDate = if (next == todayPrayers.date) null else next
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Sonraki gün"
                            )
                        }
                    }
                }
            }
        }

        // 6. Prayer Time Rows
        items(PrayerType.entries) { prayer ->
            val time = displayedDay.times[prayer]
            val isNextToday = isViewingToday && !countdownInfo.isTomorrow && countdownInfo.nextPrayer == prayer
            val isPassedToday = isViewingToday && time != null &&
                displayedDay.zonedDateTime(prayer).isBefore(nowZdt) && !isNextToday
            val hasSilent = settings.autoSilentEnabled && prayer in settings.autoSilentPrayers
            val silentMinutes = if (hasSilent) {
                settings.silentDurationFor(prayer, displayedDay.date.dayOfWeek)
            } else null
            val hasWarn15 = settings.isWarn15EnabledFor(prayer)
            val hasWarn5 = settings.isWarn5EnabledFor(prayer)
            val sabahAdhanInfo = if (prayer == PrayerType.IMSAK) {
                val delay = settings.effectiveSabahAdhanDelayMinutes(displayedDay)
                if (delay > 0L) {
                    val sabahStr = settings.resolveSabahAdhanTime(displayedDay).toLocalTime().format(timeFmt)
                    "Sabah Ezanı: $sabahStr (+$delay dk)"
                } else null
            } else null

            PrayerRowCard(
                prayer = prayer,
                timeText = time?.format(timeFmt) ?: "--:--",
                isHighlighted = isNextToday,
                isPassed = isPassedToday,
                hasWarn15 = hasWarn15,
                hasWarn5 = hasWarn5,
                hasAdhan = settings.adhanEnabled && prayer.hasAdhan && prayer in settings.adhanEnabledPrayers,
                hasSilent = hasSilent,
                silentDurationMinutes = silentMinutes,
                extraSubtitle = sabahAdhanInfo
            )
        }

        // 6.5 Kerahat Vakitleri Card (Sabah, Öğle, Akşam — Diyanet 45 dk)
        if (kerahatWindows.isNotEmpty()) {
            item {
                KerahatScheduleCard(
                    windows = kerahatWindows,
                    activeWindow = if (isViewingToday) activeKerahat else null,
                    nowZdt = nowZdt,
                    timeFmt = timeFmt
                )
            }
        }

        // 6.8 Daily Ayah / Hadith / Dua Card with 1-tap Share
        item {
            DailyWisdomCard(
                wisdom = dailyWisdom,
                onShare = { shareText ->
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Paylaş"))
                    }
                }
            )
        }

        // 7. Source & Active Features Summary Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Kaynak: ${displayedDay.sourceLabel} • Saat Dilimi: ${displayedDay.timezoneId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val summary = buildList {
                    if (settings.warn15MinEnabled) add("15 dk uyarı")
                    if (settings.warn5MinEnabled) add("5 dk uyarı")
                    if (settings.kerahatAlertEnabled) add("Kerahat uyarısı")
                    if (settings.sahurAlarmEnabled) add("Sahur alarmı (${settings.sahurMinutesBefore} dk)")
                    if (settings.kandilReminderEnabled) add("Kandil hatırlatıcısı")
                    if (settings.adhanEnabled) add("Ezan açık")
                    if (settings.autoSilentEnabled && settings.autoSilentPrayers.isNotEmpty()) {
                        val activeMins = settings.autoSilentPrayers.map {
                            settings.silentDurationFor(it, displayedDay.date.dayOfWeek)
                        }
                        val minM = activeMins.minOrNull() ?: settings.autoSilentDurationMinutes
                        val maxM = activeMins.maxOrNull() ?: settings.autoSilentDurationMinutes
                        if (minM == maxM) {
                            add("$minM dk otomatik sessiz")
                        } else {
                            add("Vakite göre sessiz ($minM-$maxM dk)")
                        }
                    }
                }.joinToString(" • ")
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCountdownCard(
    settings: AppSettings,
    dateText: String,
    hijriText: String,
    daylightInfo: DaylightChangeInfo,
    countdown: NextPrayerCountdown,
    activeKerahat: KerahatWindow?,
    nextKerahat: KerahatWindow?,
    nowZdt: ZonedDateTime,
    timeFmt: DateTimeFormatter,
    isRefreshing: Boolean,
    onOpenLocationPicker: () -> Unit,
    onRefresh: () -> Unit
) {
    val isKerahatNow = activeKerahat != null
    val gradientColors = if (isKerahatNow) {
        listOf(Color(0xFF7A2E00), Color(0xFFA84708), Color(0xFFD06A16))
    } else {
        listOf(EmeraldDeep, EmeraldPrimary, EmeraldLight)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors = gradientColors))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Unmistakable top pill right inside Hero Card when currently inside Kerahat time!
            if (activeKerahat != null) {
                val rem = activeKerahat.remainingDuration(nowZdt)
                val remMin = rem.toMinutes()
                val remSec = rem.seconds % 60
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFFFF0A8),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ŞU AN KERAHAT VAKTİ • ${activeKerahat.type.title.uppercase(Locale("tr", "TR"))}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${activeKerahat.start.format(timeFmt)}-${activeKerahat.end.format(timeFmt)} • ${activeKerahat.type.fiqhNote}",
                                color = Color.White.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.28f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", remMin, remSec),
                                    color = Color(0xFFFFF0A8),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Çıkışa",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }

            // Top bar: Location pill + Refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable { onOpenLocationPicker() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (settings.location.isGpsDetected) {
                                Icons.Rounded.GpsFixed
                            } else {
                                Icons.Rounded.LocationOn
                            },
                            contentDescription = "Konum değiştir",
                            tint = GoldSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = settings.location.displayTitle,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = GoldSoft,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Vakitleri yenile",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Dates + Daily Daylight Duration & Lengthening/Shortening Pill
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = dateText,
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = hijriText,
                    color = GoldSoft,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = null,
                            tint = GoldSoft,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Gündüz: ${daylightInfo.formattedDuration()} • Düne göre ${daylightInfo.formattedDeltaTr()}",
                            color = Color.White.copy(alpha = 0.94f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Next prayer countdown
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${countdown.nextPrayer.displayName} Vaktine Kalan Süre",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = countdown.formattedRemaining,
                    color = Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { countdown.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = GoldSoft,
                    trackColor = Color.White.copy(alpha = 0.18f)
                )
                if (activeKerahat == null && nextKerahat != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.13f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = GoldSoft,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Sıradaki Kerahat: ${nextKerahat.type.title} (${nextKerahat.start.format(timeFmt)} - ${nextKerahat.end.format(timeFmt)})",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerRowCard(
    prayer: PrayerType,
    timeText: String,
    isHighlighted: Boolean,
    isPassed: Boolean,
    hasWarn15: Boolean,
    hasWarn5: Boolean,
    hasAdhan: Boolean,
    hasSilent: Boolean,
    silentDurationMinutes: Int?,
    extraSubtitle: String? = null
) {
    val hasWarn = hasWarn15 || hasWarn5
    val containerColor = when {
        isHighlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val border = if (isHighlighted) {
        BorderStroke(1.5.dp, GoldAccent)
    } else {
        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    }
    val contentAlpha = if (isPassed) 0.55f else 1f

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHighlighted) 3.dp else 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isHighlighted -> GoldAccent
                            isPassed -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        }
                    )
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = prayer.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                    )
                    if (isHighlighted) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = GoldAccent,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Sıradaki",
                                color = Color(0xFF2B1E00),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val subtitleParts = buildList {
                    if (extraSubtitle != null) add(extraSubtitle)
                    if (prayer.makamName != null && hasAdhan) add(prayer.makamName)
                    if (hasWarn15 && !hasWarn5) add("15 dk uyarı")
                    if (!hasWarn15 && hasWarn5) add("5 dk uyarı")
                    if (hasSilent && silentDurationMinutes != null) add("$silentDurationMinutes dk sessiz")
                }
                if (subtitleParts.isNotEmpty()) {
                    Text(
                        text = subtitleParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Feature badges
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (hasWarn) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = "Uyarı",
                    tint = if (hasWarn) MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    modifier = Modifier.size(17.dp)
                )
                if (prayer.hasAdhan) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Ezan",
                        tint = if (hasAdhan) GoldAccent.copy(alpha = contentAlpha)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier.size(17.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Otomatik sessiz",
                        tint = if (hasSilent) MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))
            Text(
                text = timeText,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
        }
    }
}

@Composable
private fun KerahatScheduleCard(
    windows: List<KerahatWindow>,
    activeWindow: KerahatWindow?,
    nowZdt: ZonedDateTime,
    timeFmt: DateTimeFormatter
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = AmberWarn,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Kerahat Vakitleri",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            windows.forEachIndexed { idx, w ->
                val isNow = activeWindow?.type == w.type
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = w.type.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isNow) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isNow) AmberWarn else MaterialTheme.colorScheme.onSurface
                            )
                            if (isNow && activeWindow != null) {
                                val rem = activeWindow.remainingDuration(nowZdt)
                                val remMin = rem.toMinutes()
                                val remSec = rem.seconds % 60
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    color = AmberWarn,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "Aktif • %02d:%02d", remMin, remSec),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = w.type.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${w.start.format(timeFmt)} - ${w.end.format(timeFmt)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (isNow) AmberWarn else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DayPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun PermissionActionRow(text: String, buttonLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Button(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.height(34.dp)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private data class NextPrayerCountdown(
    val nextPrayer: PrayerType,
    val isTomorrow: Boolean,
    val formattedRemaining: String,
    val progressFraction: Float
)

private fun computeNextPrayer(
    today: PrayerDay,
    tomorrow: PrayerDay,
    now: ZonedDateTime
): NextPrayerCountdown {
    val ordered = PrayerType.entries
    var nextPrayer: PrayerType? = null
    var nextZdt: ZonedDateTime? = null
    var prevZdt: ZonedDateTime? = null
    var isTomorrow = false

    for (i in ordered.indices) {
        val p = ordered[i]
        val zdt = today.zonedDateTime(p)
        if (zdt.isAfter(now)) {
            nextPrayer = p
            nextZdt = zdt
            prevZdt = if (i > 0) today.zonedDateTime(ordered[i - 1])
            else today.zonedDateTime(PrayerType.YATSI).minusDays(1)
            break
        }
    }

    if (nextPrayer == null || nextZdt == null) {
        nextPrayer = PrayerType.IMSAK
        nextZdt = tomorrow.zonedDateTime(PrayerType.IMSAK)
        prevZdt = today.zonedDateTime(PrayerType.YATSI)
        isTomorrow = true
    }

    val remaining = Duration.between(now, nextZdt).coerceAtLeast(Duration.ZERO)
    val totalInterval = Duration.between(prevZdt, nextZdt).seconds.coerceAtLeast(1L)
    val elapsed = Duration.between(prevZdt, now).seconds.coerceIn(0L, totalInterval)
    val progress = (elapsed.toFloat() / totalInterval.toFloat()).coerceIn(0f, 1f)

    val hours = remaining.toHours()
    val minutes = (remaining.toMinutes() % 60)
    val seconds = (remaining.seconds % 60)
    val formatted = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)

    return NextPrayerCountdown(
        nextPrayer = nextPrayer,
        isTomorrow = isTomorrow,
        formattedRemaining = formatted,
        progressFraction = progress
    )
}

@Composable
private fun QuickActionPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (active) 1.2.dp else 0.6.dp,
            color = if (active) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class FastingCountdownInfo(
    val isWaitingForIftar: Boolean,
    val title: String,
    val formattedRemaining: String,
    val progressFraction: Float,
    val sahurTime: ZonedDateTime,
    val iftarTime: ZonedDateTime
)

private fun computeFastingCountdown(
    today: PrayerDay,
    tomorrow: PrayerDay,
    now: ZonedDateTime
): FastingCountdownInfo {
    val todayImsak = today.zonedDateTime(PrayerType.IMSAK)
    val todayIftar = today.zonedDateTime(PrayerType.AKSAM)
    val tomorrowImsak = tomorrow.zonedDateTime(PrayerType.IMSAK)
    val tomorrowIftar = tomorrow.zonedDateTime(PrayerType.AKSAM)

    return if (!now.isBefore(todayImsak) && now.isBefore(todayIftar)) {
        val rem = Duration.between(now, todayIftar).coerceAtLeast(Duration.ZERO)
        val total = Duration.between(todayImsak, todayIftar).seconds.coerceAtLeast(1L)
        val elapsed = Duration.between(todayImsak, now).seconds.coerceIn(0L, total)
        FastingCountdownInfo(
            isWaitingForIftar = true,
            title = "İftara Kalan Süre",
            formattedRemaining = formatHms(rem),
            progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
            sahurTime = todayImsak,
            iftarTime = todayIftar
        )
    } else if (now.isBefore(todayImsak)) {
        val prevIftar = todayIftar.minusDays(1)
        val rem = Duration.between(now, todayImsak).coerceAtLeast(Duration.ZERO)
        val total = Duration.between(prevIftar, todayImsak).seconds.coerceAtLeast(1L)
        val elapsed = Duration.between(prevIftar, now).seconds.coerceIn(0L, total)
        FastingCountdownInfo(
            isWaitingForIftar = false,
            title = "Sahura (İmsak) Kalan Süre",
            formattedRemaining = formatHms(rem),
            progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
            sahurTime = todayImsak,
            iftarTime = todayIftar
        )
    } else {
        val rem = Duration.between(now, tomorrowImsak).coerceAtLeast(Duration.ZERO)
        val total = Duration.between(todayIftar, tomorrowImsak).seconds.coerceAtLeast(1L)
        val elapsed = Duration.between(todayIftar, now).seconds.coerceIn(0L, total)
        FastingCountdownInfo(
            isWaitingForIftar = false,
            title = "Sahura (İmsak) Kalan Süre",
            formattedRemaining = formatHms(rem),
            progressFraction = (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f),
            sahurTime = tomorrowImsak,
            iftarTime = tomorrowIftar
        )
    }
}

private fun formatHms(duration: Duration): String {
    val h = duration.toHours()
    val m = duration.toMinutes() % 60
    val s = duration.seconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

@Composable
private fun RamadanFastingCard(
    info: FastingCountdownInfo,
    isRamadan: Boolean,
    sahurAlarmEnabled: Boolean,
    sahurMinutesBefore: Int,
    timeFmt: DateTimeFormatter,
    onOpenImsakiye: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2A3A)),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isRamadan) "Ramazan • ${info.title}" else info.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GoldAccent.copy(alpha = 0.22f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onOpenImsakiye() }
                ) {
                    Text(
                        text = "İmsakiye",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldSoft,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = info.formattedRemaining,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldSoft
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "İmsak: ${info.sahurTime.format(timeFmt)}  •  İftar: ${info.iftarTime.format(timeFmt)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (sahurAlarmEnabled) {
                        Text(
                            text = "Sahur alarmı: $sahurMinutesBefore dk önce açık",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldSoft.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { info.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = GoldSoft,
                trackColor = Color.White.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun DailyWisdomCard(
    wisdom: DailyWisdom,
    onShare: (String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Ayet, 1 = Hadis, 2 = Dua

    val activeTitle = when (tab) {
        0 -> "Günün Ayeti"
        1 -> "Günün Hadisi"
        else -> "Günün Duası • ${wisdom.duaTitle}"
    }
    val activeBody = when (tab) {
        0 -> "“${wisdom.ayahText}”"
        1 -> "“${wisdom.hadithText}”"
        else -> wisdom.duaText
    }
    val activeSource = when (tab) {
        0 -> wisdom.ayahSource
        1 -> wisdom.hadithSource
        else -> "Namaz Vakitleri"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = activeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val sharePayload = "$activeTitle\n\n$activeBody\n— $activeSource"
                        onShare(sharePayload)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Paylaş",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Ayet", "Hadis", "Dua").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) }
                    )
                }
            }

            Text(
                text = activeBody,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = if (tab != 2) FontStyle.Italic else FontStyle.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "— $activeSource",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

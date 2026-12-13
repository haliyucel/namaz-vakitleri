package com.namazvakti.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.namazvakti.app.data.PrayerTimesRepository
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun openNearbyMosquesMap(context: Context, location: LocationInfo) {
    val lat = String.format(Locale.US, "%.5f", location.latitude)
    val lon = String.format(Locale.US, "%.5f", location.longitude)
    val geoUri = Uri.parse("geo:$lat,$lon?q=cami")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(mapIntent)
    }.onFailure {
        val webUri = Uri.parse("https://www.google.com/maps/search/cami/@$lat,$lon,15z")
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

fun openQiblaLocationOnMap(context: Context, location: LocationInfo) {
    val lat = String.format(Locale.US, "%.5f", location.latitude)
    val lon = String.format(Locale.US, "%.5f", location.longitude)
    // Opens satellite/map view from current location toward Kaaba coordinates
    val webUri = Uri.parse("https://www.google.com/maps/dir/$lat,$lon/21.422487,39.826206")
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
}

/**
 * Full-screen 30-day Monthly & Ramadan Imsakiye timetable dialog.
 * 100% offline capable via PrayerTimesRepository (uses cached month if present, else astronomical math).
 */
@Composable
fun ImsakiyeDialog(
    settings: AppSettings,
    prayerTimesRepository: PrayerTimesRepository,
    onDismiss: () -> Unit
) {
    val zone = remember(settings.location.timezoneId) {
        runCatching { ZoneId.of(settings.location.timezoneId) }.getOrDefault(ZoneId.systemDefault())
    }
    val today = remember(zone) { LocalDate.now(zone) }
    val trLocale = remember { Locale("tr", "TR") }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", trLocale) }
    val dayFmt = remember { DateTimeFormatter.ofPattern("d MMM", trLocale) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    var ramadanMode by remember { mutableStateOf(HijriCalendarConverter.isRamadan(today)) }
    var selectedYearMonth by remember { mutableStateOf(YearMonth.from(today)) }

    val ramadanStart = remember(today) {
        val h = HijriCalendarConverter.gregorianToHijri(today)
        if (h.month == HijriCalendarConverter.RAMADAN_MONTH) {
            HijriCalendarConverter.hijriToGregorian(h.year, HijriCalendarConverter.RAMADAN_MONTH, 1)
        } else {
            HijriCalendarConverter.findNextRamadanStart(today)
        }
    }

    val days = remember(ramadanMode, selectedYearMonth, settings.location, settings.calculationMethod) {
        if (ramadanMode) {
            prayerTimesRepository.getDaysInRangeImmediate(
                startDate = ramadanStart,
                dayCount = 30,
                location = settings.location,
                method = settings.calculationMethod
            )
        } else {
            prayerTimesRepository.getMonthPrayerDaysImmediate(
                year = selectedYearMonth.year,
                month = selectedYearMonth.monthValue,
                location = settings.location,
                method = settings.calculationMethod
            )
        }
    }

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar with proper statusBarsPadding
            Surface(color = EmeraldDeep) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ramadanMode) Icons.Rounded.NightsStay else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = GoldSoft
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ramadanMode) "Ramazan İmsakiyesi (30 Gün)" else "Aylık İmsakiye",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${settings.location.displayTitle} • ${settings.calculationMethod.displayName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldSoft
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Kapat",
                                    tint = Color.White
                                )
                            }
                        }

                        // Mode Switcher & Month Stepper (2 clean rows so controls never clip on 360dp screens)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !ramadanMode,
                                    onClick = { ramadanMode = false },
                                    label = { Text("Aylık") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White,
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = EmeraldDeep
                                    )
                                )
                                FilterChip(
                                    selected = ramadanMode,
                                    onClick = { ramadanMode = true },
                                    label = { Text("Ramazan") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White,
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = EmeraldDeep
                                    )
                                )
                            }
                            if (ramadanMode) {
                                Text(
                                    text = "${ramadanStart.format(dayFmt)} başlangıç",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldSoft,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!ramadanMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { selectedYearMonth = selectedYearMonth.minusMonths(1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = "Önceki ay",
                                        tint = Color.White
                                    )
                                }
                                Text(
                                    text = selectedYearMonth.atDay(1).format(monthFmt),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = { selectedYearMonth = selectedYearMonth.plusMonths(1) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Sonraki ay",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Table Column Headers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (ramadanMode) "Gün" else "Tarih",
                        modifier = Modifier.weight(1.25f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    listOf("İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı").forEach { col ->
                        Text(
                            text = col,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = if (col == "İmsak" || col == "Akşam") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                // 30-day timetable rows with proper navigationBarsPadding
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(days) { index, day ->
                        val isToday = day.date == today
                        val bg = when {
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            index % 2 == 1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            color = bg,
                            border = if (isToday) BorderStroke(1.dp, GoldAccent) else null
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.25f)) {
                                    Text(
                                        text = if (ramadanMode) "${index + 1}. Gün" else day.date.format(dayFmt),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (ramadanMode) {
                                        Text(
                                            text = day.date.format(dayFmt),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                PrayerType.entries.forEach { pt ->
                                    val t = day.times[pt]?.format(timeFmt) ?: "--:--"
                                    val highlightCol = pt == PrayerType.IMSAK || pt == PrayerType.AKSAM
                                    Text(
                                        text = t,
                                        modifier = Modifier.weight(1f),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isToday || highlightCol) FontWeight.Bold else FontWeight.Normal,
                                        textAlign = TextAlign.Center,
                                        color = when {
                                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                            highlightCol -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
}

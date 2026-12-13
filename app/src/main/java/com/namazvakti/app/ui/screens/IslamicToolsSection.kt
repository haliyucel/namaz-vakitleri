package com.namazvakti.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.namazvakti.app.domain.HijriCalendarConverter
import com.namazvakti.app.domain.NisapBasis
import com.namazvakti.app.domain.ZekatCalculator
import com.namazvakti.app.domain.ZekatInput
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Araçlar sub-tab inside RehberScreen:
 * - Quick launch: Aylık & Ramazan İmsakiyesi + Yakındaki Camiler (Harita)
 * - Zekât & Fitre Hesaplayıcı (80,18 gr altın / 561,2 gr gümüş nisabı)
 * - Hicri <-> Miladi Tarih Çevirici
 */
@Composable
fun IslamicToolsTab(
    location: LocationInfo,
    onOpenImsakiye: () -> Unit,
    onOpenNearbyMosques: () -> Unit
) {
    val trLocale = remember { Locale("tr", "TR") }

    // Zekat state
    var nisapBasis by remember { mutableStateOf(NisapBasis.GOLD) }
    var goldGrams by remember { mutableStateOf("") }
    var goldPrice by remember { mutableStateOf("3200") }
    var silverGrams by remember { mutableStateOf("") }
    var silverPrice by remember { mutableStateOf("40") }
    var cashTl by remember { mutableStateOf("") }
    var fxTl by remember { mutableStateOf("") }
    var tradeTl by remember { mutableStateOf("") }
    var debtsTl by remember { mutableStateOf("") }
    var fitrePerPerson by remember { mutableStateOf("180") }
    var householdCount by remember { mutableIntStateOf(1) }

    val zekatResult = remember(
        nisapBasis, goldGrams, goldPrice, silverGrams, silverPrice,
        cashTl, fxTl, tradeTl, debtsTl, fitrePerPerson, householdCount
    ) {
        ZekatCalculator.calculate(
            ZekatInput(
                goldGrams = parseDecimalTr(goldGrams),
                goldPricePerGram = parseDecimalTr(goldPrice),
                silverGrams = parseDecimalTr(silverGrams),
                silverPricePerGram = parseDecimalTr(silverPrice),
                cashTl = parseDecimalTr(cashTl),
                foreignCurrencyTl = parseDecimalTr(fxTl),
                tradeAndReceivablesTl = parseDecimalTr(tradeTl),
                debtsTl = parseDecimalTr(debtsTl),
                nisapBasis = nisapBasis,
                fitrePerPerson = parseDecimalTr(fitrePerPerson),
                householdCount = householdCount
            )
        )
    }

    // Hijri <-> Gregorian converter state
    val today = remember { LocalDate.now() }
    val todayHijri = remember(today) { HijriCalendarConverter.gregorianToHijri(today) }
    var convDirection by remember { mutableIntStateOf(0) } // 0 = Miladi -> Hicri, 1 = Hicri -> Miladi

    var gYear by remember { mutableStateOf(today.year.toString()) }
    var gMonth by remember { mutableStateOf(today.monthValue.toString()) }
    var gDay by remember { mutableStateOf(today.dayOfMonth.toString()) }

    var hYear by remember { mutableStateOf(todayHijri.year.toString()) }
    var hMonth by remember { mutableIntStateOf(todayHijri.month) }
    var hDay by remember { mutableStateOf(todayHijri.day.toString()) }

    val fullDateFmt = remember { DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", trLocale) }
    val dayOfWeekFmt = remember { DateTimeFormatter.ofPattern("EEEE", trLocale) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Quick Action Row: Imsakiye & Nearby Mosques
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenImsakiye,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aylık İmsakiye", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenNearbyMosques,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Mosque, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Yakın Camiler", maxLines = 1)
                }
            }
        }

        // 2. Zekat & Fitre Calculator Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Zekât & Fitre Hesaplayıcı",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hanefî / Diyanet nisap hesabı (%2,5)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = nisapBasis == NisapBasis.GOLD,
                            onClick = { nisapBasis = NisapBasis.GOLD },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("Altın (80,18 gr)", maxLines = 1) }
                        )
                        SegmentedButton(
                            selected = nisapBasis == NisapBasis.SILVER,
                            onClick = { nisapBasis = NisapBasis.SILVER },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("Gümüş (561 gr)", maxLines = 1) }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(Modifier.weight(1f), "Altın (gr)", goldGrams) { goldGrams = it }
                        DecimalField(Modifier.weight(1f), "Altın gr fiyatı (₺)", goldPrice) { goldPrice = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(Modifier.weight(1f), "Gümüş (gr)", silverGrams) { silverGrams = it }
                        DecimalField(Modifier.weight(1f), "Gümüş gr fiyatı (₺)", silverPrice) { silverPrice = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(Modifier.weight(1f), "Nakit (₺)", cashTl) { cashTl = it }
                        DecimalField(Modifier.weight(1f), "Döviz (₺ karş.)", fxTl) { fxTl = it }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(Modifier.weight(1f), "Ticaret / Alacak (₺)", tradeTl) { tradeTl = it }
                        DecimalField(Modifier.weight(1f), "Borçlar (₺)", debtsTl) { debtsTl = it }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DecimalField(Modifier.weight(1f), "Kişi başı Fitre (₺)", fitrePerPerson) { fitrePerPerson = it }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Hane Kişi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilledTonalIconButton(
                                    onClick = { householdCount = (householdCount - 1).coerceAtLeast(0) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Azalt", modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "$householdCount",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp)
                                )
                                FilledTonalIconButton(
                                    onClick = { householdCount = (householdCount + 1).coerceAtMost(30) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Artır", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Live Zekat Result Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (zekatResult.isZekatRequired) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (zekatResult.isZekatRequired) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Net Varlık:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = formatTl(zekatResult.netWealth, trLocale),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Nisap Sınırı:", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = formatTl(zekatResult.nisapThreshold, trLocale),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (zekatResult.isZekatRequired) "Ödenecek Zekât (%2,5):" else "Zekât Durumu:",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (zekatResult.isZekatRequired) {
                                        formatTl(zekatResult.zekatAmount, trLocale)
                                    } else {
                                        "Nisap Altında (0 ₺)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (zekatResult.isZekatRequired) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (zekatResult.fitreTotal > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Toplam Fitre ($householdCount kişi):", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = formatTl(zekatResult.fitreTotal, trLocale),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Bidirectional Hijri <-> Gregorian Date Converter
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Hicri ↔ Miladi Tarih Çevirici",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = {
                                gYear = today.year.toString()
                                gMonth = today.monthValue.toString()
                                gDay = today.dayOfMonth.toString()
                                hYear = todayHijri.year.toString()
                                hMonth = todayHijri.month
                                hDay = todayHijri.day.toString()
                            }
                        ) {
                            Text("Bugün")
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = convDirection == 0,
                            onClick = { convDirection = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("Miladi → Hicri") }
                        )
                        SegmentedButton(
                            selected = convDirection == 1,
                            onClick = { convDirection = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("Hicri → Miladi") }
                        )
                    }

                    if (convDirection == 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IntDateField(Modifier.weight(1f), "Gün (1-31)", gDay) { gDay = it }
                            IntDateField(Modifier.weight(1f), "Ay (1-12)", gMonth) { gMonth = it }
                            IntDateField(Modifier.weight(1.2f), "Yıl", gYear) { gYear = it }
                        }
                        val parsedYear = gYear.toIntOrNull()?.takeIf { it in 1900..2200 }
                        val parsedMonth = gMonth.toIntOrNull()?.takeIf { it in 1..12 }
                        val parsedDay = gDay.toIntOrNull()?.takeIf { it in 1..31 }
                        val parsed = if (parsedYear != null && parsedMonth != null && parsedDay != null) {
                            runCatching { LocalDate.of(parsedYear, parsedMonth, parsedDay) }.getOrNull()
                        } else null

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (parsed != null) {
                                    val hijri = HijriCalendarConverter.gregorianToHijri(parsed)
                                    Text(
                                        text = hijri.formatTurkish(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = parsed.format(fullDateFmt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "Geçerli bir Miladi tarih girin (1900-2200)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IntDateField(Modifier.weight(1f), "Hicri Gün (1-30)", hDay) { hDay = it }
                            IntDateField(Modifier.weight(1.2f), "Hicri Yıl", hYear) { hYear = it }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(HijriCalendarConverter.HIJRI_MONTHS_TR) { idx, name ->
                                FilterChip(
                                    selected = hMonth == idx + 1,
                                    onClick = { hMonth = idx + 1 },
                                    label = { Text("${idx + 1}. $name") }
                                )
                            }
                        }
                        val validHYear = hYear.toIntOrNull()?.takeIf { it in 1200..1700 }
                        val validHDay = hDay.toIntOrNull()?.takeIf { it in 1..30 }
                        val converted = if (validHYear != null && validHDay != null) {
                            runCatching {
                                HijriCalendarConverter.hijriToGregorian(
                                    year = validHYear,
                                    month = hMonth,
                                    day = validHDay
                                )
                            }.getOrNull()
                        } else null

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (converted != null && validHYear != null && validHDay != null) {
                                    Text(
                                        text = converted.format(fullDateFmt),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "$validHDay ${HijriCalendarConverter.monthNameTr(hMonth)} $validHYear Hicrî",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center
                                    )
                                } else {
                                    Text(
                                        text = "Geçerli bir Hicri tarih girin (1200-1700)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun DecimalField(
    modifier: Modifier,
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val clean = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(12)
            onValueChange(clean)
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
private fun IntDateField(
    modifier: Modifier,
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(4)) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
        shape = RoundedCornerShape(12.dp)
    )
}

private fun parseDecimalTr(raw: String): Double =
    ZekatCalculator.parseTurkishAmount(raw)

private fun formatTl(amount: Double, locale: Locale): String =
    String.format(locale, "%,.0f ₺", amount)

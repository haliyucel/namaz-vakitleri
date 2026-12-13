package com.namazvakti.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.namazvakti.app.data.DailyDhikrItem
import com.namazvakti.app.data.EsmaItem
import com.namazvakti.app.data.IslamicLibraryData
import com.namazvakti.app.data.PrayerRecitation
import com.namazvakti.app.data.TesbihatStep
import com.namazvakti.app.model.PrayerType
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import java.util.Locale

/**
 * Dualar & Zikir sub-tab inside RehberScreen:
 * 0 = Namaz Duaları
 * 1 = Kısa Sureler
 * 2 = Namaz Sonrası Tesbihat (vakte göre)
 * 3 = Sabah-Akşam Zikirleri
 * 4 = 99 Esmaü'l-Hüsna
 */
@Composable
fun PrayersAndDhikrTab() {
    var section by remember { mutableIntStateOf(0) }
    var selectedTesbihatPrayer by remember { mutableStateOf(PrayerType.IMSAK) }
    var esmaQuery by remember { mutableStateOf("") }

    val tesbihatCounts = remember { mutableStateMapOf<String, Int>() }
    val dhikrCounts = remember { mutableStateMapOf<String, Int>() }
    val trLocale = remember { Locale("tr", "TR") }

    val sectionLabels = listOf(
        "Namaz Duaları",
        "Kısa Sureler",
        "Tesbihat",
        "Sabah-Akşam",
        "Esmaü'l-Hüsna"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(sectionLabels.size) { idx ->
                FilterChip(
                    selected = section == idx,
                    onClick = { section = idx },
                    label = { Text(sectionLabels[idx]) }
                )
            }
        }

        when (section) {
            0 -> RecitationList(items = IslamicLibraryData.namazDualari)
            1 -> RecitationList(items = IslamicLibraryData.kisaSureler)
            2 -> {
                val steps = remember(selectedTesbihatPrayer) {
                    IslamicLibraryData.tesbihatForPrayer(selectedTesbihatPrayer)
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Vakte Göre Namaz Sonrası Tesbihat",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(PrayerType.ADHAN_PRAYERS) { prayer ->
                                    val label = if (prayer == PrayerType.IMSAK) "Sabah" else prayer.displayName
                                    FilterChip(
                                        selected = selectedTesbihatPrayer == prayer,
                                        onClick = { selectedTesbihatPrayer = prayer },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                    items(steps, key = { "${selectedTesbihatPrayer.name}_${it.order}" }) { step ->
                        val key = "${selectedTesbihatPrayer.name}_${step.order}"
                        val current = tesbihatCounts[key] ?: 0
                        TesbihatStepCard(
                            step = step,
                            count = current,
                            onIncrement = {
                                tesbihatCounts[key] = (current + 1).coerceAtMost(step.targetCount)
                            },
                            onReset = { tesbihatCounts[key] = 0 }
                        )
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(IslamicLibraryData.morningEveningDhikrs, key = { it.id }) { dhikr ->
                        val count = dhikrCounts[dhikr.id] ?: 0
                        DailyDhikrCard(
                            item = dhikr,
                            count = count,
                            onIncrement = {
                                dhikrCounts[dhikr.id] = (count + 1).coerceAtMost(dhikr.targetCount)
                            },
                            onReset = { dhikrCounts[dhikr.id] = 0 }
                        )
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }

            4 -> {
                val filteredEsma = remember(esmaQuery) {
                    val q = esmaQuery.trim().lowercase(trLocale)
                    if (q.isEmpty()) IslamicLibraryData.esmaulHusna
                    else IslamicLibraryData.esmaulHusna.filter {
                        it.nameTr.lowercase(trLocale).contains(q) ||
                            it.meaningTr.lowercase(trLocale).contains(q) ||
                            it.number.toString() == q
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = esmaQuery,
                            onValueChange = { esmaQuery = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("99 Esmaü'l-Hüsna içinde ara...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (esmaQuery.isNotEmpty()) {
                                    IconButton(onClick = { esmaQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                    items(filteredEsma, key = { it.number }) { esma ->
                        EsmaRowCard(esma = esma)
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun RecitationList(items: List<PrayerRecitation>) {
    var expandedId by remember(items) { mutableStateOf<String?>(items.firstOrNull()?.id) }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.id }) { item ->
            val expanded = expandedId == item.id
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = if (expanded) BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)) else null
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedId = if (expanded) null else item.id },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null
                        )
                    }

                    AnimatedVisibility(visible = expanded) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = item.arabic,
                                    fontSize = 21.sp,
                                    lineHeight = 34.sp,
                                    textAlign = TextAlign.End,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                )
                            }
                            Text(
                                text = "Okunuşu",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = item.transliteration,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Anlamı (Meal)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                            Text(
                                text = item.translation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = {
                                        val shareText = "${item.title}\n\n${item.arabic}\n\nOkunuşu:\n${item.transliteration}\n\nAnlamı:\n${item.translation}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(intent, "Paylaş"))
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Paylaş",
                                        tint = MaterialTheme.colorScheme.primary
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
private fun TesbihatStepCard(
    step: TesbihatStep,
    count: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val done = count >= step.targetCount

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (done) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${step.order}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = step.countLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (done) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Tamamlandı",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = step.arabic,
                fontSize = 19.sp,
                lineHeight = 30.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = step.transliteration,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = step.meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(
                            if (count + 1 >= step.targetCount) HapticFeedbackType.LongPress
                            else HapticFeedbackType.TextHandleMove
                        )
                        onIncrement()
                    }
                ) {
                    Text(if (done) "Tamamlandı ($count/${step.targetCount})" else "Say ($count / ${step.targetCount})")
                }
                if (count > 0) {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyDhikrCard(
    item: DailyDhikrItem,
    count: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val done = count >= item.targetCount

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surface
        ),
        border = if (done) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.timing} • Tavsiye: ${item.targetCount} defa",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (done) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = item.arabic,
                fontSize = 19.sp,
                lineHeight = 31.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = item.transliteration,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = item.meaning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        haptic.performHapticFeedback(
                            if (count + 1 >= item.targetCount) HapticFeedbackType.LongPress
                            else HapticFeedbackType.TextHandleMove
                        )
                        onIncrement()
                    }
                ) {
                    Text(if (done) "Tamam ($count/${item.targetCount})" else "Oku / Say ($count / ${item.targetCount})")
                }
                if (count > 0) {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EsmaRowCard(esma: EsmaItem) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${esma.number}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = esma.nameTr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = esma.meaningTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = esma.arabic,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

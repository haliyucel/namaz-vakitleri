package com.namazvakti.app.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.namazvakti.app.data.NearbyMosque
import com.namazvakti.app.data.NearbyMosquesRepository
import com.namazvakti.app.data.OsmTileMath
import com.namazvakti.app.domain.QiblaCalculator
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.EmeraldLight
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 100% Native In-App "Yakındaki Camiler" menu with:
 * - Interactive cached OpenStreetMap street tile map (pan, zoom, tap mosque pins, offline radar fallback)
 * - Distance-sorted searchable mosque list
 * - Live in-app Mosque Direction Compass ("Camiye Yönel") using device orientation sensor
 * - Zero dependency on Google Maps or external redirects
 */
@Composable
fun NearbyMosquesDialog(
    location: LocationInfo,
    mosquesRepository: NearbyMosquesRepository,
    isDetectingGps: Boolean,
    onRequestGpsRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trLocale = remember { Locale("tr", "TR") }

    var radiusMeters by remember { mutableIntStateOf(2000) }
    var fullMapMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var sourceNote by remember { mutableStateOf("") }
    var mosques by remember { mutableStateOf<List<NearbyMosque>>(emptyList()) }
    var selectedMosqueId by remember { mutableStateOf<String?>(null) }
    var showMosqueCompass by remember { mutableStateOf(false) }

    // Map viewport state
    var mapCenterLat by remember(location.latitude, location.longitude) { mutableDoubleStateOf(location.latitude) }
    var mapCenterLon by remember(location.latitude, location.longitude) { mutableDoubleStateOf(location.longitude) }
    var mapZoom by remember { mutableIntStateOf(15) }

    fun loadMosques(forceRefresh: Boolean) {
        scope.launch {
            isLoading = true
            errorMessage = null
            val res = mosquesRepository.findNearbyMosques(
                latitude = location.latitude,
                longitude = location.longitude,
                radiusMeters = radiusMeters,
                countryCode = location.countryCode,
                forceRefresh = forceRefresh
            )
            res.onSuccess { data ->
                mosques = data.mosques
                sourceNote = data.sourceNote
                if (selectedMosqueId == null || data.mosques.none { it.id == selectedMosqueId }) {
                    selectedMosqueId = data.mosques.firstOrNull()?.id
                }
            }.onFailure { err ->
                errorMessage = err.message ?: "Camiler yüklenemedi."
            }
            isLoading = false
        }
    }

    LaunchedEffect(location.latitude, location.longitude, radiusMeters) {
        mapCenterLat = location.latitude
        mapCenterLon = location.longitude
        mapZoom = when (radiusMeters) {
            1000 -> 15
            2000 -> 14
            5000 -> 13
            else -> 12
        }
        loadMosques(forceRefresh = false)
    }

    val filteredMosques = remember(mosques, searchQuery) {
        val q = searchQuery.trim().lowercase(trLocale)
        if (q.isBlank()) {
            mosques
        } else {
            mosques.filter {
                it.name.lowercase(trLocale).contains(q) ||
                    it.address.lowercase(trLocale).contains(q)
            }
        }
    }

    val selectedMosque = remember(mosques, selectedMosqueId) {
        mosques.firstOrNull { it.id == selectedMosqueId } ?: mosques.firstOrNull()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Emerald Header Bar
                Surface(color = EmeraldDeep) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = GoldSoft
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Yakındaki Camiler",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                val countSuffix = if (mosques.isNotEmpty()) " • ${mosques.size} cami" else ""
                                Text(
                                    text = "${location.displayTitle}$countSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onRequestGpsRefresh,
                                enabled = !isDetectingGps
                            ) {
                                if (isDetectingGps) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = GoldSoft,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.GpsFixed,
                                        contentDescription = "GPS konumunu yenile",
                                        tint = GoldSoft
                                    )
                                }
                            }
                            IconButton(
                                onClick = { loadMosques(forceRefresh = true) },
                                enabled = !isLoading
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Camileri yenile",
                                    tint = Color.White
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

                        // Radius & Map Size Controls
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val radii = listOf(1000 to "1 km", 2000 to "2 km", 5000 to "5 km", 10000 to "10 km")
                            items(radii.size) { idx ->
                                val (r, label) = radii[idx]
                                FilterChip(
                                    selected = radiusMeters == r,
                                    onClick = { radiusMeters = r },
                                    label = { Text(label) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = fullMapMode,
                                    onClick = { fullMapMode = !fullMapMode },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(if (fullMapMode) "Listeyi Göster" else "Tam Harita") }
                                )
                            }
                        }
                    }
                }

                // 2. Native Interactive In-App Street Map
                val mapModifier = if (fullMapMode) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                }
                Box(modifier = mapModifier) {
                    InAppOsmMap(
                        context = context,
                        userLat = location.latitude,
                        userLon = location.longitude,
                        centerLat = mapCenterLat,
                        centerLon = mapCenterLon,
                        zoom = mapZoom,
                        mosques = filteredMosques,
                        selectedMosque = selectedMosque,
                        onPan = { newLat, newLon ->
                            mapCenterLat = newLat
                            mapCenterLon = newLon
                        },
                        onSelectMosque = { mosque ->
                            selectedMosqueId = mosque.id
                            mapCenterLat = mosque.latitude
                            mapCenterLon = mosque.longitude
                        }
                    )

                    // Map Zoom & Recenter Overlay Controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { mapZoom = (mapZoom + 1).coerceAtMost(18) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Yakınlaştır", modifier = Modifier.size(18.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { mapZoom = (mapZoom - 1).coerceAtLeast(11) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Uzaklaştır", modifier = Modifier.size(18.dp))
                        }
                        FilledTonalIconButton(
                            onClick = {
                                mapCenterLat = location.latitude
                                mapCenterLon = location.longitude
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = "Konumuma dön", modifier = Modifier.size(18.dp))
                        }
                    }

                    // Attribution / Source Pill
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = if (sourceNote.isNotBlank()) "© OpenStreetMap • $sourceNote" else "© OpenStreetMap",
                            color = Color.White,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (isLoading) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EmeraldDeep.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = GoldSoft,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Yakındaki camiler aranıyor...",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // 3. Selected Mosque Detail Card + Built-in Live Compass ("Camiye Yönel")
                if (selectedMosque != null) {
                    SelectedMosqueBanner(
                        mosque = selectedMosque,
                        userLat = location.latitude,
                        userLon = location.longitude,
                        compassExpanded = showMosqueCompass,
                        onToggleCompass = { showMosqueCompass = !showMosqueCompass },
                        onFocusOnMap = {
                            mapCenterLat = selectedMosque.latitude
                            mapCenterLon = selectedMosque.longitude
                            if (mapZoom < 16) mapZoom = 16
                        }
                    )
                }

                // 4. Searchable Distance-Ranked Mosque List
                if (!fullMapMode) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            placeholder = { Text("Cami adı veya mahalle ara...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                                    }
                                }
                            }
                        )

                        if (errorMessage != null && filteredMosques.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilledTonalButton(onClick = { loadMosques(forceRefresh = true) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Tekrar Dene")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(filteredMosques, key = { _, m -> m.id }) { idx, mosque ->
                                    val isSelected = selectedMosque?.id == mosque.id
                                    MosqueListCard(
                                        rank = idx + 1,
                                        mosque = mosque,
                                        isSelected = isSelected,
                                        onClick = {
                                            selectedMosqueId = mosque.id
                                            mapCenterLat = mosque.latitude
                                            mapCenterLon = mosque.longitude
                                            if (mapZoom < 15) mapZoom = 15
                                        }
                                    )
                                }
                                item { Spacer(Modifier.height(10.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedMosqueBanner(
    mosque: NearbyMosque,
    userLat: Double,
    userLon: Double,
    compassExpanded: Boolean,
    onToggleCompass: () -> Unit,
    onFocusOnMap: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        border = BorderStroke(1.dp, GoldAccent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFocusOnMap() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = GoldSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mosque.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val infoLine = buildString {
                        append(NearbyMosquesRepository.formatDistanceTr(mosque.distanceMeters))
                        append(" • ~${mosque.walkingMinutes} dk yürüme • ${mosque.bearingDegrees.roundToInt()}° ${mosque.cardinalTr}")
                    }
                    Text(
                        text = infoLine,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (mosque.address.isNotBlank()) {
                        Text(
                            text = mosque.address,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onToggleCompass,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (compassExpanded) "Gizle" else "Yönel", style = MaterialTheme.typography.labelMedium)
                }
            }

            AnimatedVisibility(visible = compassExpanded) {
                LiveMosqueCompassStrip(
                    mosque = mosque,
                    userLat = userLat,
                    userLon = userLon
                )
            }
        }
    }
}

@Composable
private fun LiveMosqueCompassStrip(
    mosque: NearbyMosque,
    userLat: Double,
    userLon: Double
) {
    val context = LocalContext.current
    var trueHeading by remember { mutableDoubleStateOf(0.0) }
    var hasSensor by remember { mutableStateOf(true) }

    val declination = remember(userLat, userLon) {
        runCatching {
            GeomagneticField(userLat.toFloat(), userLon.toFloat(), 0f, System.currentTimeMillis()).declination.toDouble()
        }.getOrDefault(0.0)
    }

    DisposableEffect(context, declination) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotSensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor == null) {
            hasSensor = false
            return@DisposableEffect onDispose {}
        }
        hasSensor = true
        val rotMatrix = FloatArray(9)
        val orient = FloatArray(3)
        var sSin = 0.0
        var sCos = 1.0
        var init = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                    SensorManager.getOrientation(rotMatrix, orient)
                    val trueDeg = ((Math.toDegrees(orient[0].toDouble()) + declination) % 360.0 + 360.0) % 360.0
                    val rad = Math.toRadians(trueDeg)
                    if (!init) {
                        sSin = sin(rad)
                        sCos = cos(rad)
                        init = true
                    } else {
                        sSin = sSin * 0.84 + sin(rad) * 0.16
                        sCos = sCos * 0.84 + cos(rad) * 0.16
                    }
                    trueHeading = (Math.toDegrees(atan2(sSin, sCos)) + 360.0) % 360.0
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val diff = QiblaCalculator.signedAngleDifference(trueHeading, mosque.bearingDegrees)
    val aligned = hasSensor && abs(diff) <= 8.0

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(56.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 3.dp.toPx()
                drawCircle(
                    color = if (aligned) Color(0xFF4ADE80) else GoldSoft,
                    radius = r,
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
                val arrowAngle = if (hasSensor) diff.toFloat() else mosque.bearingDegrees.toFloat()
                rotate(degrees = arrowAngle, pivot = c) {
                    val arrow = Path().apply {
                        moveTo(c.x, c.y - r * 0.72f)
                        lineTo(c.x - 7.dp.toPx(), c.y + r * 0.35f)
                        lineTo(c.x, c.y + r * 0.14f)
                        lineTo(c.x + 7.dp.toPx(), c.y + r * 0.35f)
                        close()
                    }
                    drawPath(arrow, color = if (aligned) Color(0xFF4ADE80) else GoldSoft)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        !hasSensor -> "${mosque.bearingDegrees.roundToInt()}° ${mosque.cardinalTr} yönünde"
                        aligned -> "Cami Yönündesiniz!"
                        diff > 0 -> "${diff.roundToInt()}° sağa dönün"
                        else -> "${abs(diff).roundToInt()}° sola dönün"
                    },
                    color = if (aligned) Color(0xFF4ADE80) else GoldSoft,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${NearbyMosquesRepository.formatDistanceTr(mosque.distanceMeters)} mesafe • ~${mosque.walkingMinutes} dk yürüme (${mosque.cardinalTr})",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun MosqueListCard(
    rank: Int,
    mosque: NearbyMosque,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.5.dp,
            color = if (isSelected) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) GoldSoft else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mosque.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (mosque.address.isNotBlank()) {
                    Text(
                        text = mosque.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "~${mosque.walkingMinutes} dk • ${mosque.cardinalTr} (${mosque.bearingDegrees.roundToInt()}°)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = NearbyMosquesRepository.formatDistanceTr(mosque.distanceMeters),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun InAppOsmMap(
    context: Context,
    userLat: Double,
    userLon: Double,
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    mosques: List<NearbyMosque>,
    selectedMosque: NearbyMosque?,
    onPan: (Double, Double) -> Unit,
    onSelectMosque: (NearbyMosque) -> Unit
) {
    val tilePx = 256
    val tiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val pendingKeys = remember { mutableSetOf<String>() }
    var canvasSize by remember { mutableStateOf(IntSize(800, 500)) }

    val (centerTileX, centerTileY) = remember(centerLat, centerLon, zoom) {
        OsmTileMath.latLonToTileFractional(centerLat, centerLon, zoom)
    }

    val maxTileIndex = (1 shl zoom) - 1
    val halfTilesX = ceil((canvasSize.width / 2f) / tilePx).toInt() + 1
    val halfTilesY = ceil((canvasSize.height / 2f) / tilePx).toInt() + 1
    val minTx = floor(centerTileX).toInt() - halfTilesX
    val maxTx = floor(centerTileX).toInt() + halfTilesX
    val minTy = (floor(centerTileY).toInt() - halfTilesY).coerceIn(0, maxTileIndex)
    val maxTy = (floor(centerTileY).toInt() + halfTilesY).coerceIn(0, maxTileIndex)

    // Load visible tiles asynchronously with disk cache in cacheDir/osm_tiles
    LaunchedEffect(zoom, minTx, maxTx, minTy, maxTy) {
        val tileCount = 1 shl zoom
        val toFetch = mutableListOf<Triple<Int, Int, Int>>()
        for (ty in minTy..maxTy) {
            for (txRaw in minTx..maxTx) {
                val tx = ((txRaw % tileCount) + tileCount) % tileCount
                val key = "$zoom/$tx/$ty"
                if (!tiles.containsKey(key) && pendingKeys.add(key)) {
                    toFetch.add(Triple(zoom, tx, ty))
                }
            }
        }
        for ((z, tx, ty) in toFetch) {
            launch(Dispatchers.IO) {
                val key = "$z/$tx/$ty"
                val bmp = loadOrDownloadTile(context, z, tx, ty)
                withContext(Dispatchers.Main) {
                    if (bmp != null) {
                        if (tiles.size > 96) {
                            tiles.keys.firstOrNull()?.let { tiles.remove(it) }
                        }
                        tiles[key] = bmp
                    }
                    pendingKeys.remove(key)
                }
            }
        }
    }

    fun latLonToScreen(lat: Double, lon: Double, w: Float, h: Float): Offset {
        val (tx, ty) = OsmTileMath.latLonToTileFractional(lat, lon, zoom)
        val sx = w / 2f + ((tx - centerTileX) * tilePx).toFloat()
        val sy = h / 2f + ((ty - centerTileY) * tilePx).toFloat()
        return Offset(sx, sy)
    }

    val latestCenterLat by rememberUpdatedState(centerLat)
    val latestCenterLon by rememberUpdatedState(centerLon)
    val latestZoom by rememberUpdatedState(zoom)
    val latestMosques by rememberUpdatedState(mosques)
    val latestOnPan by rememberUpdatedState(onPan)
    val latestOnSelectMosque by rememberUpdatedState(onSelectMosque)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF10241D))
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val z = latestZoom
                    val (curX, curY) = OsmTileMath.latLonToTileFractional(latestCenterLat, latestCenterLon, z)
                    val nextX = curX - dragAmount.x / tilePx.toDouble()
                    val nextY = (curY - dragAmount.y / tilePx.toDouble()).coerceIn(0.0, 2.0.pow(z))
                    val (nLat, nLon) = OsmTileMath.tileFractionalToLatLon(nextX, nextY, z)
                    latestOnPan(nLat, nLon)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val w = canvasSize.width.toFloat()
                    val h = canvasSize.height.toFloat()
                    val z = latestZoom
                    val (cX, cY) = OsmTileMath.latLonToTileFractional(latestCenterLat, latestCenterLon, z)
                    fun ptOf(m: NearbyMosque): Offset {
                        val (tx, ty) = OsmTileMath.latLonToTileFractional(m.latitude, m.longitude, z)
                        return Offset(w / 2f + ((tx - cX) * tilePx).toFloat(), h / 2f + ((ty - cY) * tilePx).toFloat())
                    }
                    val hit = latestMosques.minByOrNull { m ->
                        val p = ptOf(m)
                        hypot((p.x - tapOffset.x).toDouble(), (p.y - tapOffset.y).toDouble())
                    }
                    if (hit != null) {
                        val p = ptOf(hit)
                        val distPx = hypot((p.x - tapOffset.x).toDouble(), (p.y - tapOffset.y).toDouble())
                        if (distPx <= 42.dp.toPx()) {
                            latestOnSelectMosque(hit)
                        }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val tileCount = 1 shl zoom

        // 1. Draw loaded map tiles (or offline radar grid if tiles haven't loaded)
        var drewAnyTile = false
        for (ty in minTy..maxTy) {
            for (txRaw in minTx..maxTx) {
                val tx = ((txRaw % tileCount) + tileCount) % tileCount
                val bmp = tiles["$zoom/$tx/$ty"] ?: continue
                drewAnyTile = true
                val left = (w / 2f + (txRaw - centerTileX) * tilePx).roundToInt()
                val top = (h / 2f + (ty - centerTileY) * tilePx).roundToInt()
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(tilePx + 1, tilePx + 1)
                )
            }
        }

        val userPt = latLonToScreen(userLat, userLon, w, h)

        if (!drewAnyTile) {
            // Crisp offline radar fallback circles around user
            val gridColor = Color.White.copy(alpha = 0.14f)
            listOf(60.dp.toPx(), 120.dp.toPx(), 180.dp.toPx()).forEach { r ->
                drawCircle(color = gridColor, radius = r, center = userPt, style = Stroke(1.dp.toPx()))
            }
            drawLine(gridColor, Offset(userPt.x, 0f), Offset(userPt.x, h), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(0f, userPt.y), Offset(w, userPt.y), strokeWidth = 1.dp.toPx())
        }

        // 2. Dotted line from user to selected mosque
        if (selectedMosque != null) {
            val selPt = latLonToScreen(selectedMosque.latitude, selectedMosque.longitude, w, h)
            drawLine(
                color = EmeraldPrimary,
                start = userPt,
                end = selPt,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        }

        // 3. Draw all mosque markers (selected mosque drawn last on top!)
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 11.dp.toPx()
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val bgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.argb(220, 12, 66, 48)
            isAntiAlias = true
        }

        mosques.forEach { m ->
            if (m.id == selectedMosque?.id) return@forEach
            val pt = latLonToScreen(m.latitude, m.longitude, w, h)
            if (pt.x < -30f || pt.x > w + 30f || pt.y < -30f || pt.y > h + 30f) return@forEach
            drawCircle(color = Color.White, radius = 9.dp.toPx(), center = pt)
            drawCircle(color = EmeraldPrimary, radius = 7.dp.toPx(), center = pt)
            drawCircle(color = GoldSoft, radius = 2.6.dp.toPx(), center = pt)
        }

        // 4. User location blue pulsing dot
        drawCircle(color = Color(0xFF2563EB).copy(alpha = 0.25f), radius = 15.dp.toPx(), center = userPt)
        drawCircle(color = Color.White, radius = 8.5.dp.toPx(), center = userPt)
        drawCircle(color = Color(0xFF2563EB), radius = 6.dp.toPx(), center = userPt)

        // 5. Selected mosque highlighted gold-halo pin + floating title pill
        if (selectedMosque != null) {
            val selPt = latLonToScreen(selectedMosque.latitude, selectedMosque.longitude, w, h)
            drawCircle(color = GoldAccent.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = selPt)
            drawCircle(color = GoldAccent, radius = 11.5.dp.toPx(), center = selPt)
            drawCircle(color = EmeraldDeep, radius = 8.5.dp.toPx(), center = selPt)
            drawCircle(color = GoldSoft, radius = 3.5.dp.toPx(), center = selPt)

            val shortName = selectedMosque.name.take(24)
            val tw = labelPaint.measureText(shortName)
            val padH = 8.dp.toPx()
            val pillH = 20.dp.toPx()
            val pillLeft = (selPt.x - tw / 2f - padH).coerceIn(6f, (w - tw - padH * 2f - 6f).coerceAtLeast(6f))
            val pillTop = (selPt.y - 38.dp.toPx()).coerceIn(6f, h - pillH - 6f)
            val rect = android.graphics.RectF(pillLeft, pillTop, pillLeft + tw + padH * 2f, pillTop + pillH)
            drawContext.canvas.nativeCanvas.drawRoundRect(rect, 10f, 10f, bgPaint)
            drawContext.canvas.nativeCanvas.drawText(shortName, rect.centerX(), rect.bottom - 5.dp.toPx(), labelPaint)
        }
    }
}

private fun loadOrDownloadTile(context: Context, z: Int, x: Int, y: Int): ImageBitmap? {
    val tileDir = File(context.cacheDir, "osm_tiles/$z/$x")
    val tileFile = File(tileDir, "$y.png")
    if (tileFile.exists() && tileFile.length() > 100L) {
        val cached = runCatching { BitmapFactory.decodeFile(tileFile.absolutePath)?.asImageBitmap() }.getOrNull()
        if (cached != null) return cached
    }

    val urls = listOf(
        "https://a.basemaps.cartocdn.com/rastertiles/voyager/$z/$x/$y.png",
        "https://tile.openstreetmap.org/$z/$x/$y.png"
    )
    for (u in urls) {
        val bytes = runCatching {
            val conn = (URL(u).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("User-Agent", NearbyMosquesRepository.USER_AGENT)
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                conn.inputStream.use { it.readBytes() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()

        if (bytes != null && bytes.size > 100) {
            val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
            if (bmp != null) {
                runCatching {
                    tileDir.mkdirs()
                    tileFile.writeBytes(bytes)
                }
                return bmp
            }
        }
    }
    return null
}

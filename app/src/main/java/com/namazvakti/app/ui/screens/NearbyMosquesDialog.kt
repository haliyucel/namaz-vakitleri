package com.namazvakti.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.namazvakti.app.data.LocationRepository
import com.namazvakti.app.data.NearbyMosque
import com.namazvakti.app.data.NearbyMosquesRepository
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Opens Google Maps directly with [mosque] set as the navigation destination.
 * Falls back cleanly to a labeled geo URI or browser Google Maps if Maps app is absent.
 */
fun openMosqueInGoogleMaps(context: Context, mosque: NearbyMosque) {
    val lat = String.format(Locale.US, "%.6f", mosque.latitude)
    val lon = String.format(Locale.US, "%.6f", mosque.longitude)
    val encodedName = Uri.encode(mosque.name)

    val directionsUri = Uri.parse(
        "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon&travelmode=walking"
    )
    val mapsAppIntent = Intent(Intent.ACTION_VIEW, directionsUri).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(mapsAppIntent)
    }.onFailure {
        val geoUri = Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedName)")
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, geoUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, directionsUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}

/**
 * Clean, full-screen list-based "Yakındaki Camiler" menu with proper system bar insets:
 * - Automatically locks onto live device GPS (Fused -> Network -> GPS) when permission is granted
 * - Ranks nearby mosques by distance & walking duration
 * - Selecting a mosque and tapping "Git" opens Google Maps with that mosque as the target destination
 */
@Composable
fun NearbyMosquesDialog(
    location: LocationInfo,
    locationRepository: LocationRepository,
    mosquesRepository: NearbyMosquesRepository,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val trLocale = remember { Locale("tr", "TR") }

    var activeLat by remember { mutableStateOf(location.latitude) }
    var activeLon by remember { mutableStateOf(location.longitude) }
    var usingLiveGps by remember { mutableStateOf(false) }
    var isLocatingGps by remember { mutableStateOf(false) }
    var gpsStatusNote by remember { mutableStateOf<String?>(null) }

    var radiusMeters by remember { mutableIntStateOf(2000) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoadingMosques by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var sourceNote by remember { mutableStateOf("") }
    var mosques by remember { mutableStateOf<List<NearbyMosque>>(emptyList()) }
    var selectedMosqueId by remember { mutableStateOf<String?>(null) }
    var activeCountryCode by remember(location) { mutableStateOf(location.countryCode) }
    var fetchJob by remember { mutableStateOf<Job?>(null) }
    var gpsJob by remember { mutableStateOf<Job?>(null) }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    fun fetchMosques(
        lat: Double,
        lon: Double,
        radius: Int,
        forceRefresh: Boolean,
        countryCode: String = activeCountryCode
    ) {
        fetchJob?.cancel()
        lateinit var launched: Job
        launched = scope.launch {
            isLoadingMosques = true
            errorMessage = null
            try {
                val res = mosquesRepository.findNearbyMosques(
                    latitude = lat,
                    longitude = lon,
                    radiusMeters = radius,
                    countryCode = countryCode,
                    forceRefresh = forceRefresh
                )
                res.onSuccess { data ->
                    mosques = data.mosques
                    sourceNote = data.sourceNote
                    if (data.effectiveRadiusMeters != radius) {
                        radiusMeters = data.effectiveRadiusMeters
                    }
                    if (selectedMosqueId == null || data.mosques.none { it.id == selectedMosqueId }) {
                        selectedMosqueId = data.mosques.firstOrNull()?.id
                    }
                }.onFailure { err ->
                    mosques = emptyList()
                    errorMessage = err.message ?: "Camiler yüklenemedi."
                }
            } finally {
                if (fetchJob === launched) {
                    isLoadingMosques = false
                }
            }
        }
        fetchJob = launched
    }

    fun acquireLiveGpsAndLoad(forceMosqueRefresh: Boolean) {
        gpsJob?.cancel()
        fetchJob?.cancel()
        lateinit var launched: Job
        launched = scope.launch {
            isLocatingGps = true
            gpsStatusNote = null
            try {
                val gpsRes = locationRepository.acquireLiveCoordinates()
                gpsRes.onSuccess { (lat, lon) ->
                    activeLat = lat
                    activeLon = lon
                    usingLiveGps = true
                    gpsStatusNote = null
                    val liveCountry = runCatching {
                        locationRepository.resolveCoordinatesToLocation(lat, lon).countryCode
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: location.countryCode
                    activeCountryCode = liveCountry
                    isLocatingGps = false
                    fetchMosques(lat, lon, radiusMeters, forceRefresh = forceMosqueRefresh, countryCode = liveCountry)
                }.onFailure { err ->
                    usingLiveGps = false
                    activeCountryCode = location.countryCode
                    gpsStatusNote = err.message ?: "Canlı GPS alınamadı; seçili konum kullanılıyor."
                    isLocatingGps = false
                    fetchMosques(activeLat, activeLon, radiusMeters, forceRefresh = forceMosqueRefresh, countryCode = location.countryCode)
                }
            } finally {
                if (gpsJob === launched) {
                    isLocatingGps = false
                }
            }
        }
        gpsJob = launched
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            acquireLiveGpsAndLoad(forceMosqueRefresh = true)
        } else {
            gpsStatusNote = "GPS izni verilmediği için seçili şehir konumu kullanılıyor."
            fetchMosques(activeLat, activeLon, radiusMeters, forceRefresh = false)
        }
    }

    fun requestGpsSearch() {
        if (hasLocationPermission()) {
            acquireLiveGpsAndLoad(forceMosqueRefresh = true)
        } else {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // On first open: immediately use live GPS if permitted, otherwise fall back to saved location
    LaunchedEffect(Unit) {
        if (hasLocationPermission()) {
            acquireLiveGpsAndLoad(forceMosqueRefresh = false)
        } else {
            fetchMosques(activeLat, activeLon, radiusMeters, forceRefresh = false)
        }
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

    val selectedMosque = remember(filteredMosques, selectedMosqueId) {
        filteredMosques.firstOrNull { it.id == selectedMosqueId }
            ?: filteredMosques.firstOrNull()
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = EmeraldDeep) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Title Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Geri",
                                tint = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yakındaki Camiler",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            val subtitle = if (usingLiveGps) {
                                "Canlı GPS Konumunuz (${String.format(Locale.US, "%.4f, %.4f", activeLat, activeLon)})"
                            } else {
                                "Seçili Konum: ${location.displayTitle}"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { fetchMosques(activeLat, activeLon, radiusMeters, forceRefresh = true) },
                            enabled = !isLoadingMosques && !isLocatingGps
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Listeyi yenile",
                                tint = Color.White
                            )
                        }
                    }

                    // Live GPS Button + Radius Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { requestGpsSearch() },
                            enabled = !isLocatingGps,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldAccent,
                                contentColor = Color(0xFF1F1600)
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLocatingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFF1F1600),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Konum Alınıyor...", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Konumumdan Bul", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val radii = listOf(1000 to "1 km", 2000 to "2 km", 5000 to "5 km", 10000 to "10 km")
                            items(radii.size) { idx ->
                                val (r, label) = radii[idx]
                                val selected = radiusMeters == r
                                FilterChip(
                                    selected = selected,
                                    enabled = !isLocatingGps,
                                    onClick = {
                                        radiusMeters = r
                                        fetchMosques(activeLat, activeLon, r, forceRefresh = true)
                                    },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = Color.White.copy(alpha = 0.12f),
                                        labelColor = Color.White,
                                        selectedContainerColor = Color.White,
                                        selectedLabelColor = EmeraldDeep
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = Color.White.copy(alpha = 0.28f),
                                        selectedBorderColor = GoldSoft
                                    )
                                )
                            }
                        }
                    }

                    if (!gpsStatusNote.isNullOrBlank()) {
                        Text(
                            text = gpsStatusNote!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFE082)
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (selectedMosque != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedMosque.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${NearbyMosquesRepository.formatDistanceTr(selectedMosque.distanceMeters)} • ~${selectedMosque.walkingMinutes} dk yürüme • ${selectedMosque.cardinalTr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = { openMosqueInGoogleMaps(context, selectedMosque) },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Navigation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Git", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search field + count status row
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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

            if (mosques.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${filteredMosques.size} cami listeleniyor (en yakından uzağa)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sourceNote.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = sourceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            when {
                isLocatingGps || (isLoadingMosques && mosques.isEmpty()) -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isLocatingGps) "Canlı GPS konumunuz alınıyor..." else "Yakındaki camiler aranıyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                errorMessage != null && filteredMosques.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = { fetchMosques(activeLat, activeLon, radiusMeters, forceRefresh = true) }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tekrar Dene")
                            }
                        }
                    }
                }

                filteredMosques.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aramanızla eşleşen cami bulunamadı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filteredMosques, key = { idx, m -> "${m.id}_$idx" }) { idx, mosque ->
                            val isSelected = selectedMosque?.id == mosque.id
                            MosqueSelectableCard(
                                rank = idx + 1,
                                mosque = mosque,
                                isSelected = isSelected,
                                onSelect = { selectedMosqueId = mosque.id }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosqueSelectableCard(
    rank: Int,
    mosque: NearbyMosque,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 1.6.dp else 0.6.dp,
            color = if (isSelected) GoldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 0.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Seçili",
                            tint = GoldSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = mosque.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (mosque.address.isNotBlank()) {
                    Text(
                        text = mosque.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "~${mosque.walkingMinutes} dk yürüme • ${mosque.cardinalTr} (${mosque.bearingDegrees.roundToInt()}°)",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = NearbyMosquesRepository.formatDistanceTr(mosque.distanceMeters),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) GoldSoft else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

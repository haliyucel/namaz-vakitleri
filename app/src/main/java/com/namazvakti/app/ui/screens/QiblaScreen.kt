package com.namazvakti.app.ui.screens

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.namazvakti.app.domain.QiblaCalculator
import com.namazvakti.app.domain.SolarPosition
import com.namazvakti.app.model.LocationInfo
import com.namazvakti.app.ui.theme.EmeraldDeep
import com.namazvakti.app.ui.theme.EmeraldLight
import com.namazvakti.app.ui.theme.EmeraldPrimary
import com.namazvakti.app.ui.theme.GoldAccent
import com.namazvakti.app.ui.theme.GoldSoft
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(location: LocationInfo) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val qiblaBearing = remember(location.latitude, location.longitude) {
        QiblaCalculator.bearingDegrees(location.latitude, location.longitude)
    }
    val distanceKm = remember(location.latitude, location.longitude) {
        QiblaCalculator.distanceKm(location.latitude, location.longitude)
    }
    val cardinal = remember(qiblaBearing) {
        QiblaCalculator.cardinalDirectionTr(qiblaBearing)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMinute by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000L) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                nowMinute = System.currentTimeMillis() / 60_000L
                delay(30_000L)
            }
        }
    }
    val solarPos = remember(location.latitude, location.longitude, nowMinute) {
        QiblaCalculator.solarPosition(nowMinute * 60_000L, location.latitude, location.longitude)
    }
    val geodesicPoints = remember(location.latitude, location.longitude) {
        QiblaCalculator.geodesicPointsToKaaba(location.latitude, location.longitude, steps = 24)
    }
    val magneticDeclination = remember(location.latitude, location.longitude) {
        runCatching {
            GeomagneticField(
                location.latitude.toFloat(),
                location.longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination.toDouble()
        }.getOrDefault(0.0)
    }

    var trueHeading by remember { mutableDoubleStateOf(0.0) }
    var hasSensorReading by remember { mutableStateOf(false) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM) }
    var hasCompassSensor by remember { mutableStateOf(true) }

    DisposableEffect(context, lifecycleOwner, magneticDeclination) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sm == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
            hasCompassSensor = false
            hasSensorReading = false
            return@DisposableEffect onDispose {}
        }

        hasCompassSensor = true
        val rotMatrix = FloatArray(9)
        val orient = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeo = false
        var smoothSin = 0.0
        var smoothCos = 1.0
        var initialized = false
        var isRegistered = false

        fun updateHeading(magneticAzimuthDeg: Double) {
            val trueDeg = ((magneticAzimuthDeg + magneticDeclination) % 360.0 + 360.0) % 360.0
            val rad = Math.toRadians(trueDeg)
            if (!initialized) {
                smoothSin = sin(rad)
                smoothCos = cos(rad)
                initialized = true
            } else {
                val alpha = 0.14
                smoothSin = smoothSin * (1.0 - alpha) + sin(rad) * alpha
                smoothCos = smoothCos * (1.0 - alpha) + cos(rad) * alpha
            }
            val filtered = (Math.toDegrees(atan2(smoothSin, smoothCos)) + 360.0) % 360.0
            trueHeading = filtered
            hasSensorReading = true
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orient)
                        val az = Math.toDegrees(orient[0].toDouble())
                        updateHeading(az)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                        if (hasGeo && SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotMatrix, orient)
                            updateHeading(Math.toDegrees(orient[0].toDouble()))
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeo = true
                        if (hasGravity && SensorManager.getRotationMatrix(rotMatrix, null, gravity, geomagnetic)) {
                            SensorManager.getOrientation(rotMatrix, orient)
                            updateHeading(Math.toDegrees(orient[0].toDouble()))
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_ACCELEROMETER) return
                sensorAccuracy = accuracy
            }
        }

        fun registerSensors() {
            if (isRegistered) return
            val rotOk = rotationSensor != null &&
                sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            if (rotOk) {
                isRegistered = true
                hasCompassSensor = true
            } else if (accelSensor != null && magSensor != null) {
                val accOk = sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                val magOk = sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
                if (accOk && magOk) {
                    isRegistered = true
                    hasCompassSensor = true
                } else {
                    sm.unregisterListener(listener)
                    isRegistered = false
                    hasCompassSensor = false
                }
            } else {
                isRegistered = false
                hasCompassSensor = false
            }
        }

        fun unregisterSensors() {
            if (isRegistered) {
                sm.unregisterListener(listener)
                isRegistered = false
            }
            hasGravity = false
            hasGeo = false
            initialized = false
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerSensors()
                Lifecycle.Event.ON_PAUSE -> unregisterSensors()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerSensors()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            unregisterSensors()
        }
    }

    val angleDiff = QiblaCalculator.signedAngleDifference(trueHeading, qiblaBearing)
    val isAligned = hasCompassSensor && hasSensorReading && abs(angleDiff) <= 3.0

    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Kıble Pusulası",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${location.displayTitle} • ${location.country}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Alignment Status Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isAligned) EmeraldPrimary else MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = if (isAligned) GoldSoft else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                val hint = when {
                    !hasCompassSensor -> "Bu cihazda manyetik pusula sensörü bulunamadı"
                    !hasSensorReading -> "Pusula sensörü okunuyor..."
                    isAligned -> "Kıble Yönündesiniz!"
                    angleDiff > 0 -> "Telefonu ${angleDiff.roundToInt()}° sağa çevirin"
                    else -> "Telefonu ${abs(angleDiff).roundToInt()}° sola çevirin"
                }
                Text(
                    text = hint,
                    color = if (isAligned) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Compass Canvas
        Box(
            modifier = Modifier.size(300.dp),
            contentAlignment = Alignment.Center
        ) {
            QiblaCompassCanvas(
                trueHeadingDeg = if (hasCompassSensor) trueHeading.toFloat() else 0f,
                qiblaBearingDeg = qiblaBearing.toFloat(),
                sunAzimuthDeg = if (solarPos.isDaylight) solarPos.azimuthDeg.toFloat() else null,
                isAligned = isAligned
            )
        }

        // Stats Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompassStatCard(
                modifier = Modifier.weight(1f),
                title = "Kıble Açısı",
                value = "${qiblaBearing.roundToInt()}° $cardinal"
            )
            CompassStatCard(
                modifier = Modifier.weight(1f),
                title = "Kâbe'ye Mesafe",
                value = String.format(Locale("tr", "TR"), "%,.0f km", distanceKm)
            )
            CompassStatCard(
                modifier = Modifier.weight(1f),
                title = "Mevcut Yön",
                value = if (hasCompassSensor && hasSensorReading) "${trueHeading.roundToInt()}°" else "--"
            )
        }

        // Calibration Hint Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                val accuracyLabel = when (sensorAccuracy) {
                    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "Pusula hassasiyeti: Yüksek."
                    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Pusula hassasiyeti: Orta."
                    else -> "Pusula hassasiyeti düşük! Telefonu havada 8 şeklinde çevirerek kalibre edin."
                }
                Text(
                    text = "$accuracyLabel Telefonu düz tutun ve metal/mıknatıslı kılıflardan uzaklaştırın. Gerçek kuzey sapması (${String.format(Locale.US, "%+.1f°", magneticDeclination)}) otomatik düzeltilir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sun Verification & Geodesic Map Line Card
        QiblaSunAndMapCard(
            location = location,
            qiblaBearing = qiblaBearing,
            cardinal = cardinal,
            solarPos = solarPos,
            geodesicPoints = geodesicPoints,
            onOpenMap = { openQiblaLocationOnMap(context, location) }
        )
    }
}

@Composable
private fun QiblaSunAndMapCard(
    location: LocationInfo,
    qiblaBearing: Double,
    cardinal: String,
    solarPos: SolarPosition,
    geodesicPoints: List<Pair<Double, Double>>,
    onOpenMap: () -> Unit
) {
    val sunCardinal = remember(solarPos.azimuthDeg) {
        QiblaCalculator.cardinalDirectionTr(solarPos.azimuthDeg)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Güneş Doğrulaması ve Kâbe Harita Çizgisi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (solarPos.isDaylight) {
                    "Anlık Güneş Yönü: ${solarPos.azimuthDeg.roundToInt()}° $sunCardinal (Yükseklik: ${solarPos.altitudeDeg.roundToInt()}°). Bina içi manyetik sapma şüphesinde, pusula halkasındaki sarı Güneş işaretinin gökyüzündeki gerçek güneşle aynı yöne baktığını doğrulayın."
                } else {
                    "Güneş şu an ufkun altında (${solarPos.altitudeDeg.roundToInt()}°). Gündüz saatlerinde pusula halkasında canlı Güneş doğrulama işareti görünür."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Offline Geodesic Great-Circle Map Line Canvas
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldDeep,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
            ) {
                GeodesicQiblaMapCanvas(
                    points = geodesicPoints,
                    originLabel = location.district.ifBlank { location.province },
                    bearingLabel = "${qiblaBearing.roundToInt()}° $cardinal"
                )
            }

            FilledTonalButton(
                onClick = onOpenMap,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Haritada Kâbe Yönünü Aç")
            }
        }
    }
}

@Composable
private fun GeodesicQiblaMapCanvas(
    points: List<Pair<Double, Double>>,
    originLabel: String,
    bearingLabel: String
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (points.size < 2) return@Canvas
        val padX = 28.dp.toPx()
        val padY = 26.dp.toPx()
        val drawW = (size.width - padX * 2f).coerceAtLeast(10f)
        val drawH = (size.height - padY * 2f).coerceAtLeast(10f)

        // Subtle coordinate grid
        val gridColor = Color.White.copy(alpha = 0.12f)
        for (i in 1..3) {
            val gx = padX + drawW * i / 4f
            drawLine(gridColor, Offset(gx, padY * 0.5f), Offset(gx, size.height - padY * 0.5f), strokeWidth = 1.dp.toPx())
            val gy = padY + drawH * i / 4f
            drawLine(gridColor, Offset(padX * 0.5f, gy), Offset(size.width - padX * 0.5f, gy), strokeWidth = 1.dp.toPx())
        }

        val minLat = points.minOf { it.first }
        val maxLat = points.maxOf { it.first }
        val minLon = points.minOf { it.second }
        val maxLon = points.maxOf { it.second }
        val midLat = (minLat + maxLat) / 2.0
        val midLon = (minLon + maxLon) / 2.0
        val cosMidLat = cos(Math.toRadians(midLat)).coerceAtLeast(0.2)
        val spanLat = (maxLat - minLat).coerceAtLeast(2.0)
        val spanLonScaled = ((maxLon - minLon) * cosMidLat).coerceAtLeast(2.0)
        val pxPerDeg = minOf(drawW / spanLonScaled, drawH / spanLat)
        val centerX = padX + drawW / 2f
        val centerY = padY + drawH / 2f

        fun toOffset(lat: Double, lon: Double): Offset {
            val dx = ((lon - midLon) * cosMidLat * pxPerDeg).toFloat()
            val dy = (-(lat - midLat) * pxPerDeg).toFloat()
            return Offset(centerX + dx, centerY + dy)
        }

        val offsets = points.map { (lat, lon) -> toOffset(lat, lon) }
        val path = Path().apply {
            moveTo(offsets.first().x, offsets.first().y)
            for (i in 1 until offsets.size) {
                lineTo(offsets[i].x, offsets[i].y)
            }
        }

        drawPath(
            path = path,
            color = GoldSoft,
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
        )

        val origin = offsets.first()
        val kaaba = offsets.last()

        // Origin marker (user)
        drawCircle(color = Color(0xFF4ADE80).copy(alpha = 0.28f), radius = 12.dp.toPx(), center = origin)
        drawCircle(color = Color(0xFF4ADE80), radius = 5.5.dp.toPx(), center = origin)

        // Kaaba marker (Makkah)
        val kSize = 14.dp.toPx()
        drawCircle(color = GoldSoft.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = kaaba)
        drawRect(
            color = Color(0xFF111111),
            topLeft = Offset(kaaba.x - kSize / 2f, kaaba.y - kSize / 2f),
            size = Size(kSize, kSize)
        )
        drawRect(
            color = GoldSoft,
            topLeft = Offset(kaaba.x - kSize / 2f, kaaba.y - kSize / 2f + kSize * 0.25f),
            size = Size(kSize, kSize * 0.2f)
        )

        // Labels (N badge, origin, Kaaba, bearing)
        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 11.dp.toPx()
            isAntiAlias = true
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val goldPaint = android.graphics.Paint(labelPaint).apply {
            color = android.graphics.Color.rgb(245, 215, 130)
        }
        drawContext.canvas.nativeCanvas.drawText("K ↑", size.width - 22.dp.toPx(), 18.dp.toPx(), goldPaint)
        drawContext.canvas.nativeCanvas.drawText("Büyük Daire Hattı • $bearingLabel", size.width / 2f, 18.dp.toPx(), goldPaint)

        val originTextY = if (origin.y < size.height / 2f) origin.y + 22.dp.toPx() else origin.y - 14.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText(
            originLabel.take(16),
            origin.x.coerceIn(48.dp.toPx(), size.width - 48.dp.toPx()),
            originTextY,
            labelPaint
        )

        val kaabaTextY = if (kaaba.y < size.height / 2f) kaaba.y + 24.dp.toPx() else kaaba.y - 16.dp.toPx()
        drawContext.canvas.nativeCanvas.drawText(
            "Kâbe (Mekke)",
            kaaba.x.coerceIn(52.dp.toPx(), size.width - 52.dp.toPx()),
            kaabaTextY,
            goldPaint
        )
    }
}

@Composable
private fun CompassStatCard(modifier: Modifier = Modifier, title: String, value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QiblaCompassCanvas(
    trueHeadingDeg: Float,
    qiblaBearingDeg: Float,
    sunAzimuthDeg: Float?,
    isAligned: Boolean
) {
    val ringColor = if (isAligned) EmeraldLight else GoldAccent
    val dialBg = MaterialTheme.colorScheme.surface
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 14.dp.toPx()

        // Fixed top reference triangle (where top of phone points)
        val topMarker = Path().apply {
            moveTo(center.x, 4.dp.toPx())
            lineTo(center.x - 8.dp.toPx(), 16.dp.toPx())
            lineTo(center.x + 8.dp.toPx(), 16.dp.toPx())
            close()
        }
        drawPath(topMarker, color = ringColor)

        // Outer compass circle
        drawCircle(color = dialBg, radius = radius, center = center)
        drawCircle(
            color = ringColor,
            radius = radius,
            center = center,
            style = Stroke(width = if (isAligned) 5.dp.toPx() else 3.dp.toPx())
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.14f),
            radius = radius * 0.72f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // Rotating compass dial (-trueHeadingDeg so North stays pointing toward physical North)
        rotate(degrees = -trueHeadingDeg, pivot = center) {
            // Degree ticks (every 5°)
            for (deg in 0 until 360 step 5) {
                val rad = deg * PI / 180.0
                val isMajor = deg % 90 == 0
                val isMedium = deg % 30 == 0
                val innerR = when {
                    isMajor -> radius - 18.dp.toPx()
                    isMedium -> radius - 13.dp.toPx()
                    else -> radius - 8.dp.toPx()
                }
                val start = Offset(
                    center.x + (innerR * sin(rad)).toFloat(),
                    center.y - (innerR * cos(rad)).toFloat()
                )
                val end = Offset(
                    center.x + ((radius - 3.dp.toPx()) * sin(rad)).toFloat(),
                    center.y - ((radius - 3.dp.toPx()) * cos(rad)).toFloat()
                )
                drawLine(
                    color = if (deg == 0) Color(0xFFD94A3D) else tickColor.copy(alpha = if (isMajor) 0.9f else 0.45f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Cardinal letters K, D, G, B
            val paint = android.graphics.Paint().apply {
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 15.dp.toPx()
                isFakeBoldText = true
                isAntiAlias = true
            }
            val labelR = radius - 31.dp.toPx()
            val cardinals = listOf("K" to 0.0, "D" to 90.0, "G" to 180.0, "B" to 270.0)
            for ((label, deg) in cardinals) {
                val rad = deg * PI / 180.0
                paint.color = if (label == "K") android.graphics.Color.rgb(217, 74, 61)
                else android.graphics.Color.rgb(90, 110, 102)
                val x = center.x + (labelR * sin(rad)).toFloat()
                val y = center.y - (labelR * cos(rad)).toFloat() + 5.dp.toPx()
                drawContext.canvas.nativeCanvas.drawText(label, x, y, paint)
            }

            // Qibla needle & Kaaba icon rotated to qiblaBearingDeg relative to North
            rotate(degrees = qiblaBearingDeg, pivot = center) {
                // Qibla arrow shaft
                val needlePath = Path().apply {
                    moveTo(center.x, center.y - radius * 0.72f)
                    lineTo(center.x - 10.dp.toPx(), center.y)
                    lineTo(center.x, center.y + radius * 0.22f)
                    lineTo(center.x + 10.dp.toPx(), center.y)
                    close()
                }
                drawPath(
                    path = needlePath,
                    color = if (isAligned) EmeraldLight else GoldAccent
                )

                // Stylized Kaaba cube at tip of Qibla direction
                val kaabaSize = 22.dp.toPx()
                val kaabaTopLeft = Offset(
                    center.x - kaabaSize / 2f,
                    center.y - radius * 0.88f
                )
                drawRect(
                    color = Color(0xFF1A1A1A),
                    topLeft = kaabaTopLeft,
                    size = Size(kaabaSize, kaabaSize)
                )
                // Gold Kiswah band
                drawRect(
                    color = GoldSoft,
                    topLeft = Offset(kaabaTopLeft.x, kaabaTopLeft.y + kaabaSize * 0.28f),
                    size = Size(kaabaSize, kaabaSize * 0.18f)
                )
            }

            // Live daytime Sun verification orb on rotating ring
            if (sunAzimuthDeg != null) {
                val sunRad = sunAzimuthDeg * PI / 180.0
                val sunR = radius - 14.dp.toPx()
                val sunCenter = Offset(
                    center.x + (sunR * sin(sunRad)).toFloat(),
                    center.y - (sunR * cos(sunRad)).toFloat()
                )
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.28f),
                    radius = 12.dp.toPx(),
                    center = sunCenter
                )
                drawCircle(
                    color = Color(0xFFFBBF24),
                    radius = 7.dp.toPx(),
                    center = sunCenter
                )
                drawCircle(
                    color = Color(0xFFFFFBEB),
                    radius = 3.2.dp.toPx(),
                    center = sunCenter
                )
            }
        }

        // Center pivot jewel
        drawCircle(color = EmeraldPrimary, radius = 8.dp.toPx(), center = center)
        drawCircle(color = GoldSoft, radius = 3.5.dp.toPx(), center = center)
    }
}

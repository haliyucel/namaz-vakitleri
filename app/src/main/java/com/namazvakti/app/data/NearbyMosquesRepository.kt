package com.namazvakti.app.data

import android.content.Context
import android.content.SharedPreferences
import com.namazvakti.app.domain.QiblaCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

data class NearbyMosque(
    val id: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int,
    val bearingDegrees: Double,
    val cardinalTr: String,
    val walkingMinutes: Int
)

data class NearbyMosquesResult(
    val mosques: List<NearbyMosque>,
    val effectiveRadiusMeters: Int,
    val fromCache: Boolean,
    val sourceNote: String
)

/**
 * Pure Web Mercator (EPSG:3857) slippy-tile coordinate projection helpers
 * used by the native in-app OpenStreetMap tile renderer.
 */
object OsmTileMath {
    fun latLonToTileFractional(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
        val safeLat = lat.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(zoom)
        val x = (lon + 180.0) / 360.0 * n
        val latRad = Math.toRadians(safeLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
        return x to y
    }

    fun tileFractionalToLatLon(x: Double, y: Double, zoom: Int): Pair<Double, Double> {
        val n = 2.0.pow(zoom)
        val lon = x / n * 360.0 - 180.0
        val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
        val lat = Math.toDegrees(latRad).coerceIn(-85.0511, 85.0511)
        return lat to lon
    }
}

/**
 * Free, API-key-free nearby mosques discovery engine built on OpenStreetMap
 * (fast Nominatim bounded viewbox search + Overpass fallback/enrichment + local offline cache).
 */
class NearbyMosquesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCachedMosques(latitude: Double, longitude: Double, radiusMeters: Int): List<NearbyMosque>? {
        val key = cacheKey(latitude, longitude, radiusMeters)
        val raw = prefs.getString(key, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<NearbyMosque>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val lat = o.getDouble("lat")
                val lon = o.getDouble("lon")
                val dist = computeDistanceMeters(latitude, longitude, lat, lon)
                val bearing = computeBearingDegrees(latitude, longitude, lat, lon)
                list.add(
                    NearbyMosque(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        address = o.optString("address", ""),
                        latitude = lat,
                        longitude = lon,
                        distanceMeters = dist,
                        bearingDegrees = bearing,
                        cardinalTr = QiblaCalculator.cardinalDirectionTr(bearing),
                        walkingMinutes = estimateWalkingMinutes(dist)
                    )
                )
            }
            list.sortedBy { it.distanceMeters }
        }.getOrNull()
    }

    suspend fun findNearbyMosques(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        countryCode: String = "TR",
        forceRefresh: Boolean = false
    ): Result<NearbyMosquesResult> = withContext(Dispatchers.IO) {
        // Check cache across candidate radii so auto-widened results (e.g. 2 km -> 5 km) hit cache too
        val candidateRadii = listOf(radiusMeters, 5000, 10000)
            .filter { it >= radiusMeters }
            .distinct()

        var cachedHit: Pair<Int, List<NearbyMosque>>? = null
        for (r in candidateRadii) {
            val list = getCachedMosques(latitude, longitude, r)
            if (!list.isNullOrEmpty()) {
                cachedHit = r to list
                break
            }
        }
        if (!forceRefresh && cachedHit != null) {
            val (hitRadius, hitList) = cachedHit
            return@withContext Result.success(
                NearbyMosquesResult(
                    mosques = hitList,
                    effectiveRadiusMeters = hitRadius,
                    fromCache = true,
                    sourceNote = if (hitRadius > radiusMeters) {
                        "Kayıtlı liste (${hitRadius / 1000} km)"
                    } else {
                        "Kayıtlı liste"
                    }
                )
            )
        }

        for (searchRadius in candidateRadii) {
            val collected = mutableListOf<NearbyMosque>()

            // 1. Primary fast & resilient source: OpenStreetMap Nominatim bounded viewbox search
            val queries = if (countryCode.equals("TR", ignoreCase = true)) {
                listOf("cami", "mescit")
            } else {
                listOf("mosque", "cami")
            }

            for (q in queries) {
                val hits = fetchFromNominatim(latitude, longitude, searchRadius, q)
                collected.addAll(hits)
                if (collected.size >= 18) break
            }

            // 2. Fast Komoot Photon fallback/enrichment (<400 ms, never rate-limited like Overpass)
            if (collected.size < 10) {
                val photonQ = if (countryCode.equals("TR", ignoreCase = true)) "cami" else "mosque"
                collected.addAll(fetchFromPhoton(latitude, longitude, searchRadius, photonQ))
            }

            // 3. Overpass API fallback/enrichment for unnamed neighborhood mosques
            if (collected.size < 6) {
                collected.addAll(fetchFromOverpassMirrors(latitude, longitude, searchRadius))
            }

            val merged = deduplicateAndSort(collected, searchRadius)
            if (merged.isNotEmpty()) {
                saveCache(latitude, longitude, searchRadius, merged)
                val note = if (searchRadius > radiusMeters) {
                    "${radiusMeters / 1000} km içinde bulunamadı, ${searchRadius / 1000} km tarandı"
                } else {
                    "Canlı konum araması"
                }
                return@withContext Result.success(
                    NearbyMosquesResult(
                        mosques = merged,
                        effectiveRadiusMeters = searchRadius,
                        fromCache = false,
                        sourceNote = note
                    )
                )
            }
        }

        if (cachedHit != null) {
            val (hitRadius, hitList) = cachedHit
            return@withContext Result.success(
                NearbyMosquesResult(
                    mosques = hitList,
                    effectiveRadiusMeters = hitRadius,
                    fromCache = true,
                    sourceNote = "Çevrimdışı önbellek"
                )
            )
        }

        Result.failure(
            IllegalStateException("Yakında kayıtlı cami bulunamadı veya internet bağlantısı kurulamadı. Tekrar deneyin.")
        )
    }

    private fun fetchFromPhoton(
        lat: Double,
        lon: Double,
        radiusMeters: Int,
        query: String
    ): List<NearbyMosque> {
        val latStr = String.format(Locale.US, "%.5f", lat)
        val lonStr = String.format(Locale.US, "%.5f", lon)
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val urlStr = "https://photon.komoot.io/api/?q=$encodedQ&lat=$latStr&lon=$lonStr&limit=35"

        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 7000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parsePhotonResponse(raw, lat, lon, radiusMeters)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromNominatim(
        lat: Double,
        lon: Double,
        radiusMeters: Int,
        query: String
    ): List<NearbyMosque> {
        val dLat = (radiusMeters / 111_320.0) * 1.15
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.15)
        val dLon = (radiusMeters / (111_320.0 * cosLat)) * 1.15
        val left = String.format(Locale.US, "%.5f", lon - dLon)
        val right = String.format(Locale.US, "%.5f", lon + dLon)
        val top = String.format(Locale.US, "%.5f", lat + dLat)
        val bottom = String.format(Locale.US, "%.5f", lat - dLat)
        val encodedQ = URLEncoder.encode(query, "UTF-8")
        val urlStr =
            "https://nominatim.openstreetmap.org/search?q=$encodedQ&format=jsonv2&viewbox=$left,$top,$right,$bottom&bounded=1&limit=40&addressdetails=1&accept-language=tr"

        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return emptyList()
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseNominatimResponse(raw, lat, lon, radiusMeters)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromOverpassMirrors(
        lat: Double,
        lon: Double,
        radiusMeters: Int
    ): List<NearbyMosque> {
        val latStr = String.format(Locale.US, "%.5f", lat)
        val lonStr = String.format(Locale.US, "%.5f", lon)
        val query = """
            [out:json][timeout:8];
            (
              node["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latStr,$lonStr);
              way["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$latStr,$lonStr);
              node["building"="mosque"](around:$radiusMeters,$latStr,$lonStr);
              way["building"="mosque"](around:$radiusMeters,$latStr,$lonStr);
            );
            out center tags 40;
        """.trimIndent()
        val postBody = "data=" + URLEncoder.encode(query, "UTF-8")

        for (endpoint in OVERPASS_MIRRORS) {
            val res = runCatching {
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 7000
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(postBody) }
                    if (conn.responseCode !in 200..299) return@runCatching emptyList<NearbyMosque>()
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
                    if (!raw.startsWith("{")) return@runCatching emptyList<NearbyMosque>()
                    parseOverpassResponse(raw, lat, lon, radiusMeters)
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(emptyList())

            if (res.isNotEmpty()) return res
        }
        return emptyList()
    }

    private fun saveCache(lat: Double, lon: Double, radiusMeters: Int, mosques: List<NearbyMosque>) {
        val arr = JSONArray()
        mosques.take(40).forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("address", m.address)
                    .put("lat", m.latitude)
                    .put("lon", m.longitude)
            )
        }
        val key = cacheKey(lat, lon, radiusMeters)
        val editor = prefs.edit()
        // Cap cache to ~20 entries so SharedPreferences XML never grows unbounded
        val allKeys = prefs.all.keys.filter { it.startsWith("mosques_") && it != key }
        if (allKeys.size >= 20) {
            allKeys.take(allKeys.size - 19).forEach { editor.remove(it) }
        }
        editor.putString(key, arr.toString()).apply()
    }

    private fun cacheKey(lat: Double, lon: Double, radiusMeters: Int): String {
        val rLat = (lat * 100.0).roundToInt()
        val rLon = (lon * 100.0).roundToInt()
        return "mosques_${rLat}_${rLon}_$radiusMeters"
    }

    companion object {
        private const val PREFS_NAME = "namaz_nearby_mosques_cache"
        const val USER_AGENT = "NamazVakitleri/1.1.3 (Android)"
        private val OVERPASS_MIRRORS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )

        fun parsePhotonResponse(
            json: String,
            originLat: Double,
            originLon: Double,
            maxRadiusMeters: Int
        ): List<NearbyMosque> {
            val trimmed = json.trim()
            if (!trimmed.startsWith("{")) return emptyList()
            val root = JSONObject(trimmed)
            val features = root.optJSONArray("features") ?: return emptyList()
            val result = mutableListOf<NearbyMosque>()

            for (i in 0 until features.length()) {
                val feat = features.optJSONObject(i) ?: continue
                val geom = feat.optJSONObject("geometry") ?: continue
                val coords = geom.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val mLon = coords.optDouble(0, Double.NaN)
                val mLat = coords.optDouble(1, Double.NaN)
                if (mLat.isNaN() || mLon.isNaN()) continue

                val dist = computeDistanceMeters(originLat, originLon, mLat, mLon)
                if (dist > maxRadiusMeters) continue

                val props = feat.optJSONObject("properties") ?: continue
                val osmKey = props.optString("osm_key", "")
                val osmVal = props.optString("osm_value", "")
                val name = props.optString("name", "").trim().ifBlank { "Cami" }
                val isRoadOrStop = osmKey == "highway" || osmKey == "railway" || osmVal == "bus_stop"
                val isWorship = (osmKey == "amenity" && osmVal == "place_of_worship") ||
                    (osmKey == "building" && osmVal == "mosque")
                val looksLikeMosque = name.lowercase(Locale("tr", "TR")).let {
                    it.contains("cami") || it.contains("mescit") || it.contains("mescid") ||
                        it.contains("mosque") || it.contains("külliye")
                }
                if (isRoadOrStop || (!isWorship && !looksLikeMosque)) continue

                val addrParts = listOfNotNull(
                    props.optString("district", "").trim().ifBlank { null },
                    props.optString("street", "").trim().ifBlank { null },
                    props.optString("locality", "").trim().ifBlank { null }
                        ?: props.optString("city", "").trim().ifBlank { null }
                ).distinct()

                val bearing = computeBearingDegrees(originLat, originLon, mLat, mLon)
                val osmType = props.optString("osm_type", "x")
                val osmId = props.optLong("osm_id", i.toLong())
                result.add(
                    NearbyMosque(
                        id = "ph_${osmType}_$osmId",
                        name = name,
                        address = addrParts.joinToString(", "),
                        latitude = mLat,
                        longitude = mLon,
                        distanceMeters = dist,
                        bearingDegrees = bearing,
                        cardinalTr = QiblaCalculator.cardinalDirectionTr(bearing),
                        walkingMinutes = estimateWalkingMinutes(dist)
                    )
                )
            }
            return result
        }

        fun parseNominatimResponse(
            json: String,
            originLat: Double,
            originLon: Double,
            maxRadiusMeters: Int
        ): List<NearbyMosque> {
            val trimmed = json.trim()
            if (!trimmed.startsWith("[")) return emptyList()
            val arr = JSONArray(trimmed)
            val result = mutableListOf<NearbyMosque>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val mLat = obj.optString("lat").toDoubleOrNull() ?: continue
                val mLon = obj.optString("lon").toDoubleOrNull() ?: continue
                val dist = computeDistanceMeters(originLat, originLon, mLat, mLon)
                if (dist > maxRadiusMeters) continue

                val category = obj.optString("category", "")
                val type = obj.optString("type", "")
                val rawName = obj.optString("name", "").trim()
                val displayName = obj.optString("display_name", "").trim()
                val name = rawName.ifBlank {
                    displayName.substringBefore(",").trim().ifBlank { "Cami" }
                }

                // Filter out unrelated non-mosque roads/shops if Nominatim matched only street name
                val isPlaceOfWorship = category == "amenity" && type == "place_of_worship"
                val isMosqueBuilding = category == "building" && type == "mosque"
                val looksLikeMosqueName = name.lowercase(Locale("tr", "TR")).let {
                    it.contains("cami") || it.contains("mescit") || it.contains("mescid") ||
                        it.contains("mosque") || it.contains("külliye")
                }
                val isRoadOrStop = category == "highway" || category == "railway" || type == "bus_stop"
                if (isRoadOrStop || (!isPlaceOfWorship && !isMosqueBuilding && !looksLikeMosqueName)) {
                    continue
                }

                val addrObj = obj.optJSONObject("address")
                val address = buildAddressFromNominatim(addrObj, displayName, name)
                val bearing = computeBearingDegrees(originLat, originLon, mLat, mLon)
                val placeId = obj.optString("place_id", "${mLat}_$mLon")

                result.add(
                    NearbyMosque(
                        id = "nom_$placeId",
                        name = name,
                        address = address,
                        latitude = mLat,
                        longitude = mLon,
                        distanceMeters = dist,
                        bearingDegrees = bearing,
                        cardinalTr = QiblaCalculator.cardinalDirectionTr(bearing),
                        walkingMinutes = estimateWalkingMinutes(dist)
                    )
                )
            }
            return result
        }

        fun parseOverpassResponse(
            json: String,
            originLat: Double,
            originLon: Double,
            maxRadiusMeters: Int
        ): List<NearbyMosque> {
            val trimmed = json.trim()
            if (!trimmed.startsWith("{")) return emptyList()
            val root = JSONObject(trimmed)
            val elements = root.optJSONArray("elements") ?: return emptyList()
            val result = mutableListOf<NearbyMosque>()

            for (i in 0 until elements.length()) {
                val el = elements.optJSONObject(i) ?: continue
                val center = el.optJSONObject("center")
                val mLat = if (el.has("lat")) el.optDouble("lat", Double.NaN) else center?.optDouble("lat", Double.NaN) ?: Double.NaN
                val mLon = if (el.has("lon")) el.optDouble("lon", Double.NaN) else center?.optDouble("lon", Double.NaN) ?: Double.NaN
                if (mLat.isNaN() || mLon.isNaN()) continue

                val dist = computeDistanceMeters(originLat, originLon, mLat, mLon)
                if (dist > maxRadiusMeters) continue

                val tags = el.optJSONObject("tags")
                val name = tags?.optString("name:tr")?.trim()?.ifBlank { null }
                    ?: tags?.optString("name")?.trim()?.ifBlank { null }
                    ?: "Cami / Mescit"
                val addrParts = listOfNotNull(
                    tags?.optString("addr:neighbourhood")?.trim()?.ifBlank { null }
                        ?: tags?.optString("addr:suburb")?.trim()?.ifBlank { null },
                    tags?.optString("addr:street")?.trim()?.ifBlank { null },
                    tags?.optString("addr:district")?.trim()?.ifBlank { null }
                ).distinct()
                val address = addrParts.joinToString(", ")
                val bearing = computeBearingDegrees(originLat, originLon, mLat, mLon)
                val elType = el.optString("type", "el")
                val elId = el.optLong("id", i.toLong())

                result.add(
                    NearbyMosque(
                        id = "osm_${elType}_$elId",
                        name = name,
                        address = address,
                        latitude = mLat,
                        longitude = mLon,
                        distanceMeters = dist,
                        bearingDegrees = bearing,
                        cardinalTr = QiblaCalculator.cardinalDirectionTr(bearing),
                        walkingMinutes = estimateWalkingMinutes(dist)
                    )
                )
            }
            return result
        }

        fun deduplicateAndSort(mosques: List<NearbyMosque>, maxRadiusMeters: Int): List<NearbyMosque> {
            val sorted = mosques
                .filter { it.distanceMeters <= maxRadiusMeters }
                .sortedWith(
                    compareBy<NearbyMosque> { it.distanceMeters }
                        .thenByDescending { it.name != "Cami / Mescit" && it.name != "Cami" }
                )
            val kept = mutableListOf<NearbyMosque>()
            for (candidate in sorted) {
                val duplicateIdx = kept.indexOfFirst { existing ->
                    existing.id == candidate.id || computeDistanceMeters(
                        existing.latitude, existing.longitude,
                        candidate.latitude, candidate.longitude
                    ) < 35
                }
                if (duplicateIdx == -1) {
                    kept.add(candidate)
                } else {
                    val existing = kept[duplicateIdx]
                    val existingGeneric = existing.name == "Cami / Mescit" || existing.name == "Cami"
                    val candidateGeneric = candidate.name == "Cami / Mescit" || candidate.name == "Cami"
                    if (existingGeneric && !candidateGeneric) {
                        kept[duplicateIdx] = candidate
                    } else if (existing.address.isBlank() && candidate.address.isNotBlank()) {
                        kept[duplicateIdx] = existing.copy(address = candidate.address)
                    }
                }
            }
            return kept.sortedBy { it.distanceMeters }
        }

        fun computeDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
            val r = 6_371_008.8
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2.0).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2.0).pow(2)
            val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
            return (r * c).roundToInt()
        }

        fun computeBearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val phi1 = Math.toRadians(lat1)
            val phi2 = Math.toRadians(lat2)
            val dLon = Math.toRadians(lon2 - lon1)
            val y = sin(dLon) * cos(phi2)
            val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
            return ((Math.toDegrees(atan2(y, x)) % 360.0) + 360.0) % 360.0
        }

        fun estimateWalkingMinutes(distanceMeters: Int): Int =
            (distanceMeters / 75.0).roundToInt().coerceAtLeast(1)

        fun formatDistanceTr(distanceMeters: Int): String =
            if (distanceMeters < 1000) {
                "$distanceMeters m"
            } else {
                String.format(Locale("tr", "TR"), "%.1f km", distanceMeters / 1000.0)
            }

        private fun buildAddressFromNominatim(addrObj: JSONObject?, displayName: String, name: String): String {
            if (addrObj != null) {
                val parts = listOfNotNull(
                    addrObj.optString("neighbourhood").trim().ifBlank { null }
                        ?: addrObj.optString("suburb").trim().ifBlank { null }
                        ?: addrObj.optString("quarter").trim().ifBlank { null },
                    addrObj.optString("road").trim().ifBlank { null },
                    addrObj.optString("town").trim().ifBlank { null }
                        ?: addrObj.optString("city_district").trim().ifBlank { null }
                        ?: addrObj.optString("county").trim().ifBlank { null }
                ).distinct()
                if (parts.isNotEmpty()) return parts.joinToString(", ")
            }
            return displayName
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals(name, ignoreCase = true) }
                .take(2)
                .joinToString(", ")
        }
    }
}

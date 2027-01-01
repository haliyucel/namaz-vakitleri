package com.namazvakti.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.namazvakti.app.alarm.AutoLocationManager
import com.namazvakti.app.alarm.AutoSilentManager
import com.namazvakti.app.alarm.CountdownNotificationHelper
import com.namazvakti.app.alarm.LiveUpdateNowBarHelper
import com.namazvakti.app.alarm.OngoingPrayerNotificationHelper
import com.namazvakti.app.alarm.PrayerAlarmScheduler
import com.namazvakti.app.data.GpsDetectionResult
import com.namazvakti.app.model.AppSettings
import com.namazvakti.app.service.AdhanPlaybackService
import com.namazvakti.app.service.FloatingCountdownOverlayService
import com.namazvakti.app.ui.screens.ImsakiyeDialog
import com.namazvakti.app.ui.screens.LocationScreen
import com.namazvakti.app.ui.screens.NearbyMosquesDialog
import com.namazvakti.app.ui.screens.PermissionSummary
import com.namazvakti.app.ui.screens.PrayerTimesScreen
import com.namazvakti.app.ui.screens.QiblaScreen
import com.namazvakti.app.ui.screens.RehberScreen
import com.namazvakti.app.ui.screens.SettingsScreen
import com.namazvakti.app.ui.theme.NamazTheme
import com.namazvakti.app.update.GitHubUpdateManager
import com.namazvakti.app.update.UpdateCheckResult
import com.namazvakti.app.update.UpdateUiState
import com.namazvakti.app.widget.PrayerTimelineWidgetProvider
import com.namazvakti.app.widget.PrayerWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as NamazApp

        setContent {
            NamazTheme {
                NamazMainApp(activity = this, app = app)
            }
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
        ?: return true
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
}

@android.annotation.SuppressLint("BatteryLife")
private fun requestBatteryExemption(activity: ComponentActivity) {
    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${activity.packageName}")
    }
    val opened = runCatching { activity.startActivity(direct) }.isSuccess
    if (!opened) {
        runCatching {
            activity.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", activity.packageName, null)
                }
            )
        }
    }
}

private enum class AppTab(val label: String) {
    TIMES("Vakitler"),
    LOCATION("Konum"),
    QIBLA("Kıble"),
    REHBER("Rehber"),
    SETTINGS("Ayarlar")
}

@Composable
private fun NamazMainApp(activity: ComponentActivity, app: NamazApp) {
    val scope = rememberCoroutineScope()
    val settings by app.settingsRepository.settings.collectAsState()
    val playingAdhan by AdhanPlaybackService.currentlyPlaying.collectAsState()
    val autoSilentStatus by AutoSilentManager.status.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isRefreshing by remember { mutableStateOf(false) }

    var gpsResult by remember { mutableStateOf<GpsDetectionResult?>(null) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var gpsError by remember { mutableStateOf<String?>(null) }

    var updateState by remember { mutableStateOf(UpdateUiState()) }
    var showInstallPermissionDialog by remember { mutableStateOf(false) }
    var showImsakiyeDialog by remember { mutableStateOf(false) }
    var showNearbyMosquesDialog by remember { mutableStateOf(false) }
    var activeColorPreviewMinutes by remember { mutableStateOf<Int?>(null) }
    var hasOverlayPerm by remember { mutableStateOf(FloatingCountdownOverlayService.canDrawOverlays(activity)) }
    var hasPromotedPerm by remember { mutableStateOf(LiveUpdateNowBarHelper.canPostPromoted(activity)) }
    var hasLocationPerm by remember { mutableStateOf(AutoLocationManager.hasForegroundPermission(activity)) }
    var hasBatteryExemption by remember { mutableStateOf(isIgnoringBatteryOptimizations(activity)) }
    var hasBackgroundLocationPerm by remember { mutableStateOf(AutoLocationManager.hasBackgroundPermission(activity)) }
    var pendingBgLocationRequest by remember { mutableStateOf(false) }
    var pendingResumeInstallPath by remember { mutableStateOf<String?>(null) }
    var syncJob by remember { mutableStateOf<Job?>(null) }
    var gpsJob by remember { mutableStateOf<Job?>(null) }

    fun installDownloadedApk(apkPath: String) {
        val file = File(apkPath)
        if (!file.exists()) return
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            pendingResumeInstallPath = apkPath
            return
        }
        pendingResumeInstallPath = null
        if (!GitHubUpdateManager.canInstallPackages(activity)) {
            updateState = updateState.copy(awaitingInstallPermission = true)
            showInstallPermissionDialog = true
            return
        }
        updateState = updateState.copy(awaitingInstallPermission = false)
        showInstallPermissionDialog = false
        runCatching {
            GitHubUpdateManager.launchApkInstaller(activity, file)
        }
    }

    // Automatic silent background update check & download on startup (hidden, no GitHub UI)
    LaunchedEffect(Unit) {
        val check = GitHubUpdateManager.checkForUpdate(BuildConfig.VERSION_NAME)
        if (check is UpdateCheckResult.UpdateAvailable && !check.release.apkDownloadUrl.isNullOrBlank()) {
            val release = check.release
            updateState = UpdateUiState(
                availableRelease = release,
                isDownloading = true,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = GitHubUpdateManager.downloadApk(activity, release) { dl, total ->
                updateState = updateState.copy(downloadedBytes = dl, totalBytes = total)
            }
            result.onSuccess { apkFile ->
                updateState = updateState.copy(
                    isDownloading = false,
                    downloadedApkPath = apkFile.absolutePath
                )
                installDownloadedApk(apkFile.absolutePath)
            }.onFailure {
                // Fail silently in background
                updateState = UpdateUiState()
            }
        }
    }

    // Live permissions state refreshed on resume
    fun readPermissions(): PermissionSummary {
        val hasNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        return PermissionSummary(
            hasNotification = hasNotif,
            hasExactAlarm = PrayerAlarmScheduler.canScheduleExactAlarms(activity),
            hasDndPolicy = AutoSilentManager.hasSilentModePermission(activity),
            hasFullScreenIntent = CountdownNotificationHelper.canUseFullScreenIntent(activity)
        )
    }

    var permissions by remember { mutableStateOf(readPermissions()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Clear color preview test automatically when navigating away from Settings
    LaunchedEffect(selectedTab) {
        if (selectedTab != AppTab.SETTINGS.ordinal && activeColorPreviewMinutes != null) {
            activeColorPreviewMinutes = null
            OngoingPrayerNotificationHelper.update(activity, null)
            FloatingCountdownOverlayService.sync(
                activity,
                enabled = app.settingsRepository.current().floatingBadgeEnabled,
                previewMinutesOverride = null
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && activeColorPreviewMinutes != null) {
                activeColorPreviewMinutes = null
                OngoingPrayerNotificationHelper.update(activity, null)
                FloatingCountdownOverlayService.sync(
                    activity,
                    enabled = app.settingsRepository.current().floatingBadgeEnabled,
                    previewMinutesOverride = null
                )
            }
            if (event == Lifecycle.Event.ON_RESUME) {
                permissions = readPermissions()
                hasOverlayPerm = FloatingCountdownOverlayService.canDrawOverlays(activity)
                hasPromotedPerm = LiveUpdateNowBarHelper.canPostPromoted(activity)
                hasLocationPerm = AutoLocationManager.hasForegroundPermission(activity)
                hasBatteryExemption = isIgnoringBatteryOptimizations(activity)
                hasBackgroundLocationPerm = AutoLocationManager.hasBackgroundPermission(activity)
                app.kazaRepository.normalizeToday()
                AutoSilentManager.syncState(activity)
                AutoLocationManager.syncPassiveListener(activity)
                OngoingPrayerNotificationHelper.update(activity, activeColorPreviewMinutes)
                FloatingCountdownOverlayService.sync(
                    activity,
                    enabled = app.settingsRepository.current().floatingBadgeEnabled,
                    previewMinutesOverride = activeColorPreviewMinutes
                )
                if (app.settingsRepository.current().autoLocationUpdateEnabled && hasLocationPerm) {
                    scope.launch {
                        val moved = AutoLocationManager.checkAndUpdateIfMoved(
                            context = activity,
                            allowNetworkFallback = true,
                            ignoreCooldown = false,
                            postNotification = false
                        )
                        if (moved.updated) {
                            Toast.makeText(
                                activity,
                                "Konum güncellendi: ${moved.oldTitle} → ${moved.newTitle} (${moved.distanceKm} km)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                val deferredApk = pendingResumeInstallPath
                if (!deferredApk.isNullOrBlank()) {
                    installDownloadedApk(deferredApk)
                } else {
                    val apkPath = updateState.downloadedApkPath
                    if (updateState.awaitingInstallPermission &&
                        !apkPath.isNullOrBlank() &&
                        GitHubUpdateManager.canInstallPackages(activity)
                    ) {
                        installDownloadedApk(apkPath)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 1-second live clock ticker: pauses automatically in background & on tabs without a live countdown
    LaunchedEffect(lifecycleOwner, selectedTab) {
        if (selectedTab == AppTab.TIMES.ordinal) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    nowMillis = System.currentTimeMillis()
                    delay(1000L)
                }
            }
        }
    }

    // Prayer times for today & tomorrow
    val zone = remember(settings.location.timezoneId) {
        runCatching { ZoneId.of(settings.location.timezoneId) }.getOrDefault(ZoneId.systemDefault())
    }
    val todayDate = LocalDate.now(zone)

    var todayPrayers by remember(settings.location, settings.calculationMethod, todayDate) {
        mutableStateOf(
            app.prayerTimesRepository.getPrayerDayImmediate(
                date = todayDate,
                location = settings.location,
                method = settings.calculationMethod
            )
        )
    }
    var tomorrowPrayers by remember(settings.location, settings.calculationMethod, todayDate) {
        mutableStateOf(
            app.prayerTimesRepository.getPrayerDayImmediate(
                date = todayDate.plusDays(1),
                location = settings.location,
                method = settings.calculationMethod
            )
        )
    }

    fun syncOnlinePrayers(forceRefresh: Boolean = false) {
        syncJob?.cancel()
        lateinit var launched: Job
        launched = scope.launch {
            isRefreshing = true
            try {
                val currentSettings = app.settingsRepository.current()
                val z = runCatching { ZoneId.of(currentSettings.location.timezoneId) }
                    .getOrDefault(ZoneId.systemDefault())
                val d = LocalDate.now(z)
                val fetchedToday = app.prayerTimesRepository.getOrFetchPrayerDay(
                    date = d,
                    location = currentSettings.location,
                    method = currentSettings.calculationMethod,
                    forceRefresh = forceRefresh
                )
                val fetchedTomorrow = app.prayerTimesRepository.getOrFetchPrayerDay(
                    date = d.plusDays(1),
                    location = currentSettings.location,
                    method = currentSettings.calculationMethod,
                    forceRefresh = forceRefresh
                )
                // Guard against stale response after user changed location/method while fetch was in flight
                val latest = app.settingsRepository.current()
                if (latest.location != currentSettings.location ||
                    latest.calculationMethod != currentSettings.calculationMethod
                ) {
                    return@launch
                }
                // Sync authoritative Aladhan IANA timezone if saved city had a fallback device timezone
                val effectiveSettings = if (fetchedToday.timezoneId.isNotBlank() &&
                    fetchedToday.timezoneId != latest.location.timezoneId &&
                    runCatching { ZoneId.of(fetchedToday.timezoneId) }.isSuccess
                ) {
                    app.settingsRepository.update { s ->
                        if (s.location == latest.location) {
                            s.copy(location = s.location.copy(timezoneId = fetchedToday.timezoneId))
                        } else s
                    }
                } else {
                    latest
                }
                todayPrayers = fetchedToday
                tomorrowPrayers = fetchedTomorrow
                PrayerAlarmScheduler.rescheduleAll(activity, effectiveSettings, app.prayerTimesRepository)
                PrayerWidgetProvider.updateAll(activity)
                PrayerTimelineWidgetProvider.updateAll(activity)
                OngoingPrayerNotificationHelper.update(activity, activeColorPreviewMinutes)
                FloatingCountdownOverlayService.sync(
                    activity,
                    enabled = effectiveSettings.floatingBadgeEnabled,
                    previewMinutesOverride = activeColorPreviewMinutes
                )
            } finally {
                if (syncJob === launched) {
                    isRefreshing = false
                }
            }
        }
        syncJob = launched
    }

    LaunchedEffect(settings.location, settings.calculationMethod, todayDate) {
        syncOnlinePrayers(forceRefresh = false)
    }

    fun updateAndReschedule(transform: (AppSettings) -> AppSettings) {
        val next = app.settingsRepository.update(transform)
        PrayerAlarmScheduler.rescheduleAll(activity, next, app.prayerTimesRepository)
        PrayerWidgetProvider.updateAll(activity)
        PrayerTimelineWidgetProvider.updateAll(activity)
        OngoingPrayerNotificationHelper.update(activity, activeColorPreviewMinutes)
        AutoLocationManager.syncPassiveListener(activity)
        FloatingCountdownOverlayService.sync(
            activity,
            enabled = next.floatingBadgeEnabled,
            previewMinutesOverride = activeColorPreviewMinutes
        )
    }

    // Permission launchers
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissions = readPermissions()
    }

    val autoLocationBgPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingBgLocationRequest = false
        hasLocationPerm = AutoLocationManager.hasForegroundPermission(activity)
        hasBackgroundLocationPerm = AutoLocationManager.hasBackgroundPermission(activity)
        AutoLocationManager.syncPassiveListener(activity)
        if (granted) {
            Toast.makeText(
                activity,
                "Arka plan otomatik konum izni aktif edildi.",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                activity,
                "Arka plan konum izni için Uygulama Ayarları → Konum → Her zaman izin ver seçebilirsiniz.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val autoLocationFgPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocationPerm = AutoLocationManager.hasForegroundPermission(activity)
        hasBackgroundLocationPerm = AutoLocationManager.hasBackgroundPermission(activity)
        AutoLocationManager.syncPassiveListener(activity)
        if (hasLocationPerm) {
            if (pendingBgLocationRequest && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasBackgroundLocationPerm) {
                pendingBgLocationRequest = false
                autoLocationBgPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                pendingBgLocationRequest = false
            }
            scope.launch {
                val moved = AutoLocationManager.checkAndUpdateIfMoved(
                    context = activity,
                    allowNetworkFallback = true,
                    ignoreCooldown = true,
                    postNotification = false
                )
                if (moved.updated) {
                    Toast.makeText(
                        activity,
                        "Konum güncellendi: ${moved.oldTitle} → ${moved.newTitle} (${moved.distanceKm} km)",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } else {
            pendingBgLocationRequest = false
        }
    }

    fun requestAutoLocationForegroundPermission() {
        autoLocationFgPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    fun requestAutoLocationBackgroundPermission() {
        if (!AutoLocationManager.hasForegroundPermission(activity)) {
            pendingBgLocationRequest = true
            requestAutoLocationForegroundPermission()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            autoLocationBgPermissionLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            hasBackgroundLocationPerm = true
            AutoLocationManager.syncPassiveListener(activity)
        }
    }

    fun runGpsDetection() {
        gpsJob?.cancel()
        lateinit var launched: Job
        launched = scope.launch {
            isDetectingGps = true
            gpsError = null
            try {
                val res = app.locationRepository.detectCurrentLocation()
                res.onSuccess { detected ->
                    gpsResult = detected
                    updateAndReschedule { it.copy(location = detected.detectedLocation) }
                    Toast.makeText(
                        activity,
                        "Konum bulundu: ${detected.detectedLocation.displayTitle}",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    gpsError = err.message ?: "Konum alınamadı."
                }
            } finally {
                if (gpsJob === launched) {
                    isDetectingGps = false
                }
            }
        }
        gpsJob = launched
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            runGpsDetection()
        } else {
            gpsError = "GPS konumunu bulmak için konum izni gereklidir."
        }
    }

    fun requestGpsLocation() {
        val fine = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            runGpsDetection()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun openDndSettings() {
        runCatching {
            activity.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                activity.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${activity.packageName}")
                    }
                )
            }
        }
    }

    fun openFullScreenSettings() {
        runCatching {
            activity.startActivity(CountdownNotificationHelper.createFullScreenPermissionIntent(activity))
        }.onFailure {
            runCatching {
                activity.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                    }
                )
            }
        }
    }

    fun sendTestWarningNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.hasNotification) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        PrayerAlarmScheduler.scheduleWarningTest(activity, delaySeconds = 3L, isKerahat = false)
        Toast.makeText(
            activity,
            "3 sn sonra sesli/titreşimli uyarı gelecek (ekranı kilitleyip tam ekranı da test edebilirsiniz).",
            Toast.LENGTH_LONG
        ).show()
    }

    fun sendTestKerahatNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.hasNotification) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        PrayerAlarmScheduler.scheduleWarningTest(activity, delaySeconds = 3L, isKerahat = true)
        Toast.makeText(
            activity,
            "3 sn sonra Kerahat uyarısı ve geri sayım bildirimi gelecek.",
            Toast.LENGTH_LONG
        ).show()
    }

    fun testAutoSilent15Sec() {
        val hasFullPerm = AutoSilentManager.hasSilentModePermission(activity)
        PrayerAlarmScheduler.scheduleSilentTest(
            context = activity,
            delaySeconds = 3L,
            silentDurationSeconds = 15L
        )
        val msg = if (hasFullPerm) {
            "3 sn sonra telefon sessize alınacak, 15 sn sonra tekrar sesliye dönecek (ekranı kapatıp arka planda test edebilirsiniz)."
        } else {
            "3 sn sonra zil sesi kapatılacak, 15 sn sonra sesliye dönecek. Tam titreşimsiz sessiz mod için yukarıdan izin verin."
        }
        Toast.makeText(activity, msg, Toast.LENGTH_LONG).show()
    }

    when {
        showImsakiyeDialog -> {
            ImsakiyeDialog(
                settings = settings,
                prayerTimesRepository = app.prayerTimesRepository,
                onDismiss = { showImsakiyeDialog = false }
            )
        }

        showNearbyMosquesDialog -> {
            NearbyMosquesDialog(
                location = settings.location,
                locationRepository = app.locationRepository,
                mosquesRepository = app.nearbyMosquesRepository,
                onDismiss = { showNearbyMosquesDialog = false }
            )
        }

        else -> Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEachIndexed { idx, tab ->
                    val icon = when (tab) {
                        AppTab.TIMES -> Icons.Rounded.AccessTime
                        AppTab.LOCATION -> Icons.Rounded.LocationOn
                        AppTab.QIBLA -> Icons.Rounded.Explore
                        AppTab.REHBER -> Icons.Rounded.MenuBook
                        AppTab.SETTINGS -> Icons.Rounded.Settings
                    }
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (AppTab.entries[selectedTab]) {
                AppTab.TIMES -> PrayerTimesScreen(
                    settings = settings,
                    todayPrayers = todayPrayers,
                    tomorrowPrayers = tomorrowPrayers,
                    prayerTimesRepository = app.prayerTimesRepository,
                    nowEpochMillis = nowMillis,
                    isRefreshing = isRefreshing,
                    currentlyPlayingAdhan = playingAdhan,
                    autoSilentStatus = autoSilentStatus,
                    permissions = permissions,
                    updateState = updateState,
                    onOpenLocationPicker = { selectedTab = AppTab.LOCATION.ordinal },
                    onRefresh = { syncOnlinePrayers(forceRefresh = true) },
                    onOpenImsakiye = { showImsakiyeDialog = true },
                    onOpenNearbyMosques = { showNearbyMosquesDialog = true },
                    onToggleFastingMode = { enabled ->
                        updateAndReschedule { it.copy(ramadanFastingModeEnabled = enabled) }
                    },
                    onInstallDownloadedUpdate = {
                        updateState.downloadedApkPath?.let { installDownloadedApk(it) }
                    },
                    onStopAdhan = { AdhanPlaybackService.stop(activity) },
                    onManualRestoreSound = {
                        AutoSilentManager.restoreSoundMode(
                            context = activity,
                            restoreAlwaysLoud = settings.restoreAlwaysLoud,
                            isManual = true
                        )
                    },
                    onRequestNotificationPerm = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenExactAlarmSettings = { openExactAlarmSettings() },
                    onOpenDndSettings = { openDndSettings() },
                    onOpenFullScreenSettings = { openFullScreenSettings() }
                )

                AppTab.LOCATION -> LocationScreen(
                    currentLocation = settings.location,
                    locationRepository = app.locationRepository,
                    gpsResult = gpsResult,
                    isDetectingGps = isDetectingGps,
                    gpsError = gpsError,
                    onRequestGpsLocation = { requestGpsLocation() },
                    onSelectLocation = { loc ->
                        gpsJob?.cancel()
                        isDetectingGps = false
                        updateAndReschedule { it.copy(location = loc) }
                        Toast.makeText(activity, "Konum seçildi: ${loc.displayTitle}", Toast.LENGTH_SHORT).show()
                        selectedTab = AppTab.TIMES.ordinal
                    },
                    onOpenNearbyMosques = { showNearbyMosquesDialog = true }
                )

                AppTab.QIBLA -> QiblaScreen(location = settings.location)

                AppTab.REHBER -> RehberScreen(
                    kazaRepository = app.kazaRepository,
                    location = settings.location,
                    onOpenImsakiye = { showImsakiyeDialog = true },
                    onOpenNearbyMosques = { showNearbyMosquesDialog = true }
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    todayPrayers = todayPrayers,
                    hasDndPermission = permissions.hasDndPolicy,
                    hasFullScreenPermission = permissions.hasFullScreenIntent,
                    hasOverlayPermission = hasOverlayPerm,
                    hasPromotedNotifPermission = hasPromotedPerm,
                    hasLocationPermission = hasLocationPerm,
                    hasBackgroundLocationPermission = hasBackgroundLocationPerm,
                    hasBatteryExemption = hasBatteryExemption,
                    onRequestBatteryExemption = { requestBatteryExemption(activity) },
                    activeColorPreviewMinutes = activeColorPreviewMinutes,
                    currentlyPlayingAdhan = playingAdhan,
                    onUpdateSettings = { updateAndReschedule(it) },
                    onPreviewAdhan = { prayer ->
                        AdhanPlaybackService.start(activity, prayer, isPreview = true)
                    },
                    onStopAdhan = { AdhanPlaybackService.stop(activity) },
                    onOpenDndSettings = { openDndSettings() },
                    onOpenFullScreenSettings = { openFullScreenSettings() },
                    onOpenOverlaySettings = {
                        runCatching {
                            activity.startActivity(FloatingCountdownOverlayService.createOverlayPermissionIntent(activity))
                        }
                    },
                    onOpenPromotedNotifSettings = {
                        runCatching {
                            activity.startActivity(LiveUpdateNowBarHelper.createPromotionSettingsIntent(activity))
                        }
                    },
                    onRequestLocationPermission = { requestAutoLocationForegroundPermission() },
                    onRequestBackgroundLocationPermission = { requestAutoLocationBackgroundPermission() },
                    onPreviewColorStage = { previewMin ->
                        activeColorPreviewMinutes = previewMin
                        OngoingPrayerNotificationHelper.update(activity, previewMin)
                        if (settings.floatingBadgeEnabled && hasOverlayPerm) {
                            FloatingCountdownOverlayService.sync(activity, true, previewMin)
                        }
                        val msg = if (previewMin != null) {
                            "Renk önizleme aktif (${previewMin} dk) — bildirim çubuğunu aşağı çekip görebilirsiniz."
                        } else {
                            "Canlı vakit moduna dönüldü."
                        }
                        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                    },
                    onTestWarningNotification = { sendTestWarningNotification() },
                    onTestKerahatNotification = { sendTestKerahatNotification() },
                    onTestAutoSilent15Sec = { testAutoSilent15Sec() },
                    onAddHomeWidget = {
                        val pinned = PrayerWidgetProvider.requestPin(activity)
                        if (!pinned) {
                            Toast.makeText(
                                activity,
                                "Ana ekrana uzun basıp Widget'lar → Namaz Vakitleri seçeneğinden ekleyebilirsiniz.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    onAddTimelineWidget = {
                        val pinned = PrayerTimelineWidgetProvider.requestPin(activity)
                        if (!pinned) {
                            Toast.makeText(
                                activity,
                                "Ana ekrana uzun basıp Widget'lar → Namaz Vakitleri (Zaman Çizelgesi) seçeneğinden ekleyebilirsiniz.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
            }
        }
    }
    }

    if (showInstallPermissionDialog && updateState.availableRelease != null) {
        AlertDialog(
            onDismissRequest = { showInstallPermissionDialog = false },
            title = {
                Text(
                    text = "Güncelleme Hazır (${updateState.availableRelease!!.tagName})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Yeni sürüm otomatik indirildi. Kurulumu tamamlamak için uygulama yükleme iznini açmanız gerekiyor."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInstallPermissionDialog = false
                        runCatching {
                            activity.startActivity(GitHubUpdateManager.createInstallPermissionIntent(activity))
                        }
                    }
                ) {
                    Text("İzin Ver ve Yükle")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInstallPermissionDialog = false }) {
                    Text("Sonra")
                }
            }
        )
    }
}

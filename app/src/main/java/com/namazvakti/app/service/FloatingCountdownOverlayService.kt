package com.namazvakti.app.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.namazvakti.app.MainActivity
import com.namazvakti.app.NamazApp
import com.namazvakti.app.alarm.StatusBarCountdownIcon
import com.namazvakti.app.domain.KerahatCalculator
import com.namazvakti.app.model.PrayerType
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Compact, draggable full-color floating crescent countdown pill near the top edge of the screen.
 * Displays REAL RGB urgency colors (Green 60-31m -> Gold 30-16m -> Orange 15-6m -> Red 5-1m),
 * pauses ticks automatically when screen turns off, and opens the app on tap.
 */
class FloatingCountdownOverlayService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var pillView: FloatingCrescentPillView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var previewMinutesOverride: Int? = null
    private var isScreenOn = true

    private val tickRunnable = object : Runnable {
        override fun run() {
            refreshPill()
            if (isScreenOn) {
                handler.postDelayed(this, 30_000L)
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                    handler.removeCallbacks(tickRunnable)
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenOn = true
                    handler.removeCallbacks(tickRunnable)
                    handler.post(tickRunnable)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        isScreenOn = (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val app = applicationContext as? NamazApp
        val settings = app?.settingsRepository?.current()
        val previewExtra = intent?.takeIf { it.hasExtra(EXTRA_PREVIEW_MINUTES) }
            ?.getIntExtra(EXTRA_PREVIEW_MINUTES, -1)
        if (previewExtra != null) {
            previewMinutesOverride = if (previewExtra > 0) previewExtra else null
        }

        if (settings != null && !settings.floatingBadgeEnabled && previewMinutesOverride == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        ensureOverlayAttached()
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        return START_STICKY
    }

    private fun ensureOverlayAttached() {
        if (pillView != null) return
        val wm = windowManager ?: return
        val density = resources.displayMetrics.density
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dm = resources.displayMetrics
        val maxInitX = (dm.widthPixels - (84 * density).toInt()).coerceAtLeast(0)
        val maxInitY = (dm.heightPixels - (48 * density).toInt()).coerceAtLeast(0)
        val savedX = prefs.getInt(KEY_POS_X, (14 * density).toInt()).coerceIn(0, maxInitX)
        val savedY = prefs.getInt(KEY_POS_Y, (40 * density).toInt()).coerceIn(0, maxInitY)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = savedX
            y = savedY
        }

        val view = FloatingCrescentPillView(this)
        view.setOnTouchListener(object : View.OnTouchListener {
            private var startRawX = 0f
            private var startRawY = 0f
            private var startX = 0
            private var startY = 0
            private var moved = false

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startRawX = event.rawX
                        startRawY = event.rawY
                        startX = params.x
                        startY = params.y
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - startRawX).toInt()
                        val dy = (event.rawY - startRawY).toInt()
                        if (abs(dx) > 8 || abs(dy) > 8) moved = true
                        if (moved) {
                            val currentDm = resources.displayMetrics
                            val maxX = (currentDm.widthPixels - v.width).coerceAtLeast(0)
                            val maxY = (currentDm.heightPixels - v.height).coerceAtLeast(0)
                            params.x = (startX + dx).coerceIn(0, maxX)
                            params.y = (startY + dy).coerceIn(0, maxY)
                            runCatching { wm.updateViewLayout(v, params) }
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (moved) {
                            prefs.edit()
                                .putInt(KEY_POS_X, params.x)
                                .putInt(KEY_POS_Y, params.y)
                                .apply()
                        } else {
                            v.performClick()
                            runCatching {
                                startActivity(
                                    Intent(this@FloatingCountdownOverlayService, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                )
                            }
                        }
                        return true
                    }
                }
                return false
            }
        })

        runCatching {
            wm.addView(view, params)
            pillView = view
            layoutParams = params
        }
    }

    private fun refreshPill() {
        val view = pillView ?: return
        val app = applicationContext as? NamazApp ?: return
        val settings = app.settingsRepository.current()
        val zone = runCatching { ZoneId.of(settings.location.timezoneId) }
            .getOrDefault(ZoneId.systemDefault())
        val nowZdt = ZonedDateTime.now(zone)
        val todayDate = LocalDate.now(zone)
        val today = app.prayerTimesRepository.getPrayerDayImmediate(todayDate, settings.location, settings.calculationMethod)
        val tomorrow = app.prayerTimesRepository.getPrayerDayImmediate(todayDate.plusDays(1), settings.location, settings.calculationMethod)

        val todaySabah = settings.resolveSabahAdhanTime(today)
        val todayImsak = today.zonedDateTime(PrayerType.IMSAK)
        val events = buildList {
            add(todayImsak)
            if (todaySabah.isAfter(todayImsak)) add(todaySabah)
            add(today.zonedDateTime(PrayerType.GUNES))
            add(today.zonedDateTime(PrayerType.OGLE))
            add(today.zonedDateTime(PrayerType.IKINDI))
            add(today.zonedDateTime(PrayerType.AKSAM))
            add(today.zonedDateTime(PrayerType.YATSI))
        }
        val nextZdt = events.firstOrNull { it.isAfter(nowZdt) } ?: tomorrow.zonedDateTime(PrayerType.IMSAK)
        val activeKerahat = if (previewMinutesOverride == null) KerahatCalculator.findActiveWindow(today, nowZdt) else null
        val targetZdt = activeKerahat?.endZdt ?: nextZdt
        val realRemMin = StatusBarCountdownIcon.displayMinutes(
            Duration.between(nowZdt, targetZdt).toMillis()
        )

        val remMin = previewMinutesOverride ?: realRemMin
        val hideBecauseOver60 = previewMinutesOverride == null &&
            settings.floatingBadgeOnlyLast60Min &&
            remMin > StatusBarCountdownIcon.MAX_COUNTDOWN_MINUTES &&
            activeKerahat == null

        view.visibility = if (hideBecauseOver60) View.GONE else View.VISIBLE
        if (!hideBecauseOver60) {
            val bgColor = if (activeKerahat != null) {
                StatusBarCountdownIcon.COLOR_ORANGE
            } else {
                StatusBarCountdownIcon.stageColor(remMin)
            }
            val text = StatusBarCountdownIcon.formatCompactRemaining(remMin)
            val progress = if (remMin <= 60) {
                ((60f - remMin.toFloat()) / 60f).coerceIn(0.05f, 1f)
            } else {
                0.25f
            }
            view.updateData(text = text, bgColor = bgColor, progressFraction = progress)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        runCatching { unregisterReceiver(screenReceiver) }
        pillView?.let { v ->
            runCatching { windowManager?.removeView(v) }
        }
        pillView = null
        layoutParams = null
        super.onDestroy()
    }

    private class FloatingCrescentPillView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private var labelText: String = "60 dk"
        private var pillBgColor: Int = StatusBarCountdownIcon.COLOR_CALM_EMERALD
        private var progress: Float = 0.5f

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(140, 255, 255, 255)
            strokeWidth = 1.2f * density
        }
        private val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.WHITE
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f * density
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        private val barTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
            style = Paint.Style.FILL
        }
        private val barFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        fun updateData(text: String, bgColor: Int, progressFraction: Float) {
            labelText = text
            pillBgColor = bgColor
            progress = progressFraction
            requestLayout()
            invalidate()
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val textW = textPaint.measureText(labelText)
            val desiredW = (28f * density + textW + 10f * density).toInt().coerceAtLeast((66 * density).toInt())
            val desiredH = (27f * density).toInt()
            setMeasuredDimension(desiredW, desiredH)
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val r = h / 2f

            bgPaint.color = pillBgColor
            canvas.drawRoundRect(RectF(1f, 1f, w - 1f, h - 1f), r, r, bgPaint)
            canvas.drawRoundRect(RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f), r, r, borderPaint)

            // Crisp crescent on left
            val moonSize = 14f * density
            canvas.save()
            canvas.translate(7f * density, (h - moonSize) / 2f - 1f * density)
            canvas.drawPath(StatusBarCountdownIcon.buildCrescentPath(moonSize), crescentPaint)
            canvas.restore()

            // Countdown text
            val fm = textPaint.fontMetrics
            val textY = h * 0.48f - (fm.ascent + fm.descent) / 2f
            canvas.drawText(labelText, 24f * density, textY, textPaint)

            // Subtle progress strip at bottom of pill
            val barPad = 10f * density
            val barY = h - 4.2f * density
            val barH = 2.2f * density
            val barW = (w - barPad * 2f).coerceAtLeast(8f)
            canvas.drawRoundRect(RectF(barPad, barY, barPad + barW, barY + barH), barH / 2f, barH / 2f, barTrackPaint)
            val fillW = (barW * progress.coerceIn(0.08f, 1f))
            canvas.drawRoundRect(RectF(barPad, barY, barPad + fillW, barY + barH), barH / 2f, barH / 2f, barFillPaint)
        }
    }

    companion object {
        private const val PREFS_NAME = "namaz_floating_pill_prefs"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val ACTION_STOP = "com.namazvakti.app.STOP_FLOATING_PILL"
        private const val EXTRA_PREVIEW_MINUTES = "preview_minutes"

        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun createOverlayPermissionIntent(context: Context): Intent =
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

        fun sync(context: Context, enabled: Boolean, previewMinutesOverride: Int? = null) {
            val appCtx = context.applicationContext
            if (!enabled && previewMinutesOverride == null) {
                stop(appCtx)
                return
            }
            if (!Settings.canDrawOverlays(appCtx)) return
            val intent = Intent(appCtx, FloatingCountdownOverlayService::class.java).apply {
                if (previewMinutesOverride != null) {
                    putExtra(EXTRA_PREVIEW_MINUTES, previewMinutesOverride)
                } else {
                    putExtra(EXTRA_PREVIEW_MINUTES, -1)
                }
            }
            runCatching { appCtx.startService(intent) }
        }

        fun stop(context: Context) {
            runCatching {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, FloatingCountdownOverlayService::class.java)
                )
            }
        }
    }
}

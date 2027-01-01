package com.namazvakti.app.alarm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/**
 * Generates dynamic status-bar crescent countdown icons (60 -> 1 min),
 * full-color urgency badges (Green -> Gold -> Orange -> Red),
 * progress bar bitmaps, and Android 16 ProgressStyle tracker icons.
 */
object StatusBarCountdownIcon {

    const val MAX_COUNTDOWN_MINUTES = 60

    const val COLOR_CALM_EMERALD: Int = 0xFF0B6B4F.toInt() // > 60 min
    const val COLOR_GREEN: Int = 0xFF16A34A.toInt()        // 31..60 min
    const val COLOR_GOLD: Int = 0xFFD97706.toInt()         // 16..30 min
    const val COLOR_ORANGE: Int = 0xFFEA580C.toInt()       // 6..15 min
    const val COLOR_RED: Int = 0xFFDC2626.toInt()          // 1..5 min

    /** Progressive urgency color as remaining time drops from 60 min down to 1 min. */
    fun stageColor(remainingMinutes: Int): Int = when {
        remainingMinutes <= 5 -> COLOR_RED
        remainingMinutes <= 15 -> COLOR_ORANGE
        remainingMinutes <= 30 -> COLOR_GOLD
        remainingMinutes <= 60 -> COLOR_GREEN
        else -> COLOR_CALM_EMERALD
    }

    fun stageLabelTr(remainingMinutes: Int): String = when {
        remainingMinutes <= 5 -> "Son 5 dk (Kırmızı)"
        remainingMinutes <= 15 -> "Son 15 dk (Turuncu)"
        remainingMinutes <= 30 -> "Son 30 dk (Altın)"
        remainingMinutes <= 60 -> "Son 60 dk (Yeşil)"
        else -> "Normal (Zümrüt)"
    }

    fun formatCompactRemaining(remainingMinutes: Int): String {
        val safe = remainingMinutes.coerceAtLeast(1)
        return if (safe <= 60) {
            "$safe dk"
        } else {
            val h = safe / 60
            val m = safe % 60
            if (m == 0) "${h}s" else "${h}s ${m}d"
        }
    }

    /**
     * Remaining minutes exactly as the live MM:SS countdown shows them
     * (31:29 -> 31, 0:40 -> 1), so the crescent number never differs from the chronometer.
     */
    fun displayMinutes(remainingMs: Long): Int =
        (remainingMs.coerceAtLeast(0L) / 60_000L).toInt().coerceAtLeast(1)

    /**
     * Computes the displayed remaining minutes (matching the MM part of the live countdown)
     * and the exact epoch timestamp for the next status-bar update tick.
     *
     * - >60 min: refreshes at most every 15 min, on exact hour drops (e.g. 3s -> 2s),
     *   and right as the 60-minute window starts (60:59).
     * - 60..2 min: refreshes 500 ms after every minute rollover so crescent matches live Chronometer.
     * - <2 min: refreshes 500 ms after targetMillis (00:00) so the card flips immediately to the next prayer.
     */
    fun computeMinuteAndNextTick(nowMillis: Long, targetMillis: Long): Pair<Int, Long?> {
        val remMs = targetMillis - nowMillis
        if (remMs <= 0L) return 0 to null
        if (remMs <= 1_000L) return 1 to (targetMillis + 500L)
        val wholeMin = remMs / 60_000L
        val display = wholeMin.toInt().coerceAtLeast(1)
        val nextTick = when {
            wholeMin > MAX_COUNTDOWN_MINUTES -> {
                val enter60 = targetMillis - (MAX_COUNTDOWN_MINUTES + 1L) * 60_000L + 500L
                val hourDrop = targetMillis - (wholeMin / 60L) * 60L * 60_000L + 500L
                val periodic = nowMillis + 15L * 60_000L
                minOf(enter60, hourDrop, periodic)
            }
            wholeMin >= 2 -> targetMillis - wholeMin * 60_000L + 500L
            else -> targetMillis + 500L
        }
        return display to nextTick.coerceAtLeast(nowMillis + 1_000L)
    }

    /**
     * Doze-friendly alarm tick used ONLY while the screen is OFF (when nobody sees per-minute status bar ticks):
     * respects Android's 9-minute Doze allow-while-idle throttle so AlarmManager never postpones
     * critical urgency stage changes (60 / 30 / 15 / 5 min) or exact prayer transitions (00:00).
     */
    fun computeScreenOffBackupTick(nowMillis: Long, targetMillis: Long): Long? {
        val remMs = targetMillis - nowMillis
        if (remMs <= 0L) return null
        val minDozeSpacingMs = 10L * 60_000L
        val exactEnd = targetMillis + 500L
        if (remMs <= minDozeSpacingMs) {
            return exactEnd.coerceAtLeast(nowMillis + 1_000L)
        }
        // Key visual color boundaries (60->Green, 30->Gold, 15->Orange, 5->Red)
        val stageBoundaries = longArrayOf(60L, 30L, 15L, 5L)
        for (stage in stageBoundaries) {
            val boundaryTs = targetMillis - (stage + 1L) * 60_000L + 500L
            if (boundaryTs > nowMillis + 1_000L) {
                // While >60 min away, cap at 30 min so AOD/Now Bar hour badge stays fresh
                val cap = if (stage == 60L) nowMillis + 30L * 60_000L else boundaryTs
                val chosen = minOf(boundaryTs, cap)
                // If chosen boundary is within 10 min of targetMillis, avoid burning Doze right before prayer arrival
                return if (stage == 5L) chosen else chosen.coerceAtLeast(nowMillis + 1_000L)
            }
        }
        return exactEnd.coerceAtLeast(nowMillis + 1_000L)
    }

    /**
     * Draws a crisp 96x96 monochrome alpha-mask icon for Android's top status bar:
     * a bold Islamic crescent cradling the remaining minutes (60..1) inside its hollow.
     */
    fun createMonochromeStatusBarBitmap(remainingMinutes: Int): Bitmap {
        val mins = remainingMinutes.coerceIn(1, MAX_COUNTDOWN_MINUTES)
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildCrescentPath(size.toFloat()), crescentPaint)

        val label = mins.toString()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (label.length >= 2) 48f else 54f
        }
        val fm = textPaint.fontMetrics
        val textCenterX = size * 0.62f
        val textCenterY = size * 0.48f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, textCenterX, textCenterY, textPaint)

        return bmp
    }

    /**
     * Draws a vibrant color-coded rounded crescent countdown badge:
     * - 1..60 min: Green -> Gold -> Orange -> Red with exact minute number
     * - > 60 min: Deep Emerald with remaining hours (e.g. "3s")
     */
    fun createColoredCrescentBadgeBitmap(
        remainingMinutes: Int,
        colorOverride: Int? = null
    ): Bitmap {
        val safeMinutes = remainingMinutes.coerceAtLeast(1)
        val color = colorOverride ?: stageColor(safeMinutes)
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(2f, 2f, size - 2f, size - 2f), 26f, 26f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(95, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), 25f, 25f, borderPaint)

        canvas.save()
        canvas.translate(8f, 8f)
        canvas.scale(0.83f, 0.83f)
        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(235, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildCrescentPath(size.toFloat()), crescentPaint)
        canvas.restore()

        val label = if (safeMinutes in 1..MAX_COUNTDOWN_MINUTES) {
            safeMinutes.toString()
        } else {
            val h = (safeMinutes / 60).coerceAtLeast(1)
            "${h}s"
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = when (label.length) {
                1 -> 44f
                2 -> 38f
                else -> 30f
            }
        }
        val fm = textPaint.fontMetrics
        val textCenterX = size * 0.60f
        val textCenterY = size * 0.48f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, textCenterX, textCenterY, textPaint)

        return bmp
    }

    /** Compact circular tracker icon used on Android 16 Notification.ProgressStyle bar. */
    fun createTrackerCrescentBitmap(stageColor: Int): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stageColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.46f, circlePaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.44f, ringPaint)

        canvas.save()
        canvas.translate(11f, 11f)
        canvas.scale(0.66f, 0.66f)
        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildCrescentPath(size.toFloat()), crescentPaint)
        canvas.restore()
        return bmp
    }

    /**
     * Renders a sleek 4-segment urgency progress bar (Green 30 | Gold 15 | Orange 10 | Red 5)
     * with a glowing circular crescent tracker gliding right to the active position.
     */
    fun createSegmentedProgressBitmap(
        remainingMinutes: Int,
        fallbackFraction: Float,
        stageColor: Int,
        compact: Boolean = false
    ): Bitmap {
        val w = 420
        val h = if (compact) 26 else 40
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val padX = if (compact) 13f else 20f
        val barW = w - padX * 2f
        val barH = if (compact) 8.5f else 12.5f
        val barTop = (h - barH) / 2f
        val barBottom = barTop + barH
        val gap = if (compact) 5.5f else 7f
        val segRadius = barH / 2f

        // 4 segments proportional to 30 / 15 / 10 / 5 (total 60)
        val segments = listOf(
            0.50f to COLOR_GREEN,
            0.25f to COLOR_GOLD,
            0.1667f to COLOR_ORANGE,
            0.0833f to COLOR_RED
        )
        val usableW = barW - gap * (segments.size - 1)
        var cursorX = padX
        val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for ((weight, segColor) in segments) {
            val segW = usableW * weight
            segPaint.color = segColor
            canvas.drawRoundRect(RectF(cursorX, barTop, cursorX + segW, barBottom), segRadius, segRadius, segPaint)
            cursorX += segW + gap
        }

        // Gliding circular crescent tracker positioned by remaining minutes (60 -> 0)
        val progress = if (remainingMinutes <= MAX_COUNTDOWN_MINUTES) {
            ((MAX_COUNTDOWN_MINUTES - remainingMinutes).toFloat() / MAX_COUNTDOWN_MINUTES.toFloat()).coerceIn(0f, 1f)
        } else {
            (fallbackFraction * 0.45f).coerceIn(0.02f, 0.45f)
        }
        val cx = padX + barW * progress
        val cy = h / 2f
        val dotR = if (compact) 11f else 17f

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stageColor
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = if (compact) 2.2f else 3f
        }
        canvas.drawCircle(cx, cy, dotR, dotPaint)
        canvas.drawCircle(cx, cy, dotR - 1f, ringPaint)

        val moonSize = if (compact) 13.5f else 21f
        canvas.save()
        canvas.translate(cx - moonSize / 2f, cy - moonSize / 2f)
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildCrescentPath(moonSize), moonPaint)
        canvas.restore()

        return bmp
    }

    /** Renders a crisp horizontal urgency progress bar bitmap for RemoteViews & widgets. */
    fun createUrgencyProgressBitmap(
        progressFraction: Float,
        stageColor: Int,
        trackColor: Int
    ): Bitmap {
        val w = 360
        val h = 14
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = h / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, trackPaint)

        val fillW = (w * progressFraction.coerceIn(0.03f, 1f)).coerceAtLeast(h.toFloat())
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stageColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(0f, 0f, fillW, h.toFloat()), radius, radius, fillPaint)
        return bmp
    }

    fun buildCrescentPath(size: Float): Path {
        val outer = Path().apply {
            addCircle(size * 0.46f, size * 0.52f, size * 0.44f, Path.Direction.CW)
        }
        val innerCutout = Path().apply {
            addCircle(size * 0.61f, size * 0.44f, size * 0.37f, Path.Direction.CW)
        }
        outer.op(innerCutout, Path.Op.DIFFERENCE)
        return outer
    }
}

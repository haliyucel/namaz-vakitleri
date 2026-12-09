package com.namazvakti.app.alarm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.ceil

/**
 * Generates dynamic status-bar crescent countdown icons (60 -> 1 min) and
 * time-sensitive color-shifting badges as the next prayer approaches.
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

    /**
     * Computes remaining whole ceiling minutes (e.g. 59m 01s -> 60, 0m 40s -> 1)
     * and the exact epoch timestamp for the next status-bar update tick.
     * - While > 60 min remain: schedules a single wake-up right when the 60-minute window starts (zero wakeups before then).
     * - While 1..60 min remain: schedules the exact next minute rollover (60 -> 59 -> ... -> 1).
     */
    fun computeMinuteAndNextTick(nowMillis: Long, targetMillis: Long): Pair<Int, Long?> {
        val remMs = targetMillis - nowMillis
        if (remMs <= 1_000L) return 0 to null
        val remMinCeil = ceil(remMs / 60_000.0).toInt().coerceAtLeast(1)
        val nextTick = if (remMinCeil > MAX_COUNTDOWN_MINUTES) {
            targetMillis - MAX_COUNTDOWN_MINUTES * 60_000L + 500L
        } else if (remMinCeil > 1) {
            targetMillis - (remMinCeil - 1L) * 60_000L + 500L
        } else {
            // Final minute: prayer arrival alarm refreshes right at 00:00
            null
        }
        val safeTick = nextTick?.takeIf { it > nowMillis + 1_000L }
        return remMinCeil to safeTick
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

        val crescentPath = buildCrescentPath(size.toFloat())
        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawPath(crescentPath, crescentPaint)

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
     * Draws a vibrant color-coded rounded crescent countdown badge (Green -> Gold -> Orange -> Red)
     * shown inside the notification card and lock screen.
     */
    fun createColoredCrescentBadgeBitmap(remainingMinutes: Int): Bitmap {
        val mins = remainingMinutes.coerceIn(1, MAX_COUNTDOWN_MINUTES)
        val color = stageColor(mins)
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(2f, 2f, size - 2f, size - 2f), 24f, 24f, bgPaint)

        // Subtle crescent arc along left/bottom edge
        canvas.save()
        canvas.translate(8f, 8f)
        canvas.scale(0.83f, 0.83f)
        val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(235, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildCrescentPath(size.toFloat()), crescentPaint)
        canvas.restore()

        val label = mins.toString()
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = if (label.length >= 2) 40f else 46f
        }
        val fm = textPaint.fontMetrics
        val textCenterX = size * 0.60f
        val textCenterY = size * 0.48f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, textCenterX, textCenterY, textPaint)

        return bmp
    }

    private fun buildCrescentPath(size: Float): Path {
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

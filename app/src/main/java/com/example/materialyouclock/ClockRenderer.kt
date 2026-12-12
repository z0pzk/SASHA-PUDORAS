package com.example.materialyouclock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

object ClockRenderer {

    fun renderDialBitmap(
        cfg: ClockConfig,
        colors: ResolvedColors,
        sizePx: Int = 512
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val maxR = sizePx * 0.46f

        val path = buildDialPath(cfg, cx, cy, maxR)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.dial
        }
        canvas.drawPath(path, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.008f
            color = colors.dialStroke
        }
        canvas.drawPath(path, strokePaint)

        drawTicks(canvas, cfg, colors, cx, cy, maxR, sizePx)

        return bmp
    }

    private fun buildDialPath(cfg: ClockConfig, cx: Float, cy: Float, maxR: Float): Path {
        val path = Path()
        when (cfg.shape) {
            DialShape.CIRCLE -> {
                path.addCircle(cx, cy, maxR, Path.Direction.CW)
            }

            DialShape.SQUIRCLE -> {
                val steps = 180
                val n = 3.2
                for (i in 0..steps) {
                    val t = (2.0 * Math.PI * i) / steps
                    val cosT = cos(t)
                    val sinT = sin(t)
                    val x = cx + maxR * 0.96f * sign(cosT).toFloat() * abs(cosT).pow(2.0 / n).toFloat()
                    val y = cy + maxR * 0.96f * sign(sinT).toFloat() * abs(sinT).pow(2.0 / n).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }

            DialShape.CLOVER -> {
                val steps = 240
                val baseR = maxR * 0.88f
                val amp = maxR * 0.11f
                for (i in 0..steps) {
                    val t = (2.0 * Math.PI * i) / steps
                    val r = baseR + amp * cos(4.0 * t).toFloat()
                    val x = cx + r * cos(t).toFloat()
                    val y = cy + r * sin(t).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }

            DialShape.SCALLOPED -> {
                val steps = 360
                val lobes = cfg.scallopLobes.coerceIn(6, 20)
                val amp = maxR * cfg.scallopDepth.coerceIn(0.02f, 0.12f)
                val baseR = maxR - amp
                for (i in 0..steps) {
                    val t = (2.0 * Math.PI * i) / steps
                    val r = baseR + amp * cos(lobes * t).toFloat()
                    val x = cx + r * cos(t).toFloat()
                    val y = cy + r * sin(t).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    private fun drawTicks(
        canvas: Canvas,
        cfg: ClockConfig,
        colors: ResolvedColors,
        cx: Float,
        cy: Float,
        maxR: Float,
        sizePx: Int
    ) {
        if (cfg.tickStyle == TickStyle.NONE) return

        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.ticks
            strokeCap = Paint.Cap.ROUND
        }
        val tickRadius = maxR * 0.78f

        when (cfg.tickStyle) {
            TickStyle.DOTS_4 -> {
                tickPaint.style = Paint.Style.FILL
                val dotR = sizePx * 0.015f
                for (i in 0 until 4) {
                    val angle = Math.toRadians(i * 90.0)
                    val x = cx + tickRadius * sin(angle).toFloat()
                    val y = cy - tickRadius * cos(angle).toFloat()
                    canvas.drawCircle(x, y, dotR, tickPaint)
                }
            }

            TickStyle.DOTS_12 -> {
                tickPaint.style = Paint.Style.FILL
                for (i in 0 until 12) {
                    val angle = Math.toRadians(i * 30.0)
                    val dotR = if (i % 3 == 0) sizePx * 0.014f else sizePx * 0.009f
                    val x = cx + tickRadius * sin(angle).toFloat()
                    val y = cy - tickRadius * cos(angle).toFloat()
                    canvas.drawCircle(x, y, dotR, tickPaint)
                }
            }

            TickStyle.TICKS_12 -> {
                tickPaint.style = Paint.Style.STROKE
                for (i in 0 until 12) {
                    val angle = Math.toRadians(i * 30.0)
                    val inner = maxR * 0.73f
                    val outer = maxR * 0.81f
                    tickPaint.strokeWidth = if (i % 3 == 0) sizePx * 0.014f else sizePx * 0.008f
                    val x1 = cx + inner * sin(angle).toFloat()
                    val y1 = cy - inner * cos(angle).toFloat()
                    val x2 = cx + outer * sin(angle).toFloat()
                    val y2 = cy - outer * cos(angle).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, tickPaint)
                }
            }

            TickStyle.NONE -> Unit
        }
    }

    fun renderHourHandBitmap(
        cfg: ClockConfig,
        colors: ResolvedColors,
        sizePx: Int = 512
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = sizePx * 0.088f * cfg.handThickness.coerceIn(0.5f, 1.6f)
        val length = sizePx * 0.21f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke
            color = colors.hourHand
        }
        canvas.drawLine(cx, cy, cx, cy - length, paint)
        return bmp
    }

    fun renderMinuteHandBitmap(
        cfg: ClockConfig,
        colors: ResolvedColors,
        sizePx: Int = 512
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = sizePx * 0.082f * cfg.handThickness.coerceIn(0.5f, 1.6f)
        val length = sizePx * 0.305f

        if (cfg.handOutline) {
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = stroke + sizePx * 0.014f
                color = colors.handOutline
            }
            canvas.drawLine(cx, cy, cx, cy - length, outlinePaint)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke
            color = colors.minuteHand
        }
        canvas.drawLine(cx, cy, cx, cy - length, paint)
        return bmp
    }

    fun renderSecondHandBitmap(
        cfg: ClockConfig,
        colors: ResolvedColors,
        sizePx: Int = 512
    ): Bitmap {
        if (cfg.secondStyle == SecondHandStyle.OFF) {
            return Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        when (cfg.secondStyle) {
            SecondHandStyle.DOT -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = colors.secondHand
                }
                val dotRadius = sizePx * 0.038f
                val orbitRadius = sizePx * 0.33f
                canvas.drawCircle(cx, cy - orbitRadius, dotRadius, paint)
            }

            SecondHandStyle.CLASSIC -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = sizePx * 0.014f
                    color = colors.secondHand
                }
                canvas.drawLine(cx, cy + sizePx * 0.07f, cx, cy - sizePx * 0.35f, paint)

                val centerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = colors.secondHand
                }
                canvas.drawCircle(cx, cy, sizePx * 0.025f, centerDot)
            }

            SecondHandStyle.PILL -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeWidth = sizePx * 0.026f
                    color = colors.secondHand
                }
                canvas.drawLine(cx, cy - sizePx * 0.29f, cx, cy - sizePx * 0.36f, paint)
            }

            SecondHandStyle.OFF -> Unit
        }
        return bmp
    }
}

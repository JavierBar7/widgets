package com.liquidglass.widgets.theme

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Bundle
import com.liquidglass.widgets.calendar.MonthCalendarData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class WidgetSizeTier {
    COMPACT,
    MEDIUM,
    EXPANDED
}

enum class WidgetGridBucket {
    CELL_2X2,
    CELL_3X2,
    CELL_4X2,
    CELL_LARGE
}

data class WidgetDimensions(
    val widthDp: Float,
    val heightDp: Float,
    val tier: WidgetSizeTier,
    val grid: WidgetGridBucket
)

/**
 * Renders high-DPI Liquid Glass surfaces, specular highlights, prismatic rims,
 * circular battery gauges, and centered glass-framed song artwork for RemoteViews widgets.
 */
object LiquidGlassRenderer {

    fun dpToPx(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).toInt()

    fun resolveDimensions(
        options: Bundle?,
        defaultWidthDp: Float,
        defaultHeightDp: Float
    ): WidgetDimensions {
        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val maxH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0

        val w = when {
            maxW > 0 && minW > 0 -> ((minW + maxW) / 2f)
            maxW > 0 -> maxW.toFloat()
            minW > 0 -> minW.toFloat()
            else -> defaultWidthDp
        }
        val h = when {
            maxH > 0 && minH > 0 -> ((minH + maxH) / 2f)
            maxH > 0 -> maxH.toFloat()
            minH > 0 -> minH.toFloat()
            else -> defaultHeightDp
        }

        val tier = when {
            h >= 210f || (w >= 290f && h >= 170f) -> WidgetSizeTier.EXPANDED
            h >= 135f || w >= 250f -> WidgetSizeTier.MEDIUM
            else -> WidgetSizeTier.COMPACT
        }
        val grid = when {
            h >= 195f -> WidgetGridBucket.CELL_LARGE
            w < 205f -> WidgetGridBucket.CELL_2X2
            w < 280f -> WidgetGridBucket.CELL_3X2
            else -> WidgetGridBucket.CELL_4X2
        }
        return WidgetDimensions(widthDp = w, heightDp = h, tier = tier, grid = grid)
    }

    private fun scaleAlpha(color: Int, factor: Float): Int {
        val alpha = ((Color.alpha(color) * factor).toInt()).coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    /**
     * Generates a Liquid Glass panel Bitmap adapted to the active GlassDesignVariant
     * and capped in resolution so RemoteViews IPC never exceeds memory limits.
     */
    fun renderGlassPanel(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        config: GlassConfig
    ): Bitmap {
        val rawScale = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val maxSidePx = 680f
        val maxDp = max(widthDp, heightDp).coerceAtLeast(100f)
        val scale = min(rawScale, maxSidePx / maxDp).coerceAtLeast(1.1f)

        val widthPx = (widthDp * scale).toInt().coerceAtLeast(120)
        val heightPx = (heightDp * scale).toInt().coerceAtLeast(80)
        val inset = 4f * scale
        val radius = config.cornerRadiusDp * scale

        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        val opacityFactor = config.opacityPercent / 100f
        val specFactor = config.specularIntensity / 100f

        // 1. Subtle ambient shadow / depth behind glass
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((38 * opacityFactor).toInt(), 4, 8, 18)
            setShadowLayer(4f * scale, 0f, 2f * scale, Color.argb(55, 0, 0, 0))
        }
        canvas.drawRoundRect(rect, radius, radius, shadowPaint)

        // 2. Translucent body fill
        canvas.save()
        canvas.clipPath(clipPath)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    scaleAlpha(config.style.fillTop, opacityFactor),
                    scaleAlpha(config.style.fillBottom, opacityFactor * 0.92f),
                    scaleAlpha(config.style.fillTop, opacityFactor * 0.78f)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bodyPaint)

        // 3. Variant-specific internal light refraction
        when (config.designVariant) {
            GlassDesignVariant.FLOATING_CAPSULE -> {
                val bloomPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        rect.left + rect.width() * 0.22f,
                        rect.top + rect.height() * 0.12f,
                        rect.width() * 0.75f,
                        intArrayOf(
                            Color.argb((68 * specFactor).toInt(), 255, 255, 255),
                            Color.argb((18 * specFactor).toInt(), 210, 235, 255),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, bloomPaint)

                val wavePath = Path().apply {
                    moveTo(rect.left, rect.top)
                    lineTo(rect.right, rect.top)
                    lineTo(rect.right, rect.top + rect.height() * 0.34f)
                    cubicTo(
                        rect.left + rect.width() * 0.65f,
                        rect.top + rect.height() * 0.16f,
                        rect.left + rect.width() * 0.32f,
                        rect.top + rect.height() * 0.50f,
                        rect.left,
                        rect.top + rect.height() * 0.40f
                    )
                    close()
                }
                val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        rect.left,
                        rect.top,
                        rect.left,
                        rect.top + rect.height() * 0.45f,
                        Color.argb((62 * specFactor).toInt(), 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawPath(wavePath, wavePaint)
            }

            GlassDesignVariant.BENTO_PRISM -> {
                val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        rect.left,
                        rect.top,
                        rect.right,
                        rect.bottom,
                        intArrayOf(
                            scaleAlpha(config.style.accentColor, 0.24f * specFactor),
                            Color.argb((34 * specFactor).toInt(), 255, 255, 255),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, prismPaint)

                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((42 * specFactor).toInt(), 255, 255, 255)
                    strokeWidth = 1.0f * scale
                }
                val midY = rect.top + rect.height() * 0.5f
                canvas.drawLine(rect.left + 12f * scale, midY, rect.right - 12f * scale, midY, linePaint)
            }

            GlassDesignVariant.MINIMAL_CENTER -> {
                val centerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        rect.centerX(),
                        rect.centerY(),
                        max(rect.width(), rect.height()) * 0.62f,
                        intArrayOf(
                            Color.argb((74 * specFactor).toInt(), 255, 255, 255),
                            scaleAlpha(config.style.accentColor, 0.16f * specFactor),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.48f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(rect, centerGlow)
            }
        }

        // 4. Inner bottom specular bounce
        val bottomGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.bottom - rect.height() * 0.24f,
                rect.right,
                rect.bottom,
                Color.TRANSPARENT,
                Color.argb((36 * specFactor).toInt(), 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(
            rect.left,
            rect.bottom - rect.height() * 0.24f,
            rect.right,
            rect.bottom,
            bottomGlowPaint
        )

        canvas.restore()

        // 5. Prismatic outer glass rim stroke
        val strokeWidth = if (config.designVariant == GlassDesignVariant.BENTO_PRISM) {
            1.8f * scale
        } else {
            1.4f * scale
        }
        val borderRect = RectF(
            rect.left + strokeWidth / 2f,
            rect.top + strokeWidth / 2f,
            rect.right - strokeWidth / 2f,
            rect.bottom - strokeWidth / 2f
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            shader = LinearGradient(
                borderRect.left,
                borderRect.top,
                borderRect.right,
                borderRect.bottom,
                intArrayOf(
                    scaleAlpha(config.style.rimTopLeft, specFactor),
                    Color.argb((74 * specFactor).toInt(), 255, 255, 255),
                    scaleAlpha(config.style.rimBottomRight, specFactor)
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            borderRect,
            (radius - strokeWidth / 2f).coerceAtLeast(4f),
            (radius - strokeWidth / 2f).coerceAtLeast(4f),
            borderPaint
        )

        return bitmap
    }

    /**
     * Renders a Liquid Glass circular battery ring gauge for the Headphones Battery widget.
     */
    fun renderBatteryRing(
        context: Context,
        sizeDp: Float,
        batteryPercent: Int?,
        isConnected: Boolean,
        config: GlassConfig
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val sizePx = (sizeDp * scale).toInt().coerceAtLeast(120)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val stroke = 8.5f * scale
        val radius = (sizePx / 2f) - stroke - (4f * scale)
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - radius * 0.25f,
                cy - radius * 0.30f,
                radius * 1.15f,
                intArrayOf(
                    Color.argb(72, 255, 255, 255),
                    Color.argb(24, 210, 232, 255),
                    Color.argb(12, 160, 200, 255)
                ),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius - stroke * 0.55f, discPaint)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.argb(56, 255, 255, 255)
        }
        canvas.drawCircle(cx, cy, radius, trackPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
            shader = LinearGradient(
                cx - radius,
                cy - radius,
                cx + radius,
                cy + radius,
                Color.argb(190, 255, 255, 255),
                Color.argb(45, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius + stroke * 0.5f, rimPaint)

        if (isConnected && batteryPercent != null && batteryPercent >= 0) {
            val clamped = batteryPercent.coerceIn(0, 100)
            val sweep = 360f * (clamped / 100f)

            val (startColor, endColor) = when {
                clamped <= 15 -> Color.parseColor("#FF6B6B") to Color.parseColor("#FF9E7D")
                clamped <= 35 -> Color.parseColor("#FFB84D") to Color.parseColor("#FFE082")
                else -> Color.parseColor("#54F5B8") to config.style.accentColor
            }

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke * 1.45f
                strokeCap = Paint.Cap.ROUND
                color = scaleAlpha(startColor, 0.28f)
            }
            canvas.drawArc(arcRect, -90f, sweep, false, glowPaint)

            val sweepMatrix = Matrix().apply { postRotate(-90f, cx, cy) }
            val arcShader = SweepGradient(
                cx,
                cy,
                intArrayOf(startColor, endColor, startColor),
                floatArrayOf(0f, 0.7f, 1f)
            ).apply { setLocalMatrix(sweepMatrix) }

            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                shader = arcShader
            }
            canvas.drawArc(arcRect, -90f, sweep, false, progressPaint)

            if (clamped > 2) {
                val angleRad = Math.toRadians((-90f + sweep).toDouble())
                val tipX = cx + (radius * cos(angleRad)).toFloat()
                val tipY = cy + (radius * sin(angleRad)).toFloat()
                val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(235, 255, 255, 255)
                }
                canvas.drawCircle(tipX, tipY, stroke * 0.26f, tipPaint)
            }
        } else {
            val idleArc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke * 0.7f
                strokeCap = Paint.Cap.ROUND
                color = Color.argb(70, 255, 255, 255)
            }
            canvas.drawArc(arcRect, -135f, 90f, false, idleArc)
        }

        return bitmap
    }

    /**
     * Renders a centered floating Liquid Glass song orb / rounded disc artwork with luminous halo
     * and Spotify-inspired ambient glow when playing.
     */
    fun renderCenteredSongOrb(
        context: Context,
        source: Bitmap?,
        isPlaying: Boolean,
        isSpotify: Boolean,
        config: GlassConfig,
        sizeDp: Float = 84f
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val sizePx = (sizeDp * scale).toInt().coerceAtLeast(110)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val outerPad = 6f * scale
        val orbSize = sizePx - outerPad * 2f
        val radius = if (config.designVariant == GlassDesignVariant.MINIMAL_CENTER) {
            orbSize / 2f
        } else {
            orbSize * 0.28f
        }
        val rect = RectF(outerPad, outerPad, sizePx - outerPad, sizePx - outerPad)

        val haloColor = if (isSpotify) Color.parseColor("#1ED760") else config.style.accentColor
        val haloAlpha = if (isPlaying) 0.42f else 0.18f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                sizePx * 0.52f,
                intArrayOf(
                    scaleAlpha(haloColor, haloAlpha),
                    scaleAlpha(haloColor, haloAlpha * 0.3f),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.45f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, sizePx * 0.5f, haloPaint)

        if (source != null) {
            val minSide = min(source.width, source.height).coerceAtLeast(1)
            val cropX = (source.width - minSide) / 2
            val cropY = (source.height - minSide) / 2
            val square = Bitmap.createBitmap(source, cropX, cropY, minSide, minSide)
            val scaled = Bitmap.createScaledBitmap(
                square,
                orbSize.toInt().coerceAtLeast(64),
                orbSize.toInt().coerceAtLeast(64),
                true
            )
            val shaderMatrix = Matrix().apply { postTranslate(rect.left, rect.top) }
            val artShader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(shaderMatrix)
            }
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = artShader }
            canvas.drawRoundRect(rect, radius, radius, artPaint)
        } else {
            val topTint = if (isSpotify) Color.argb(175, 30, 215, 96) else Color.argb(150, 110, 200, 255)
            val botTint = if (isSpotify) Color.argb(155, 18, 88, 52) else Color.argb(130, 125, 95, 245)
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    topTint,
                    botTint,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, radius, radius, placeholderPaint)
        }

        val glarePath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(glarePath)
        val glarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right * 0.85f, rect.bottom * 0.85f,
                intArrayOf(
                    Color.argb(95, 255, 255, 255),
                    Color.argb(24, 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.36f, 0.72f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glarePaint)
        canvas.restore()

        val stroke = 1.6f * scale
        val borderRect = RectF(
            rect.left + stroke / 2f,
            rect.top + stroke / 2f,
            rect.right - stroke / 2f,
            rect.bottom - stroke / 2f
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                borderRect.left,
                borderRect.top,
                borderRect.right,
                borderRect.bottom,
                Color.argb(230, 255, 255, 255),
                if (isSpotify) Color.argb(180, 120, 255, 175) else Color.argb(110, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(borderRect, radius, radius, borderPaint)

        return out
    }

    /**
     * Renders a Liquid Glass analog clock face with frosted dial, prismatic rim,
     * hour ticks, and luminous hands.
     */
    fun renderAnalogClock(
        context: Context,
        sizeDp: Float,
        config: GlassConfig
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val sizePx = (sizeDp * scale).toInt().coerceAtLeast(140)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = (sizePx / 2f) - 5f * scale

        val dialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - radius * 0.25f,
                cy - radius * 0.25f,
                radius * 1.2f,
                intArrayOf(
                    Color.argb(95, 255, 255, 255),
                    Color.argb(42, 210, 232, 255),
                    Color.argb(18, 160, 200, 255)
                ),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, dialPaint)

        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            shader = LinearGradient(
                cx - radius, cy - radius, cx + radius, cy + radius,
                config.style.rimTopLeft,
                config.style.rimBottomRight,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, rimPaint)

        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30 - 90).toDouble())
            val isQuarter = i % 3 == 0
            val innerR = radius * if (isQuarter) 0.78f else 0.86f
            val outerR = radius * 0.93f
            tickPaint.color = if (isQuarter) config.style.accentColor else Color.argb(165, 255, 255, 255)
            tickPaint.strokeWidth = (if (isQuarter) 2.2f else 1.2f) * scale
            canvas.drawLine(
                cx + (innerR * cos(angle)).toFloat(),
                cy + (innerR * sin(angle)).toFloat(),
                cx + (outerR * cos(angle)).toFloat(),
                cy + (outerR * sin(angle)).toFloat(),
                tickPaint
            )
        }

        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR)
        val minute = cal.get(java.util.Calendar.MINUTE)
        val hourAngle = Math.toRadians(((hour + minute / 60.0) * 30.0 - 90.0))
        val minAngle = Math.toRadians((minute * 6.0 - 90.0))

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.primaryTextColor
            strokeWidth = 3.4f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            cx,
            cy,
            cx + (radius * 0.50f * cos(hourAngle)).toFloat(),
            cy + (radius * 0.50f * sin(hourAngle)).toFloat(),
            hourPaint
        )

        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.accentColor
            strokeWidth = 2.4f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            cx,
            cy,
            cx + (radius * 0.74f * cos(minAngle)).toFloat(),
            cy + (radius * 0.74f * sin(minAngle)).toFloat(),
            minPaint
        )

        val pivotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, 3.6f * scale, pivotPaint)

        return bitmap
    }

    /**
     * Renders a horizontal Liquid Glass battery pill bar for Headphones Battery widget.
     */
    fun renderBatteryBar(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        batteryPercent: Int?,
        isConnected: Boolean,
        config: GlassConfig
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val wPx = (widthDp * scale).toInt().coerceAtLeast(180)
        val hPx = (heightDp * scale).toInt().coerceAtLeast(36)
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val pad = 2f * scale
        val rect = RectF(pad, pad, wPx - pad, hPx - pad)
        val r = rect.height() / 2f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, r, r, trackPaint)

        if (isConnected && batteryPercent != null && batteryPercent >= 0) {
            val pct = batteryPercent.coerceIn(0, 100) / 100f
            val fillWidth = (rect.width() * pct).coerceAtLeast(rect.height())
            val fillRect = RectF(rect.left, rect.top, rect.left + fillWidth, rect.bottom)
            val (startColor, endColor) = when {
                batteryPercent <= 15 -> Color.parseColor("#FF6B6B") to Color.parseColor("#FF9E7D")
                batteryPercent <= 35 -> Color.parseColor("#FFB84D") to Color.parseColor("#FFE082")
                else -> Color.parseColor("#54F5B8") to config.style.accentColor
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                    startColor, endColor, Shader.TileMode.CLAMP
                )
            }
            canvas.save()
            val clip = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawRoundRect(fillRect, r, r, fillPaint)
            canvas.restore()
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
            color = Color.argb(175, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, r, r, borderPaint)
        return bitmap
    }

    /**
     * Renders custom-styled digital clock text onto a high-DPI Bitmap with selectable font,
     * number format (standard, leading zero, dot, stacked, roman), stroke thickness,
     * outline line color, and fill color.
     */
    fun renderClockDigitsBitmap(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        custom: WidgetCustomConfig,
        hour24: Int? = null,
        minuteVal: Int? = null
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val cal = Calendar.getInstance()
        val h24 = hour24 ?: cal.get(Calendar.HOUR_OF_DAY)
        val min = minuteVal ?: cal.get(Calendar.MINUTE)
        val displayHour = if (custom.clockUse24h) h24 else ((h24 % 12).let { if (it == 0) 12 else it })

        val lines = when (custom.clockNumberFormat) {
            ClockNumberFormat.STANDARD -> listOf(String.format(Locale.US, "%d:%02d", displayHour, min))
            ClockNumberFormat.LEADING_ZERO -> listOf(String.format(Locale.US, "%02d:%02d", displayHour, min))
            ClockNumberFormat.DOT_SEPARATOR -> listOf(String.format(Locale.US, "%02d.%02d", displayHour, min))
            ClockNumberFormat.STACKED -> listOf(
                String.format(Locale.US, "%02d", displayHour),
                String.format(Locale.US, "%02d", min)
            )
            ClockNumberFormat.ROMAN -> listOf("${toRoman(displayHour)}:${toRoman(min)}")
        }

        val isStacked = lines.size > 1
        val wPx = (widthDp * scale).toInt().coerceAtLeast(180)
        val hPx = (heightDp * scale).toInt().coerceAtLeast(80)
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val typeface = custom.clockFont.toTypeface(custom.clockWeightLevel)
        val contentScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)
        val baseSp = when {
            custom.clockFormat == ClockDisplayFormat.DIGITAL_COMPACT -> 36f
            isStacked -> (heightDp * 0.44f).coerceIn(28f, 54f)
            custom.clockNumberFormat == ClockNumberFormat.ROMAN -> (widthDp * 0.17f).coerceIn(24f, 44f)
            custom.clockFormat == ClockDisplayFormat.EDITORIAL_STACK -> (heightDp * 0.62f).coerceIn(44f, 84f)
            else -> (heightDp * 0.56f).coerceIn(38f, 76f)
        }
        var textSizePx = baseSp * contentScale * scale

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = textSizePx
            style = Paint.Style.FILL
            color = custom.clockFillColor.colorInt
        }

        // Auto-fit horizontally and vertically so scaled digits never clip inside the box
        val maxLineW = lines.maxOf { fillPaint.measureText(it) }.coerceAtLeast(1f)
        val maxAvailW = wPx * 0.94f
        val maxAvailH = (hPx * 0.92f) / (lines.size * 0.92f)
        val fitFactor = min(maxAvailW / maxLineW, maxAvailH / textSizePx).coerceAtMost(1.0f)
        if (fitFactor < 1.0f) {
            textSizePx *= fitFactor
            fillPaint.textSize = textSizePx
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = textSizePx
            style = Paint.Style.STROKE
            strokeWidth = custom.clockOutlineWidthDp * scale
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = custom.clockOutlineColor.colorInt
        }

        val lineHeight = textSizePx * 0.92f
        val totalHeight = lineHeight * lines.size
        val startY = (hPx - totalHeight) / 2f + textSizePx * 0.78f

        lines.forEachIndexed { index, text ->
            val textWidth = fillPaint.measureText(text)
            val x = when (custom.clockAlignment) {
                HorizontalSlot.LEFT -> 4f * scale
                HorizontalSlot.CENTER -> (wPx - textWidth) / 2f
                HorizontalSlot.RIGHT -> (wPx - textWidth - 4f * scale).coerceAtLeast(0f)
            }
            val y = startY + index * lineHeight
            if (custom.clockOutlineWidthDp > 0.1f && custom.clockOutlineColor != GlassColorSwatch.TRANSPARENT) {
                canvas.drawText(text, x, y, strokePaint)
            }
            if (custom.clockFillColor != GlassColorSwatch.TRANSPARENT) {
                canvas.drawText(text, x, y, fillPaint)
            }
        }
        return bitmap
    }

    private fun toRoman(num: Int): String {
        if (num <= 0) return "0"
        val vals = intArrayOf(50, 40, 10, 9, 5, 4, 1)
        val syms = arrayOf("L", "XL", "X", "IX", "V", "IV", "I")
        var n = num
        val sb = StringBuilder()
        for (i in vals.indices) {
            while (n >= vals[i]) {
                n -= vals[i]
                sb.append(syms[i])
            }
        }
        return sb.toString()
    }

    /**
     * Renders full-widget Liquid Glass background using the active song's album art
     * with soft frosted veil, specular glass glare, and prismatic rim border.
     */
    fun renderAlbumArtGlassBackground(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        albumArt: Bitmap?,
        isPlaying: Boolean,
        isSpotify: Boolean,
        config: GlassConfig
    ): Bitmap {
        val rawScale = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
        val maxSidePx = 680f
        val maxDp = max(widthDp, heightDp).coerceAtLeast(100f)
        val scale = min(rawScale, maxSidePx / maxDp).coerceAtLeast(1.1f)

        val widthPx = (widthDp * scale).toInt().coerceAtLeast(140)
        val heightPx = (heightDp * scale).toInt().coerceAtLeast(90)
        val inset = 3f * scale
        val radius = config.cornerRadiusDp * scale

        val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clipPath)

        if (albumArt != null) {
            // Center-crop scale to fill widget frame cleanly
            val srcRatio = albumArt.width.toFloat() / albumArt.height.coerceAtLeast(1)
            val dstRatio = rect.width() / rect.height()
            val drawRect = if (srcRatio > dstRatio) {
                val scaledW = rect.height() * srcRatio
                val dx = (scaledW - rect.width()) / 2f
                RectF(rect.left - dx, rect.top, rect.right + dx, rect.bottom)
            } else {
                val scaledH = rect.width() / srcRatio
                val dy = (scaledH - rect.height()) / 2f
                RectF(rect.left, rect.top - dy, rect.right, rect.bottom + dy)
            }
            canvas.drawBitmap(albumArt, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

            // Frosted readability scrim so controls distributed across the frame pop clearly
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.left, rect.bottom,
                    intArrayOf(
                        Color.argb(145, 8, 14, 24),
                        Color.argb(95, 10, 18, 32),
                        Color.argb(180, 6, 10, 18)
                    ),
                    floatArrayOf(0f, 0.48f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, scrimPaint)
        } else {
            val topC = if (isSpotify) Color.argb(215, 22, 118, 66) else config.style.fillTop
            val botC = if (isSpotify) Color.argb(225, 11, 24, 38) else config.style.fillBottom
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    topC, botC, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, fallbackPaint)
        }

        // Liquid Glass top specular wave
        val specFactor = config.specularIntensity / 100f
        val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right * 0.7f, rect.top + rect.height() * 0.42f,
                Color.argb((72 * specFactor).toInt(), 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, wavePaint)

        // Subtle Spotify emerald glow when playing
        if (isPlaying) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    rect.centerX(), rect.bottom, rect.width() * 0.7f,
                    Color.argb(58, 30, 215, 96),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, glowPaint)
        }
        canvas.restore()

        val stroke = 1.6f * scale
        val borderRect = RectF(
            rect.left + stroke / 2f,
            rect.top + stroke / 2f,
            rect.right - stroke / 2f,
            rect.bottom - stroke / 2f
        )
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            shader = LinearGradient(
                borderRect.left, borderRect.top, borderRect.right, borderRect.bottom,
                Color.argb(225, 255, 255, 255),
                if (isSpotify) Color.argb(185, 30, 215, 96) else config.style.rimBottomRight,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(borderRect, radius, radius, borderPaint)
        return out
    }

    /**
     * Renders a full-month calendar grid inside Liquid Glass with day markers for
     * bank holidays / feriados (amber) and user calendar events (cyan).
     */
    fun renderMonthCalendarGrid(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        data: MonthCalendarData,
        config: GlassConfig,
        showHolidays: Boolean,
        contentScale: Float = 1.15f
    ): Bitmap {
        val rawScale = context.resources.displayMetrics.density.coerceIn(1.7f, 2.4f)
        val maxSidePx = 640f
        val maxDp = max(widthDp, heightDp).coerceAtLeast(100f)
        val scale = min(rawScale, maxSidePx / maxDp).coerceAtLeast(1.1f)
        val cScale = contentScale.coerceIn(0.80f, 1.40f)

        val wPx = (widthDp * scale).toInt().coerceAtLeast(220)
        val hPx = (heightDp * scale).toInt().coerceAtLeast(160)
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val padX = 6f * scale
        val padTop = 3f * scale
        val cal = Calendar.getInstance().apply { set(data.year, data.monthZeroBased, 1) }
        val monthTitle = SimpleDateFormat("MMMM yyyy", Locale("es", "ES"))
            .format(cal.time)
            .replaceFirstChar { it.uppercase() }

        val titleSize = (14.5f * cScale).coerceIn(12f, 21f) * scale
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.primaryTextColor
            textSize = titleSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(monthTitle, padX, padTop + titleSize * 0.95f, titlePaint)

        // Legend pills on right side of month header
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.secondaryTextColor
            textSize = (9.5f * cScale).coerceIn(8f, 13f) * scale
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rightEdge = wPx - padX
        if (showHolidays) {
            val holText = "Feriado"
            val holW = legendPaint.measureText(holText)
            canvas.drawText(holText, rightEdge - holW, padTop + titleSize * 0.9f, legendPaint)
            dotPaint.color = Color.parseColor("#FFD27D")
            canvas.drawCircle(rightEdge - holW - 6f * scale, padTop + titleSize * 0.72f, 3.0f * scale, dotPaint)

            val evText = "Evento"
            val evW = legendPaint.measureText(evText)
            val evX = rightEdge - holW - 18f * scale - evW
            canvas.drawText(evText, evX, padTop + titleSize * 0.9f, legendPaint)
            dotPaint.color = config.style.accentColor
            canvas.drawCircle(evX - 6f * scale, padTop + titleSize * 0.72f, 3.0f * scale, dotPaint)
        }

        val weekdays = arrayOf("L", "M", "X", "J", "V", "S", "D")
        val gridTop = padTop + titleSize + 13f * scale
        val colW = (wPx - padX * 2f) / 7f

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.secondaryTextColor
            textSize = (10.5f * cScale).coerceIn(9f, 14f) * scale
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        for (c in 0 until 7) {
            val cx = padX + colW * c + colW / 2f
            canvas.drawText(weekdays[c], cx, gridTop, headerPaint)
        }

        val totalCells = data.firstDayOfWeekOffset + data.daysInMonth
        val rows = ((totalCells + 6) / 7).coerceIn(4, 6)
        val daysStartY = gridTop + 6f * scale
        val availH = (hPx - daysStartY - 2f * scale).coerceAtLeast(60f)
        val rowH = availH / rows

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (min(colW, rowH) * (0.48f * cScale).coerceIn(0.38f, 0.64f))
                .coerceIn(10f * scale, 18f * scale)
            textAlign = Paint.Align.CENTER
        }
        val todayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.style.accentColor
        }
        val holidayBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 210, 125)
        }
        val holidayBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.0f * scale
            color = Color.argb(175, 255, 210, 125)
        }

        for (day in 1..data.daysInMonth) {
            val idx = data.firstDayOfWeekOffset + (day - 1)
            val r = idx / 7
            val c = idx % 7
            val cx = padX + colW * c + colW / 2f
            val cy = daysStartY + rowH * r + rowH / 2f

            val isToday = day == data.todayDay
            val hasHoliday = showHolidays && data.holidayDays.containsKey(day)
            val hasEvent = data.eventDays.contains(day)
            val circleR = (min(colW, rowH) * 0.40f)

            if (isToday) {
                canvas.drawCircle(cx, cy - 1f * scale, circleR, todayBgPaint)
            } else if (hasHoliday) {
                canvas.drawCircle(cx, cy - 1f * scale, circleR * 0.92f, holidayBgPaint)
                canvas.drawCircle(cx, cy - 1f * scale, circleR * 0.92f, holidayBorderPaint)
            }

            dayPaint.color = when {
                isToday -> Color.parseColor("#061322")
                hasHoliday -> Color.parseColor("#FFE09A")
                else -> config.style.primaryTextColor
            }
            dayPaint.typeface = if (isToday || hasHoliday || hasEvent) {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            } else {
                Typeface.SANS_SERIF
            }

            val textBounds = Rect()
            val label = day.toString()
            dayPaint.getTextBounds(label, 0, label.length, textBounds)
            canvas.drawText(label, cx, cy + textBounds.height() * 0.32f - 1.5f * scale, dayPaint)

            // Marker dots below the day number
            val dotY = cy + circleR * 0.72f
            val dotRadius = 2.0f * scale
            if (hasEvent && hasHoliday) {
                dotPaint.color = if (isToday) Color.parseColor("#061322") else config.style.accentColor
                canvas.drawCircle(cx - 3f * scale, dotY, dotRadius, dotPaint)
                dotPaint.color = Color.parseColor("#FFD27D")
                canvas.drawCircle(cx + 3f * scale, dotY, dotRadius, dotPaint)
            } else if (hasEvent) {
                dotPaint.color = if (isToday) Color.parseColor("#061322") else config.style.accentColor
                canvas.drawCircle(cx, dotY, dotRadius, dotPaint)
            } else if (hasHoliday) {
                dotPaint.color = Color.parseColor("#FFD27D")
                canvas.drawCircle(cx, dotY, dotRadius, dotPaint)
            }
        }

        return bitmap
    }

    /**
     * Renders temperature text in the chosen WeatherFontFamily for crisp typography on RemoteViews.
     */
    fun renderWeatherTemperatureBitmap(
        context: Context,
        tempText: String,
        fontFamily: GlassFontFamily,
        textColor: Int,
        spSize: Float,
        centered: Boolean
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontFamily.toTypeface(2)
            textSize = spSize * scale
            color = textColor
            setShadowLayer(4f * scale, 0f, 1.5f * scale, Color.argb(65, 0, 0, 0))
        }
        val textW = paint.measureText(tempText).coerceAtLeast(40f)
        val wPx = (textW + 16f * scale).toInt()
        val hPx = (spSize * scale * 1.18f).toInt().coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val x = if (centered) (wPx - textW) / 2f else 2f * scale
        val y = hPx * 0.80f
        canvas.drawText(tempText, x, y, paint)
        return bmp
    }

    /**
     * Renders rich 3D Liquid Glass or Minimal Line weather illustrations.
     */
    fun renderWeatherIllustration(
        context: Context,
        weatherCode: Int,
        isDay: Boolean,
        pack: WeatherIconPack,
        sizeDp: Float = 56f
    ): Bitmap {
        val scale = context.resources.displayMetrics.density.coerceIn(1.8f, 2.5f)
        val sizePx = (sizeDp * scale).toInt().coerceAtLeast(96)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = sizePx / 48f

        val isLine = pack == WeatherIconPack.MINIMAL_LINE
        val isSun = weatherCode in listOf(0, 1)
        val isPartly = weatherCode == 2
        val isRain = weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82)
        val isSnow = weatherCode in listOf(71, 73, 75, 77, 85, 86)
        val isStorm = weatherCode in listOf(95, 96, 99)

        if (isLine) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.0f * s
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = Color.WHITE
            }
            if (isSun || isPartly) {
                val cx = if (isPartly) 31f * s else 24f * s
                val cy = if (isPartly) 18f * s else 24f * s
                val r = if (isPartly) 7f * s else 10f * s
                linePaint.color = if (isDay) Color.parseColor("#FFD54F") else Color.parseColor("#B8D4FF")
                canvas.drawCircle(cx, cy, r, linePaint)
                if (!isPartly) {
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        canvas.drawLine(
                            cx + (13f * s * cos(a)).toFloat(), cy + (13f * s * sin(a)).toFloat(),
                            cx + (17f * s * cos(a)).toFloat(), cy + (17f * s * sin(a)).toFloat(),
                            linePaint
                        )
                    }
                }
            }
            if (!isSun) {
                linePaint.color = Color.WHITE
                val cloudRect = RectF(10f * s, 21f * s, 36f * s, 34f * s)
                canvas.drawRoundRect(cloudRect, 7f * s, 7f * s, linePaint)
            }
            if (isRain) {
                linePaint.color = Color.parseColor("#7DE8FF")
                canvas.drawLine(17f * s, 37f * s, 15f * s, 43f * s, linePaint)
                canvas.drawLine(24f * s, 37f * s, 22f * s, 43f * s, linePaint)
                canvas.drawLine(31f * s, 37f * s, 29f * s, 43f * s, linePaint)
            } else if (isStorm) {
                linePaint.color = Color.parseColor("#FFD27D")
                canvas.drawLine(25f * s, 34f * s, 21f * s, 40f * s, linePaint)
                canvas.drawLine(21f * s, 40f * s, 26f * s, 40f * s, linePaint)
                canvas.drawLine(26f * s, 40f * s, 22f * s, 46f * s, linePaint)
            } else if (isSnow) {
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B8F2FF") }
                canvas.drawCircle(17f * s, 39f * s, 2f * s, dot)
                canvas.drawCircle(24f * s, 42f * s, 2f * s, dot)
                canvas.drawCircle(31f * s, 39f * s, 2f * s, dot)
            }
            return bmp
        }

        // GLASS_3D: Luminous Liquid Glass 3D weather illustrations
        if (isSun || isPartly) {
            val cx = if (isPartly) 31f * s else 24f * s
            val cy = if (isPartly) 18f * s else 24f * s
            val r = if (isPartly) 8.5f * s else 12.5f * s

            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r * 1.8f,
                    if (isDay) Color.argb(120, 255, 213, 79) else Color.argb(110, 145, 195, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, r * 1.75f, glow)

            val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - r * 0.35f, cy - r * 0.35f, r * 1.4f,
                    if (isDay) intArrayOf(Color.parseColor("#FFF4B8"), Color.parseColor("#FFB300"))
                    else intArrayOf(Color.parseColor("#F0F6FF"), Color.parseColor("#7CA8FF")),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, r, orb)
        }

        if (!isSun) {
            val cloudTopY = if (isRain || isStorm || isSnow) 14f * s else 17f * s
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    10f * s, cloudTopY, 36f * s, cloudTopY + 18f * s,
                    Color.argb(235, 255, 255, 255),
                    Color.argb(145, 195, 224, 255),
                    Shader.TileMode.CLAMP
                )
            }
            val cloudPath = Path().apply {
                addCircle(19f * s, cloudTopY + 8f * s, 7.5f * s, Path.Direction.CW)
                addCircle(28f * s, cloudTopY + 6.5f * s, 9f * s, Path.Direction.CW)
                addRoundRect(
                    RectF(10f * s, cloudTopY + 7f * s, 38f * s, cloudTopY + 18f * s),
                    6f * s, 6f * s, Path.Direction.CW
                )
            }
            canvas.drawPath(cloudPath, cloudPaint)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.0f * s
                color = Color.argb(190, 255, 255, 255)
            }
            canvas.drawPath(cloudPath, rimPaint)
        }

        if (isRain) {
            val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#7DE8FF")
                strokeWidth = 2.4f * s
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(17f * s, 35f * s, 14.5f * s, 42f * s, dropPaint)
            canvas.drawLine(24f * s, 35f * s, 21.5f * s, 42f * s, dropPaint)
            canvas.drawLine(31f * s, 35f * s, 28.5f * s, 42f * s, dropPaint)
        } else if (isStorm) {
            val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFD27D")
                style = Paint.Style.FILL
            }
            val bolt = Path().apply {
                moveTo(25f * s, 32f * s)
                lineTo(19f * s, 39.5f * s)
                lineTo(23.5f * s, 39.5f * s)
                lineTo(21f * s, 46f * s)
                lineTo(29f * s, 37.5f * s)
                lineTo(24.5f * s, 37.5f * s)
                close()
            }
            canvas.drawPath(bolt, boltPaint)
        } else if (isSnow) {
            val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6F8FF")
            }
            canvas.drawCircle(16f * s, 37f * s, 2.2f * s, snowPaint)
            canvas.drawCircle(24f * s, 40.5f * s, 2.2f * s, snowPaint)
            canvas.drawCircle(32f * s, 37f * s, 2.2f * s, snowPaint)
        }

        return bmp
    }

    fun renderGlassAlbumArt(
        context: Context,
        source: Bitmap?,
        sizeDp: Float = 68f
    ): Bitmap = renderCenteredSongOrb(
        context = context,
        source = source,
        isPlaying = false,
        isSpotify = false,
        config = GlassPreferences.getConfig(context),
        sizeDp = sizeDp
    )
}

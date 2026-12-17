/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 * Liquid Glass RenderNode + AGSL shader pipeline inspired by Morphe Patches (GPLv3).
 */

package org.breezyweather.ui.theme.glass

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.RequiresApi
import java.util.Random
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Per-surface renderer that draws a Liquid Glass shape (shadow, blurred & refracted backdrop,
 * readability tint, inner glow/shade, optional grain, specular rim, and hairline outline).
 */
class GlassSurfaceRenderer(name: String) {

    private val blurNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RenderNode("${name}_blur")
    } else {
        null
    }
    private val refractionNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RenderNode("${name}_refraction")
    } else {
        null
    }

    private var runtimeShader: RuntimeShader? = null
    private var shaderFailed = false

    private var cachedBlurKey: Long = Long.MIN_VALUE
    private var cachedBlurEffect: RenderEffect? = null

    private var lastRefractionShiftPx = -1f
    private var lastRefractionW = -1f
    private var lastRefractionH = -1f
    private var lastRefractionR = -1f
    private var lastRefractionSourceLeft = Float.NaN
    private var lastRefractionSourceTop = Float.NaN

    private val clipPath = Path()
    private val shadowClipPath = Path()
    private val shaderMatrix = Matrix()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cachedGrainPercent = -1

    fun draw(
        canvas: Canvas,
        density: Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        backdropNode: RenderNode?,
        originXInBackdrop: Float,
        originYInBackdrop: Float,
        config: GlassStyleConfig,
        isDark: Boolean,
        @ColorInt fallbackBackgroundColor: Int,
    ) {
        if (width <= 0f || height <= 0f) return

        val cornerRadius = if (config.roundedEnds) {
            min(width, height) * 0.5f
        } else {
            min(config.cornerRadiusDp * density, min(width, height) * 0.5f)
        }

        // 1. Outer shadow (drawn outside the clipped shape)
        drawShadow(canvas, density, left, top, width, height, cornerRadius)

        // 2. Backdrop blur + readability + refraction (API 31+ / 33+)
        val drewBackdrop = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            canvas.isHardwareAccelerated &&
            backdropNode != null &&
            backdropNode.hasDisplayList() &&
            config.blurPercent > 0
        ) {
            drawBlurredBackdrop(
                canvas = canvas,
                density = density,
                left = left,
                top = top,
                width = width,
                height = height,
                cornerRadius = cornerRadius,
                backdropNode = backdropNode,
                originXInBackdrop = originXInBackdrop,
                originYInBackdrop = originYInBackdrop,
                config = config,
                isDark = isDark,
                fallbackBackgroundColor = fallbackBackgroundColor,
            )
            true
        } else {
            false
        }

        // 3. Tint / Opacity overlay (or fallback solid translucent fill)
        clipPath.rewind()
        clipPath.addRoundRect(left, top, left + width, top + height, cornerRadius, cornerRadius, Path.Direction.CW)

        val saveCount = canvas.save()
        canvas.clipPath(clipPath)

        val opacityAlpha = (config.opacityPercent.coerceIn(0, 100) / 100f * 255f).roundToInt()
        val tintBase = if (isDark) Color.BLACK else Color.WHITE
        if (!drewBackdrop) {
            // Keep the card weather-colored instead of flat gray while the backdrop is not ready yet.
            fillPaint.shader = null
            fillPaint.color = fallbackBackgroundColor
            canvas.drawRect(left, top, left + width, top + height, fillPaint)
        }
        val tintAlpha = if (drewBackdrop) opacityAlpha else max(opacityAlpha, 96)
        if (tintAlpha > 0) {
            fillPaint.shader = null
            fillPaint.color = (tintAlpha shl 24) or (tintBase and 0x00FFFFFF)
            canvas.drawRect(left, top, left + width, top + height, fillPaint)
        }

        // 4. Optional fine acrylic grain
        drawGrain(canvas, left, top, width, height, config.grainPercent)

        // 5. Inner top glow & bottom shade
        if (config.shinePercent > 0) {
            val shineFactor = config.shinePercent.coerceIn(0, 100) / 100f
            val topAlpha = (if (isDark) 0.10f else 0.22f) * shineFactor
            val bottomAlpha = (if (isDark) 0.18f else 0.08f) * shineFactor

            drawVerticalGradient(
                canvas = canvas,
                left = left,
                top = top,
                width = width,
                height = height,
                startY = 0f,
                endY = 0.5f,
                startColor = whiteWithAlpha(topAlpha),
                endColor = 0x00FFFFFF,
            )
            drawVerticalGradient(
                canvas = canvas,
                left = left,
                top = top,
                width = width,
                height = height,
                startY = 0.6f,
                endY = 1f,
                startColor = 0x00000000,
                endColor = blackWithAlpha(bottomAlpha),
            )
        }

        canvas.restoreToCount(saveCount)

        // 6. Specular rim & hairline outline
        if (config.shinePercent > 0) {
            drawRim(canvas, density, left, top, width, height, cornerRadius, config.shinePercent, isDark)
        }
        drawHairline(canvas, density, left, top, width, height, cornerRadius, isDark)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun drawBlurredBackdrop(
        canvas: Canvas,
        density: Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        backdropNode: RenderNode,
        originXInBackdrop: Float,
        originYInBackdrop: Float,
        config: GlassStyleConfig,
        isDark: Boolean,
        @ColorInt fallbackBackgroundColor: Int,
    ) {
        val bNode = blurNode ?: return

        val blurRadiusPx = config.blurPercent.coerceIn(0, 100) * MAX_BLUR_RADIUS_DP * density / 100f
        val refractionEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            config.refractionPercent > 0 &&
            !shaderFailed
        val shiftPx = if (refractionEnabled) {
            config.refractionPercent.coerceIn(0, 100) / 100f * MAX_SHIFT_DP * density
        } else {
            0f
        }
        val refractionMargin = ceil(shiftPx).toInt()
        val blurMargin = ceil(blurRadiusPx).toInt() + refractionMargin

        val boxLeft = floor(originXInBackdrop).toInt()
        val boxTop = floor(originYInBackdrop).toInt()
        val boxWidth = ceil(originXInBackdrop + width).toInt() - boxLeft
        val boxHeight = ceil(originYInBackdrop + height).toInt() - boxTop

        val recordLeft = boxLeft - blurMargin
        val recordTop = boxTop - blurMargin
        val recordWidth = boxWidth + 2 * blurMargin
        val recordHeight = boxHeight + 2 * blurMargin

        if (recordWidth <= 0 || recordHeight <= 0) return

        // Update cached RenderEffect if blur/readability/dark changed
        val key = (config.blurPercent.toLong() shl 16) or
            (config.readabilityPercent.toLong() shl 8) or
            (if (isDark) 1L else 0L)
        if (key != cachedBlurKey || cachedBlurEffect == null) {
            cachedBlurKey = key
            cachedBlurEffect = createBlurAndReadabilityEffect(
                blurRadiusPx = blurRadiusPx,
                readabilityPercent = config.readabilityPercent,
                isDark = isDark,
            )
            bNode.setRenderEffect(cachedBlurEffect)
        }

        bNode.setPosition(0, 0, recordWidth, recordHeight)
        val rec = bNode.beginRecording(recordWidth, recordHeight)
        try {
            rec.drawColor(fallbackBackgroundColor)
            rec.translate(-recordLeft.toFloat(), -recordTop.toFloat())
            rec.drawRenderNode(backdropNode)
        } finally {
            bNode.endRecording()
        }

        clipPath.rewind()
        clipPath.addRoundRect(left, top, left + width, top + height, cornerRadius, cornerRadius, Path.Direction.CW)

        val saveCount = canvas.save()
        canvas.clipPath(clipPath)
        val drawOffsetX = left - (originXInBackdrop - recordLeft)
        val drawOffsetY = top - (originYInBackdrop - recordTop)
        canvas.translate(drawOffsetX, drawOffsetY)

        if (refractionEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sourceLeft = (originXInBackdrop - recordLeft)
            val sourceTop = (originYInBackdrop - recordTop)
            drawRefracted(
                canvas = canvas,
                density = density,
                source = bNode,
                sourceLeft = sourceLeft,
                sourceTop = sourceTop,
                width = width,
                height = height,
                radius = cornerRadius,
                shiftPx = shiftPx,
                marginPx = refractionMargin,
            )
        } else {
            canvas.drawRenderNode(bNode)
        }

        canvas.restoreToCount(saveCount)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun createBlurAndReadabilityEffect(
        blurRadiusPx: Float,
        readabilityPercent: Int,
        isDark: Boolean,
    ): RenderEffect {
        val colors = ColorMatrix().apply {
            setSaturation(SATURATION)
            if (readabilityPercent > 0) {
                val amount = readabilityPercent.coerceIn(0, 100) * MAX_READABILITY / 100f
                val scale = 1f - amount
                val offset = if (isDark) 0f else 255f * amount
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            scale, 0f, 0f, 0f, offset,
                            0f, scale, 0f, 0f, offset,
                            0f, 0f, scale, 0f, offset,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                )
            }
        }
        val blurEffect = RenderEffect.createBlurEffect(
            max(1f, blurRadiusPx),
            max(1f, blurRadiusPx),
            Shader.TileMode.CLAMP,
        )
        val colorEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(colors))
        return RenderEffect.createChainEffect(colorEffect, blurEffect)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun drawRefracted(
        canvas: Canvas,
        density: Float,
        source: RenderNode,
        sourceLeft: Float,
        sourceTop: Float,
        width: Float,
        height: Float,
        radius: Float,
        shiftPx: Float,
        marginPx: Int,
    ) {
        val rNode = refractionNode
        if (rNode == null || shaderFailed) {
            canvas.drawRenderNode(source)
            return
        }

        val shader = runtimeShader ?: try {
            RuntimeShader(REFRACTION_AGSL).also { runtimeShader = it }
        } catch (_: Throwable) {
            shaderFailed = true
            canvas.drawRenderNode(source)
            return
        }

        val nodeW = ceil(width).toInt() + 2 * marginPx
        val nodeH = ceil(height).toInt() + 2 * marginPx
        if (nodeW <= 0 || nodeH <= 0) {
            canvas.drawRenderNode(source)
            return
        }

        rNode.setPosition(0, 0, nodeW, nodeH)
        val rec = rNode.beginRecording(nodeW, nodeH)
        try {
            rec.translate(-(sourceLeft - marginPx), -(sourceTop - marginPx))
            rec.drawRenderNode(source)
        } finally {
            rNode.endRecording()
        }

        val minHalf = min(width, height) * 0.5f
        val clampedRadius = min(radius, minHalf)
        val bandPx = min(minHalf, BAND_DP * density)

        if (lastRefractionShiftPx != shiftPx ||
            lastRefractionW != width ||
            lastRefractionH != height ||
            lastRefractionR != clampedRadius ||
            lastRefractionSourceLeft != sourceLeft ||
            lastRefractionSourceTop != sourceTop
        ) {
            shader.setFloatUniform("origin", marginPx.toFloat(), marginPx.toFloat())
            shader.setFloatUniform("size", width, height)
            shader.setFloatUniform("radius", clampedRadius)
            shader.setFloatUniform("shift", shiftPx)
            shader.setFloatUniform("band", bandPx)
            rNode.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"))

            lastRefractionShiftPx = shiftPx
            lastRefractionW = width
            lastRefractionH = height
            lastRefractionR = clampedRadius
            lastRefractionSourceLeft = sourceLeft
            lastRefractionSourceTop = sourceTop
        }

        canvas.translate(sourceLeft - marginPx, sourceTop - marginPx)
        canvas.drawRenderNode(rNode)
    }

    private fun drawShadow(
        canvas: Canvas,
        density: Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
    ) {
        shadowPaint.setShadowLayer(6f * density, 0f, 1f * density, 0x24000000)
        shadowClipPath.rewind()
        shadowClipPath.addRoundRect(left, top, left + width, top + height, cornerRadius, cornerRadius, Path.Direction.CW)

        val saveCount = canvas.save()
        canvas.clipOutPath(shadowClipPath)
        val inset = 1f
        val shadowRadius = max(0f, cornerRadius - inset)
        canvas.drawRoundRect(
            left + inset,
            top + inset,
            left + width - inset,
            top + height - inset,
            shadowRadius,
            shadowRadius,
            shadowPaint,
        )
        canvas.restoreToCount(saveCount)
    }

    private fun drawGrain(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        grainPercent: Int,
    ) {
        val clamped = grainPercent.coerceIn(0, 100)
        if (clamped <= 0) return

        if (cachedGrainPercent != clamped) {
            cachedGrainPercent = clamped
            if (grainPaint.shader == null) {
                val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE)
                val random = Random(GRAIN_SEED)
                for (i in pixels.indices) {
                    pixels[i] = if (random.nextBoolean()) Color.WHITE else Color.BLACK
                }
                val bitmap = Bitmap.createBitmap(pixels, GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
                grainPaint.shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            }
            grainPaint.alpha = (0.06f * clamped / 100f * 255f).roundToInt()
        }
        canvas.drawRect(left, top, left + width, top + height, grainPaint)
    }

    private fun drawVerticalGradient(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        startY: Float,
        endY: Float,
        @ColorInt startColor: Int,
        @ColorInt endColor: Int,
    ) {
        val gradient = LinearGradient(0f, startY, 0f, endY, startColor, endColor, Shader.TileMode.CLAMP)
        shaderMatrix.setScale(width, height)
        shaderMatrix.postTranslate(left, top)
        gradient.setLocalMatrix(shaderMatrix)
        fillPaint.shader = gradient
        canvas.drawRect(left, top, left + width, top + height, fillPaint)
    }

    private fun drawRim(
        canvas: Canvas,
        density: Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        shinePercent: Int,
        isDark: Boolean,
    ) {
        val factor = shinePercent.coerceIn(0, 100) / 100f
        val strokeWidth = (1f + 0.5f * factor) * density
        val inset = strokeWidth * 0.5f
        if (width <= 2f * inset || height <= 2f * inset) return

        rimPaint.strokeWidth = strokeWidth
        val startAlpha = (if (isDark) 0.55f else 0.85f) * factor
        val endAlpha = (if (isDark) 0.25f else 0.40f) * factor

        val gradient = LinearGradient(
            0f, 0f, 1f, 1f,
            intArrayOf(whiteWithAlpha(startAlpha), 0x00FFFFFF, whiteWithAlpha(endAlpha)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        shaderMatrix.setScale(width, height)
        shaderMatrix.postTranslate(left, top)
        gradient.setLocalMatrix(shaderMatrix)
        rimPaint.shader = gradient

        val rimRadius = max(0f, cornerRadius - inset)
        canvas.drawRoundRect(
            left + inset,
            top + inset,
            left + width - inset,
            top + height - inset,
            rimRadius,
            rimRadius,
            rimPaint,
        )
    }

    private fun drawHairline(
        canvas: Canvas,
        density: Float,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerRadius: Float,
        isDark: Boolean,
    ) {
        val strokeWidth = 1f * density
        val inset = strokeWidth * 0.5f
        if (width <= 2f * inset || height <= 2f * inset) return

        hairlinePaint.strokeWidth = strokeWidth
        hairlinePaint.color = if (isDark) 0x1AFFFFFF else 0x1F000000
        val r = max(0f, cornerRadius - inset)
        canvas.drawRoundRect(
            left + inset,
            top + inset,
            left + width - inset,
            top + height - inset,
            r,
            r,
            hairlinePaint,
        )
    }

    private fun whiteWithAlpha(alpha: Float): Int {
        return ((alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24) or 0x00FFFFFF
    }

    private fun blackWithAlpha(alpha: Float): Int {
        return (alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24
    }

    companion object {
        private const val MAX_BLUR_RADIUS_DP = 32f
        private const val SATURATION = 1.4f
        private const val MAX_READABILITY = 0.45f
        private const val MAX_SHIFT_DP = 12f
        private const val BAND_DP = 20f
        private const val GRAIN_SIZE = 64
        private const val GRAIN_SEED = 0x6C617373L

        private const val REFRACTION_AGSL = """
            uniform shader content;
            uniform float2 origin;
            uniform float2 size;
            uniform float radius;
            uniform float shift;
            uniform float band;
            float sdRoundRect(float2 p, float2 halfSize, float r) {
                float2 q = abs(p) - halfSize + float2(r);
                return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
            }
            half4 main(float2 coord) {
                float2 halfSize = size * 0.5;
                float2 p = coord - origin - halfSize;
                float d = sdRoundRect(p, halfSize, radius);
                if (d > 0.0 || d < -band) {
                    return content.eval(coord);
                }
                float dx = sdRoundRect(p + float2(1.0, 0.0), halfSize, radius)
                         - sdRoundRect(p - float2(1.0, 0.0), halfSize, radius);
                float dy = sdRoundRect(p + float2(0.0, 1.0), halfSize, radius)
                         - sdRoundRect(p - float2(0.0, 1.0), halfSize, radius);
                float2 grad = float2(dx, dy);
                float len = length(grad);
                float2 n = len > 1e-4 ? grad / len : float2(0.0);
                float t = 1.0 + d / band;
                float bump = sin(3.14159265 * t);
                return content.eval(coord + n * (shift * bump));
            }
        """
    }
}

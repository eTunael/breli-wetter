/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 */

package org.breezyweather.ui.main.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import org.breezyweather.ui.theme.weatherView.WeatherView

/**
 * Modern layered gradient backdrop with soft aurora glows.
 * Colors adapt to weather conditions and day/night theme, while staying
 * legible for the white header text and the glass cards drawn on top.
 */
class ModernWeatherBackgroundView(context: Context) : View(context), WeatherView {

    override var weatherKind: Int = WeatherView.WEATHER_KIND_NULL
        private set
    private var daytime: Boolean = true
    private var darkMode: Boolean = false

    private var bitmap: Bitmap? = null
    private var bitmapDirty = true
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    init {
        setWillNotDraw(false)
    }

    override fun setWeather(weatherKind: Int, daytime: Boolean, darkMode: Boolean) {
        if (this.weatherKind == weatherKind && this.daytime == daytime && this.darkMode == darkMode) {
            return
        }
        this.weatherKind = weatherKind
        this.daytime = daytime
        this.darkMode = darkMode
        bitmapDirty = true
        invalidate()
    }

    override fun onScroll(scrollY: Int) = Unit

    override fun setDrawable(drawable: Boolean) {
        if (drawable) invalidate()
    }

    override fun setDoAnimate(animate: Boolean) = Unit

    override fun setGravitySensorEnabled(enabled: Boolean) = Unit

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bitmap?.recycle()
        bitmap = null
        bitmapDirty = true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        bitmap?.recycle()
        bitmap = null
        bitmapDirty = true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val cached = bitmap
        val frame = if (cached == null || bitmapDirty || cached.isRecycled ||
            cached.width != width || cached.height != height
        ) {
            cached?.recycle()
            renderBitmap(width, height).also {
                bitmap = it
                bitmapDirty = false
            }
        } else {
            cached
        }
        canvas.drawBitmap(frame, 0f, 0f, bitmapPaint)
    }

    private fun renderBitmap(w: Int, h: Int): Bitmap {
        val palette = paletteFor(weatherKind, daytime, darkMode)
        val night = darkMode || !daytime
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.shader = LinearGradient(
            0f,
            0f,
            w * 0.3f,
            h.toFloat(),
            intArrayOf(palette.top, palette.middle, palette.bottom),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        drawGlow(
            canvas, paint, w * 0.88f, h * 0.07f, w * 0.95f,
            palette.accentA, if (night) 95 else 80
        )
        drawGlow(
            canvas, paint, -w * 0.05f, h * 0.36f, w * 0.90f,
            palette.accentB, if (night) 85 else 60
        )
        drawGlow(
            canvas, paint, w * 0.85f, h * 0.82f, w * 1.0f,
            palette.accentC, if (night) 55 else 70
        )

        paint.shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h * 0.52f,
            Color.argb(if (night) 22 else 38, 255, 255, 255),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)

        return bmp
    }

    private fun drawGlow(
        canvas: Canvas,
        paint: Paint,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int,
        alpha: Int,
    ) {
        if (radius <= 0f) return
        val center = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        val edge = Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))
        paint.shader = RadialGradient(cx, cy, radius, center, edge, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private data class ModernPalette(
        val top: Int,
        val middle: Int,
        val bottom: Int,
        val accentA: Int,
        val accentB: Int,
        val accentC: Int,
    )

    companion object {
        private val DAY_CLEAR = ModernPalette(
            top = 0xFF2F6FD8.toInt(),
            middle = 0xFF6BA6F2.toInt(),
            bottom = 0xFFE7F2FF.toInt(),
            accentA = 0xFF6EE7F9.toInt(),
            accentB = 0xFFFFC6E8.toInt(),
            accentC = 0xFFFFFFFF.toInt()
        )
        private val DAY_CLOUD = ModernPalette(
            top = 0xFF3F68A8.toInt(),
            middle = 0xFF7EA4D4.toInt(),
            bottom = 0xFFE8F0FA.toInt(),
            accentA = 0xFF7DD3FC.toInt(),
            accentB = 0xFFD8B4FE.toInt(),
            accentC = 0xFFFDE68A.toInt()
        )
        private val DAY_CLOUDY = ModernPalette(
            top = 0xFF45618E.toInt(),
            middle = 0xFF85A1C4.toInt(),
            bottom = 0xFFEBF0F7.toInt(),
            accentA = 0xFF7DD3FC.toInt(),
            accentB = 0xFFC4B5FD.toInt(),
            accentC = 0xFFE0F2FE.toInt()
        )
        private val DAY_RAIN = ModernPalette(
            top = 0xFF2A4068.toInt(),
            middle = 0xFF5879A6.toInt(),
            bottom = 0xFFDDE6F2.toInt(),
            accentA = 0xFF67E8F9.toInt(),
            accentB = 0xFFA78BFA.toInt(),
            accentC = 0xFF93C5FD.toInt()
        )
        private val DAY_SNOW = ModernPalette(
            top = 0xFF4A6C9E.toInt(),
            middle = 0xFF90B4DC.toInt(),
            bottom = 0xFFF1F6FF.toInt(),
            accentA = 0xFFBAE6FD.toInt(),
            accentB = 0xFFE9D5FF.toInt(),
            accentC = 0xFFFFFFFF.toInt()
        )
        private val DAY_WIND = ModernPalette(
            top = 0xFF22697F.toInt(),
            middle = 0xFF64A8BA.toInt(),
            bottom = 0xFFE4F4F6.toInt(),
            accentA = 0xFF99F6E4.toInt(),
            accentB = 0xFFA5B4FC.toInt(),
            accentC = 0xFFFDE68A.toInt()
        )
        private val NIGHT_DEFAULT = ModernPalette(
            top = 0xFF0A1430.toInt(),
            middle = 0xFF1A2A52.toInt(),
            bottom = 0xFF35426F.toInt(),
            accentA = 0xFF4C7DFF.toInt(),
            accentB = 0xFF8B5CF6.toInt(),
            accentC = 0xFF2DD4BF.toInt()
        )

        private fun paletteFor(weatherKind: Int, daytime: Boolean, darkMode: Boolean): ModernPalette {
            if (darkMode || !daytime) return NIGHT_DEFAULT
            return when (weatherKind) {
                WeatherView.WEATHER_KIND_CLEAR -> DAY_CLEAR
                WeatherView.WEATHER_KIND_CLOUD -> DAY_CLOUD
                WeatherView.WEATHER_KIND_CLOUDY,
                WeatherView.WEATHER_KIND_FOG,
                WeatherView.WEATHER_KIND_HAZE -> DAY_CLOUDY
                WeatherView.WEATHER_KIND_RAINY,
                WeatherView.WEATHER_KIND_SLEET,
                WeatherView.WEATHER_KIND_THUNDER,
                WeatherView.WEATHER_KIND_THUNDERSTORM -> DAY_RAIN
                WeatherView.WEATHER_KIND_SNOW,
                WeatherView.WEATHER_KIND_HAIL -> DAY_SNOW
                WeatherView.WEATHER_KIND_WIND -> DAY_WIND
                else -> DAY_CLOUDY
            }
        }

        fun topColor(weatherKind: Int, daytime: Boolean, darkMode: Boolean): Int =
            paletteFor(weatherKind, daytime, darkMode).top

        fun middleColor(weatherKind: Int, daytime: Boolean, darkMode: Boolean): Int =
            paletteFor(weatherKind, daytime, darkMode).middle
    }
}

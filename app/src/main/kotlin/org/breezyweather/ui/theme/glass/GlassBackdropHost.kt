/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 * Liquid Glass backdrop host for both View cards and Compose navigation bars.
 */

package org.breezyweather.ui.theme.glass

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.RenderNode
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.annotation.ColorInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import java.lang.ref.WeakReference

/**
 * Coordinates backdrop recording (weather sky for cards, full page for the floating bottom bar)
 * and notifies observers when the backdrop changes.
 */
class GlassBackdropRegistry {

    val weatherBackdropNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RenderNode("breli_weather_backdrop").apply { setClipToBounds(false) }
    } else {
        null
    }

    val pageBackdropNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        RenderNode("breli_page_backdrop").apply { setClipToBounds(false) }
    } else {
        null
    }

    private var rootViewRef: WeakReference<View>? = null
    private val rootWindowLoc = IntArray(2)

    @Volatile
    var isDarkGlass: Boolean = true

    @ColorInt
    @Volatile
    var fallbackBackgroundColor: Int = Color.BLACK

    /**
     * Incremented whenever the backdrop is re-recorded, triggering Compose glass surfaces to redraw.
     */
    var frameVersion by mutableLongStateOf(0L)
        private set

    fun attachRootView(view: View) {
        rootViewRef = WeakReference(view)
    }

    fun getRootWindowLocation(): IntArray {
        val root = rootViewRef?.get()
        if (root != null && root.isAttachedToWindow) {
            root.getLocationInWindow(rootWindowLoc)
        } else {
            rootWindowLoc[0] = 0
            rootWindowLoc[1] = 0
        }
        return rootWindowLoc
    }

    fun recordWeatherBackdrop(width: Int, height: Int, drawBlock: (Canvas) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || width <= 0 || height <= 0) return
        val node = weatherBackdropNode ?: return
        node.setPosition(0, 0, width, height)
        val rec = node.beginRecording(width, height)
        try {
            drawBlock(rec)
        } finally {
            node.endRecording()
        }
    }

    fun recordPageBackdrop(width: Int, height: Int, drawBlock: (Canvas) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || width <= 0 || height <= 0) return
        val node = pageBackdropNode ?: return
        node.setPosition(0, 0, width, height)
        val rec = node.beginRecording(width, height)
        try {
            drawBlock(rec)
        } finally {
            node.endRecording()
        }
        frameVersion++
    }

    fun notifyBackdropChanged() {
        frameVersion++
    }
}

/**
 * Drawable applied to weather cards in [org.breezyweather.ui.main.adapters.main.holder.AbstractMainCardViewHolder]
 * to render the live Liquid Glass effect over the animated weather background.
 */
class GlassCardDrawable(
    private val cardView: View,
    private val registry: GlassBackdropRegistry,
    private val configProvider: () -> GlassStyleConfig,
) : Drawable() {

    private val renderer = GlassSurfaceRenderer("card")
    private val cardLoc = IntArray(2)

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        cardView.getLocationInWindow(cardLoc)
        val rootLoc = registry.getRootWindowLocation()
        val originX = (cardLoc[0] - rootLoc[0]).toFloat()
        val originY = (cardLoc[1] - rootLoc[1]).toFloat()

        renderer.draw(
            canvas = canvas,
            density = cardView.resources.displayMetrics.density,
            left = 0f,
            top = 0f,
            width = w,
            height = h,
            backdropNode = registry.weatherBackdropNode,
            originXInBackdrop = originX,
            originYInBackdrop = originY,
            config = configProvider(),
            isDark = registry.isDarkGlass,
            fallbackBackgroundColor = registry.fallbackBackgroundColor,
        )
    }

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Compose modifier that renders a live Liquid Glass backdrop behind the composable
 * using [GlassBackdropRegistry.pageBackdropNode].
 */
fun Modifier.liquidGlass(
    registry: GlassBackdropRegistry,
    config: GlassStyleConfig,
    isDark: Boolean = registry.isDarkGlass,
    surfaceName: String = "nav",
    useWeatherBackdrop: Boolean = false,
): Modifier = composed {
    val renderer = remember(surfaceName) { GlassSurfaceRenderer(surfaceName) }
    val coordsHolder = remember { arrayOfNulls<LayoutCoordinates>(1) }

    this
        .onGloballyPositioned { coords ->
            coordsHolder[0] = coords
        }
        .drawBehind {
            // Subscribe to backdrop updates
            @Suppress("UNUSED_VARIABLE")
            val version = registry.frameVersion

            val coords = coordsHolder[0]
            val rootLoc = registry.getRootWindowLocation()
            val posInWindow = if (coords != null && coords.isAttached) {
                coords.positionInWindow()
            } else {
                androidx.compose.ui.geometry.Offset.Zero
            }

            val originX = posInWindow.x - rootLoc[0]
            val originY = posInWindow.y - rootLoc[1]

            drawIntoCanvas { canvas ->
                renderer.draw(
                    canvas = canvas.nativeCanvas,
                    density = density,
                    left = 0f,
                    top = 0f,
                    width = size.width,
                    height = size.height,
                    backdropNode = if (useWeatherBackdrop) {
                        registry.weatherBackdropNode
                    } else {
                        registry.pageBackdropNode
                    },
                    originXInBackdrop = originX,
                    originYInBackdrop = originY,
                    config = config,
                    isDark = isDark,
                    fallbackBackgroundColor = registry.fallbackBackgroundColor,
                )
            }
        }
}

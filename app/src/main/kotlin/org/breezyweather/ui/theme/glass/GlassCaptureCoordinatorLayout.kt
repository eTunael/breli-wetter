/*
 * This file is part of Breli Wetter (fork of Breezy Weather).
 */

package org.breezyweather.ui.theme.glass

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.coordinatorlayout.widget.CoordinatorLayout

/**
 * Root CoordinatorLayout for HomeFragment and the locations overlay that records:
 * 1) the backdrop (child 0: animated WeatherView for Home, sky backdrop view for locations)
 *    into [GlassBackdropRegistry.weatherBackdropNode] for glass cards, and
 * 2) the full page into [GlassBackdropRegistry.pageBackdropNode] for the floating bottom navigation bar.
 *
 * When a descendant invalidates (weather animation, scrolling, backdrop color change), the capture
 * is coalesced to the next frame so glass surfaces always show a live backdrop.
 */
class GlassCaptureCoordinatorLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : CoordinatorLayout(context, attrs, defStyleAttr) {

    var backdropRegistry: GlassBackdropRegistry? = null
    private var isRecordingPage = false

    private var frameRefreshScheduled = false
    private var suppressingInvalidation = false

    override fun dispatchDraw(canvas: Canvas) {
        val registry = backdropRegistry
        if (registry == null || isRecordingPage) {
            super.dispatchDraw(canvas)
            return
        }

        registry.attachRootView(this)

        // 1. Capture the backdrop view (child 0) before drawing cards
        if (childCount > 0) {
            val backdropChild = getChildAt(0)
            registry.recordWeatherBackdrop(width, height) { c ->
                backdropChild.draw(c)
            }
        }

        // 2. Draw everything normally to the screen
        super.dispatchDraw(canvas)

        // 3. Capture full page (backdrop + header + cards) for the floating bottom navigation bar
        registry.recordPageBackdrop(width, height) { c ->
            isRecordingPage = true
            try {
                super.dispatchDraw(c)
            } finally {
                isRecordingPage = false
            }
        }
    }

    fun requestGlassFrameRefresh() {
        if (backdropRegistry == null || frameRefreshScheduled) return
        frameRefreshScheduled = true
        postOnAnimation {
            frameRefreshScheduled = false
            refreshGlassFrame()
        }
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this && visibility == View.VISIBLE) {
            requestGlassFrameRefresh()
        }
    }

    override fun onDescendantInvalidated(child: View, target: View) {
        super.onDescendantInvalidated(child, target)
        if (suppressingInvalidation || isRecordingPage || backdropRegistry == null) return

        // Compose children read the backdrop themselves; re-invalidating them must not
        // schedule another full capture (this would loop with frameVersion updates).
        if (child is ComposeView) return

        if (frameRefreshScheduled) return
        frameRefreshScheduled = true
        postOnAnimation {
            frameRefreshScheduled = false
            refreshGlassFrame()
        }
    }

    private fun refreshGlassFrame() {
        val registry = backdropRegistry ?: return
        if (isRecordingPage) return
        suppressingInvalidation = true
        try {
            // Mark all glass card views dirty so their drawable is re-recorded with the fresh backdrop
            invalidateGlassConsumers(this)
            invalidate()
        } finally {
            suppressingInvalidation = false
        }
        registry.notifyBackdropChanged()
    }

    private fun invalidateGlassConsumers(view: View) {
        if (view !== this && view.background is GlassCardDrawable) {
            view.invalidate()
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                invalidateGlassConsumers(view.getChildAt(i))
            }
        }
    }
}

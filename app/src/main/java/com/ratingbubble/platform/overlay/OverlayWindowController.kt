package com.ratingbubble.platform.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ratingbubble.core.config.OverlayConfig
import com.ratingbubble.domain.overlay.OverlayWindowManager
import com.ratingbubble.platform.lifecycle.ServiceLifecycleOwner
import com.ratingbubble.presentation.theme.AppTheme
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlin.math.abs
import javax.inject.Inject

class OverlayWindowController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val overlayConfig: OverlayConfig
) : OverlayWindowManager {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null

    override fun addBubbleView(
        composeContent: @Composable () -> Unit,
        onTap: () -> Unit
    ) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = overlayConfig.bubbleInitialX
            y = overlayConfig.bubbleInitialY
        }

        val view = makeComposeView(composeContent)
        attachDragHandler(view, params, onTap)

        windowManager.addView(view, params)
        bubbleView = view
    }

    override fun addPanelView(composeContent: @Composable () -> Unit) {
        if (panelView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.BOTTOM }

        val view = makeComposeView(composeContent)
        windowManager.addView(view, params)
        panelView = view
    }

    override fun removeBubbleView() {
        bubbleView?.let { removeViewSafely(it) }
        bubbleView = null
    }

    override fun removePanelView() {
        panelView?.let { removeViewSafely(it) }
        panelView = null
    }

    override fun hasPanelView(): Boolean = panelView != null

    private fun attachDragHandler(
        view: View,
        params: WindowManager.LayoutParams,
        onTap: () -> Unit
    ) {
        var startRawX = 0f
        var startRawY = 0f
        var startPx = 0
        var startPy = 0
        var isDragging = false
        var touchDownTime = 0L

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = false
                    touchDownTime = System.currentTimeMillis()
                    startRawX = event.rawX
                    startRawY = event.rawY
                    startPx = params.x
                    startPy = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (!isDragging && (
                            abs(dx) > overlayConfig.dragThresholdPx ||
                                abs(dy) > overlayConfig.dragThresholdPx
                            )
                    ) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = startPx + dx.toInt()
                        params.y = startPy + dy.toInt()
                        try {
                            windowManager.updateViewLayout(view, params)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging &&
                        System.currentTimeMillis() - touchDownTime < overlayConfig.tapTimeoutMs
                    ) {
                        onTap()
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun makeComposeView(content: @Composable () -> Unit): ComposeView {
        val lifecycleOwner = ServiceLifecycleOwner()
        lifecycleOwner.start()

        val view = ComposeView(context)
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        view.setViewTreeLifecycleOwner(lifecycleOwner)
        view.setViewTreeViewModelStoreOwner(lifecycleOwner)
        view.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        view.setContent {
            AppTheme { content() }
        }
        return view
    }

    private fun removeViewSafely(view: View) {
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
    }
}

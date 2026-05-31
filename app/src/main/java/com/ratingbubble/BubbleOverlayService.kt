package com.ratingbubble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.*
import androidx.compose.runtime.Composable

class BubbleOverlayService : Service() {

    companion object {
        const val ACTION_SHOW_BUBBLE = "com.ratingbubble.SHOW_BUBBLE"
        const val ACTION_DISMISS_BUBBLE = "com.ratingbubble.DISMISS_BUBBLE"
        const val EXTRA_TITLE = "title"
        const val EXTRA_YEAR = "year"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "rating_bubble_channel"
        private const val TAG = "BubbleOverlayService"
    }

    private lateinit var windowManager: WindowManager
    private var bubbleView: View? = null
    private var panelView: View? = null

    private val bubbleState = mutableStateOf(BubbleUiState())

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var fetchJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW_BUBBLE -> {
                val title = intent.getStringExtra(EXTRA_TITLE) ?: return START_STICKY
                val year = intent.getStringExtra(EXTRA_YEAR)
                showBubble(title, year)
            }
            ACTION_DISMISS_BUBBLE -> {
                removePanelView()
                removeBubbleView()
            }
        }
        return START_STICKY
    }

    private fun showBubble(title: String, year: String?) {
        removePanelView()
        removeBubbleView()

        bubbleState.value = BubbleUiState(title = title, year = year, isLoading = true)

        fetchJob?.cancel()
        fetchJob = serviceScope.launch {
            // Fast path: ratings via OMDb (single request) — show as soon as ready.
            val data = RatingFetcher.fetchRatings(title, year)
            // Guard against a stale result overwriting a newer title the user
            // navigated to while this request was in flight.
            if (bubbleState.value.title != title) return@launch
            bubbleState.value = bubbleState.value.copy(isLoading = false, ratingData = data)

            // Reviews load separately so they never delay the rating display.
            if (data.error == null && data.imdbId != null) {
                val reviews = RatingFetcher.fetchReviews(data.imdbId)
                if (bubbleState.value.title == title && reviews.isNotEmpty()) {
                    bubbleState.value = bubbleState.value.copy(
                        ratingData = bubbleState.value.ratingData?.copy(imdbTopReviews = reviews)
                    )
                }
            }
        }

        addBubbleView()
    }

    private fun addBubbleView() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 300
        }

        val view = makeComposeView {
            BubbleButton(
                state = bubbleState.value,
                onBubbleClick = { showPanel() },
                onDismiss = { removePanelView(); removeBubbleView() }
            )
        }

        // Drag support
        var startRawX = 0f; var startRawY = 0f
        var startPx = 0;    var startPy = 0
        var isDragging = false; var touchDownTime = 0L

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    isDragging = false
                    touchDownTime = System.currentTimeMillis()
                    startRawX = event.rawX; startRawY = event.rawY
                    startPx = params.x;    startPy = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startRawX
                    val dy = event.rawY - startRawY
                    if (!isDragging && (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10))
                        isDragging = true
                    if (isDragging) {
                        params.x = startPx + dx.toInt()
                        params.y = startPy + dy.toInt()
                        try { windowManager.updateViewLayout(view, params) } catch (_: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!isDragging && System.currentTimeMillis() - touchDownTime < 500)
                        showPanel()
                    true
                }
                else -> false
            }
        }

        windowManager.addView(view, params)
        bubbleView = view
    }

    private fun showPanel() {
        if (panelView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.BOTTOM }

        val view = makeComposeView {
            RatingPanel(
                state = bubbleState.value,
                onDismiss = { removePanelView() }
            )
        }

        windowManager.addView(view, params)
        panelView = view
        bubbleState.value = bubbleState.value.copy(isPanelVisible = true)
    }

    private fun removeBubbleView() {
        bubbleView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        bubbleView = null
    }

    private fun removePanelView() {
        panelView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        panelView = null
        bubbleState.value = bubbleState.value.copy(isPanelVisible = false)
    }

    /**
     * Creates a ComposeView that works inside a Service (no Activity lifecycle).
     * Uses a minimal LifecycleOwner, ViewModelStoreOwner, and SavedStateRegistryOwner
     * attached directly to the view, which is the correct pattern for overlay windows.
     */
    private fun makeComposeView(content: @Composable () -> Unit): ComposeView {
        val lifecycleOwner = ServiceLifecycleOwner()
        lifecycleOwner.start()

        val view = ComposeView(this)
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

        // Wire up tree owners
        view.setViewTreeLifecycleOwner(lifecycleOwner)
        view.setViewTreeViewModelStoreOwner(lifecycleOwner)
        view.setViewTreeSavedStateRegistryOwner(lifecycleOwner)

        view.setContent {
            AppTheme { content() }
        }

        return view
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Rating Bubble", NotificationManager.IMPORTANCE_LOW)
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Rating Bubble Active")
            .setContentText("Monitoring Netflix for title pages…")
            .setSmallIcon(android.R.drawable.star_on)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        fetchJob?.cancel()
        removePanelView()
        removeBubbleView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

// ---------------------------------------------------------------------------
// Minimal lifecycle owner that satisfies Compose's tree-owner requirements
// when running inside a Service (no FragmentActivity available).
// ---------------------------------------------------------------------------
private class ServiceLifecycleOwner :
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    override val viewModelStore = ViewModelStore()

    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun start() {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun stop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
    }
}

data class BubbleUiState(
    val title: String = "",
    val year: String? = null,
    val isPanelVisible: Boolean = false,
    val isLoading: Boolean = false,
    val ratingData: RatingData? = null
)


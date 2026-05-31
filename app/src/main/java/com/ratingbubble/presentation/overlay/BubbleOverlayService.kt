package com.ratingbubble.presentation.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.ratingbubble.core.config.ServiceConfig
import com.ratingbubble.domain.notification.OverlayNotificationProvider
import com.ratingbubble.domain.overlay.OverlayWindowManager
import com.ratingbubble.presentation.overlay.ui.BubbleButton
import com.ratingbubble.presentation.overlay.ui.RatingPanel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BubbleOverlayService : Service() {

    companion object {
        private const val TAG = "BubbleOverlayService"
    }

    @Inject lateinit var viewModel: BubbleOverlayViewModel
    @Inject lateinit var windowManager: OverlayWindowManager
    @Inject lateinit var notificationProvider: OverlayNotificationProvider

    override fun onCreate() {
        super.onCreate()
        startForegroundService()
        Log.d(TAG, "Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            BubbleOverlayActions.ACTION_SHOW_BUBBLE -> {
                val title = intent.getStringExtra(BubbleOverlayActions.EXTRA_TITLE) ?: return START_STICKY
                val year = intent.getStringExtra(BubbleOverlayActions.EXTRA_YEAR)
                showBubble(title, year)
            }
            BubbleOverlayActions.ACTION_DISMISS_BUBBLE -> dismissOverlay()
        }
        return START_STICKY
    }

    private fun showBubble(title: String, year: String?) {
        dismissOverlay()
        viewModel.showBubble(title, year)
        addBubbleView()
    }

    private fun addBubbleView() {
        windowManager.addBubbleView(
            composeContent = {
                BubbleButton(
                    state = viewModel.uiState.value,
                    onBubbleClick = { showPanel() },
                    onDismiss = { dismissOverlay() }
                )
            },
            onTap = { showPanel() }
        )
    }

    private fun showPanel() {
        if (windowManager.hasPanelView()) return

        windowManager.addPanelView {
            RatingPanel(
                state = viewModel.uiState.value,
                onDismiss = { removePanel() }
            )
        }
        viewModel.setPanelVisible(true)
    }

    private fun removePanel() {
        windowManager.removePanelView()
        viewModel.setPanelVisible(false)
    }

    private fun dismissOverlay() {
        windowManager.removePanelView()
        windowManager.removeBubbleView()
        viewModel.setPanelVisible(false)
    }

    private fun startForegroundService() {
        val notification = notificationProvider.create()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ServiceConfig.OVERLAY_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ServiceConfig.OVERLAY_NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        viewModel.onDestroy()
        windowManager.removePanelView()
        windowManager.removeBubbleView()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

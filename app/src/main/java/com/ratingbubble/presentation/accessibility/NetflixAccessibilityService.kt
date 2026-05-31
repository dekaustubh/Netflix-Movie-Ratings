package com.ratingbubble.presentation.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.ratingbubble.R
import com.ratingbubble.domain.accessibility.ContentPageDetector
import com.ratingbubble.presentation.overlay.BubbleOverlayActions
import com.ratingbubble.presentation.overlay.BubbleOverlayService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class NetflixAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "NetflixA11yService"
    }

    @Inject lateinit var contentPageDetector: ContentPageDetector

    private var lastDetectedTitle: String? = null
    private var lastDetectedYear: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (event.packageName != getString(R.string.netflix_package)) return

        val eventType = event.eventType
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            return
        }

        if (eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            event.contentChangeTypes != AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE
        ) {
            return
        }

        val rootNode = rootInActiveWindow ?: return

        try {
            val detected = contentPageDetector.detect(rootNode)
            if (detected != null) {
                if (detected.title != lastDetectedTitle || detected.year != lastDetectedYear) {
                    Log.d(TAG, "Detected Netflix content: ${detected.title} (${detected.year})")
                    lastDetectedTitle = detected.title
                    lastDetectedYear = detected.year
                    triggerBubble(detected.title, detected.year)
                }
            } else if (lastDetectedTitle != null) {
                lastDetectedTitle = null
                lastDetectedYear = null
                dismissBubble()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing accessibility tree", e)
        } finally {
            rootNode.recycle()
        }
    }

    private fun triggerBubble(title: String, year: String?) {
        val intent = Intent(this, BubbleOverlayService::class.java).apply {
            action = BubbleOverlayActions.ACTION_SHOW_BUBBLE
            putExtra(BubbleOverlayActions.EXTRA_TITLE, title)
            putExtra(BubbleOverlayActions.EXTRA_YEAR, year)
        }
        startService(intent)
    }

    private fun dismissBubble() {
        val intent = Intent(this, BubbleOverlayService::class.java).apply {
            action = BubbleOverlayActions.ACTION_DISMISS_BUBBLE
        }
        startService(intent)
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility service interrupted")
    }

    override fun onServiceConnected() {
        Log.d(TAG, "Accessibility service connected")
        super.onServiceConnected()
    }
}

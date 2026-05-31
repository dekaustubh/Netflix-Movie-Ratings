package com.ratingbubble.domain.accessibility

import android.view.accessibility.AccessibilityNodeInfo
import com.ratingbubble.domain.model.ContentPage

interface ContentPageDetector {
    fun detect(root: AccessibilityNodeInfo): ContentPage?
}

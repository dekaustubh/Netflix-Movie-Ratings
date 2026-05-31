package com.ratingbubble.domain.overlay

import androidx.compose.runtime.Composable

interface OverlayWindowManager {
    fun addBubbleView(composeContent: @Composable () -> Unit, onTap: () -> Unit)
    fun addPanelView(composeContent: @Composable () -> Unit)
    fun removeBubbleView()
    fun removePanelView()
    fun hasPanelView(): Boolean
}

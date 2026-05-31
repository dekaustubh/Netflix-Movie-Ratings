package com.ratingbubble.core.config

data class OverlayConfig(
    val bubbleInitialX: Int = 24,
    val bubbleInitialY: Int = 300,
    val dragThresholdPx: Int = 10,
    val tapTimeoutMs: Long = 500
)

package com.ratingbubble.domain.notification

import android.app.Notification

interface OverlayNotificationProvider {
    fun create(): Notification
}

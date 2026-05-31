package com.ratingbubble.platform.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.ratingbubble.core.config.ServiceConfig
import com.ratingbubble.domain.notification.OverlayNotificationProvider
import com.ratingbubble.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class DefaultOverlayNotificationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) : OverlayNotificationProvider {

    override fun create(): Notification {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                ServiceConfig.NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        return Notification.Builder(context, ServiceConfig.NOTIFICATION_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.star_on)
            .build()
    }
}

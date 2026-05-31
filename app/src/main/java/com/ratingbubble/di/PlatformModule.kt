package com.ratingbubble.di

import com.ratingbubble.domain.notification.OverlayNotificationProvider
import com.ratingbubble.domain.overlay.OverlayWindowManager
import com.ratingbubble.platform.notification.DefaultOverlayNotificationProvider
import com.ratingbubble.platform.overlay.OverlayWindowController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformModule {

    @Binds
    abstract fun bindOverlayWindowManager(impl: OverlayWindowController): OverlayWindowManager

    @Binds
    abstract fun bindOverlayNotificationProvider(
        impl: DefaultOverlayNotificationProvider
    ): OverlayNotificationProvider
}

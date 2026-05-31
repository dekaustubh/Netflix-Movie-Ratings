package com.ratingbubble.di

import com.ratingbubble.BuildConfig
import com.ratingbubble.core.config.NetworkConfig
import com.ratingbubble.core.config.OverlayConfig
import com.ratingbubble.data.remote.HttpClientFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppConfigModule {

    @Provides
    @Singleton
    fun provideNetworkConfig(): NetworkConfig = NetworkConfig()

    @Provides
    @Singleton
    fun provideOverlayConfig(): OverlayConfig = OverlayConfig()

    @Provides
    @Singleton
    @Named("omdbApiKey")
    fun provideOmdbApiKey(): String = BuildConfig.OMDB_API_KEY
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(networkConfig: NetworkConfig): OkHttpClient {
        return HttpClientFactory.create(networkConfig)
    }
}

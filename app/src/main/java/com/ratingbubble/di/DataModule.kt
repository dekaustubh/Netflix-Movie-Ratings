package com.ratingbubble.di

import com.ratingbubble.accessibility.NetflixContentPageDetector
import com.ratingbubble.data.remote.ImdbReviewRemoteDataSource
import com.ratingbubble.data.remote.OmdbRemoteDataSource
import com.ratingbubble.data.repository.DefaultRatingRepository
import com.ratingbubble.data.source.ImdbReviewDataSource
import com.ratingbubble.data.source.OmdbDataSource
import com.ratingbubble.domain.accessibility.ContentPageDetector
import com.ratingbubble.domain.repository.RatingRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindRatingRepository(impl: DefaultRatingRepository): RatingRepository

    @Binds
    @Singleton
    abstract fun bindOmdbDataSource(impl: OmdbRemoteDataSource): OmdbDataSource

    @Binds
    @Singleton
    abstract fun bindImdbReviewDataSource(impl: ImdbReviewRemoteDataSource): ImdbReviewDataSource
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AccessibilityModule {

    @Binds
    @Singleton
    abstract fun bindContentPageDetector(impl: NetflixContentPageDetector): ContentPageDetector
}

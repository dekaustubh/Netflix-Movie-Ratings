package com.ratingbubble.data.repository

import android.util.Log
import com.ratingbubble.data.mapper.OmdbResponseMapper
import com.ratingbubble.data.source.ImdbReviewDataSource
import com.ratingbubble.data.source.OmdbDataSource
import com.ratingbubble.domain.model.ImdbReview
import com.ratingbubble.domain.model.RatingData
import com.ratingbubble.domain.repository.RatingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultRatingRepository @Inject constructor(
    private val omdbDataSource: OmdbDataSource,
    private val imdbReviewDataSource: ImdbReviewDataSource,
    private val responseMapper: OmdbResponseMapper
) : RatingRepository {

    companion object {
        private const val TAG = "DefaultRatingRepository"
    }

    override suspend fun fetchRatings(title: String, year: String?): RatingData = withContext(Dispatchers.IO) {
        try {
            val json = omdbDataSource.fetchByTitle(title, year)
            val data = responseMapper.toRatingData(json, title, year)
            if (data.error == null) {
                Log.d(
                    TAG,
                    "OMDb: ${data.title} imdb=${data.imdbRating} rt=${data.rottenTomatoesScore} id=${data.imdbId}"
                )
            }
            data
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching ratings", e)
            RatingData(title = title, year = year, error = "Failed to fetch ratings: ${e.message}")
        }
    }

    override suspend fun fetchReviews(imdbId: String): List<ImdbReview> = withContext(Dispatchers.IO) {
        if (imdbId.isBlank()) return@withContext emptyList()
        val reviews = imdbReviewDataSource.fetchReviews(imdbId)
        Log.d(TAG, "Fetched ${reviews.size} IMDB reviews for $imdbId")
        reviews
    }
}

package com.ratingbubble.domain.repository

import com.ratingbubble.domain.model.ImdbReview
import com.ratingbubble.domain.model.RatingData

interface RatingRepository {
    suspend fun fetchRatings(title: String, year: String?): RatingData
    suspend fun fetchReviews(imdbId: String): List<ImdbReview>
}

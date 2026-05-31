package com.ratingbubble.data.source

import com.ratingbubble.domain.model.ImdbReview
import org.json.JSONObject

interface OmdbDataSource {
    fun fetchByTitle(title: String, year: String?): JSONObject?
}

interface ImdbReviewDataSource {
    fun fetchReviews(imdbId: String): List<ImdbReview>
}

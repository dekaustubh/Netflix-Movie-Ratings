package com.ratingbubble

data class RatingData(
    val title: String,
    val year: String? = null,
    val imdbId: String? = null,
    val imdbRating: String? = null,
    val imdbVotes: String? = null,
    val imdbTopReviews: List<ImdbReview> = emptyList(),
    val rottenTomatoesScore: String? = null,
    val rottenTomatoesAudienceScore: String? = null,
    val rottenTomatoesCriticsConsensus: String? = null,
    val awards: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class ImdbReview(
    val title: String,
    val rating: String?,
    val content: String,
    val author: String,
    val helpfulCount: String? = null
)

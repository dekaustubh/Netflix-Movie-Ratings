package com.ratingbubble.core.config

object ApiEndpoints {
    const val OMDB_BASE_URL = "https://www.omdbapi.com/"
    const val IMDB_TITLE_REVIEWS_URL = "https://www.imdb.com/title/%s/reviews"
    const val IMDB_REVIEWS_QUERY = "sort=helpfulnessScore&dir=desc&ratingFilter=0"
}

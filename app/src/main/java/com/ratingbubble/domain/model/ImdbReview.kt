package com.ratingbubble.domain.model

data class ImdbReview(
    val title: String,
    val rating: String?,
    val content: String,
    val author: String,
    val helpfulCount: String? = null
)

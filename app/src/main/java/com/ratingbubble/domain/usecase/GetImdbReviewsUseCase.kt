package com.ratingbubble.domain.usecase

import com.ratingbubble.domain.model.ImdbReview
import com.ratingbubble.domain.repository.RatingRepository
import javax.inject.Inject

class GetImdbReviewsUseCase @Inject constructor(
    private val ratingRepository: RatingRepository
) {
    suspend operator fun invoke(imdbId: String): List<ImdbReview> {
        return ratingRepository.fetchReviews(imdbId)
    }
}

package com.ratingbubble.domain.usecase

import com.ratingbubble.domain.model.RatingData
import com.ratingbubble.domain.repository.RatingRepository
import javax.inject.Inject

class GetRatingsUseCase @Inject constructor(
    private val ratingRepository: RatingRepository
) {
    suspend operator fun invoke(title: String, year: String?): RatingData {
        return ratingRepository.fetchRatings(title, year)
    }
}

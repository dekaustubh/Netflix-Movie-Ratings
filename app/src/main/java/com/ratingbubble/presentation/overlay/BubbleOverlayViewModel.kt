package com.ratingbubble.presentation.overlay

import androidx.compose.runtime.mutableStateOf
import com.ratingbubble.domain.model.RatingData
import com.ratingbubble.domain.usecase.GetImdbReviewsUseCase
import com.ratingbubble.domain.usecase.GetRatingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BubbleUiState(
    val title: String = "",
    val year: String? = null,
    val isPanelVisible: Boolean = false,
    val isLoading: Boolean = false,
    val ratingData: RatingData? = null
)

class BubbleOverlayViewModel @Inject constructor(
    private val getRatingsUseCase: GetRatingsUseCase,
    private val getImdbReviewsUseCase: GetImdbReviewsUseCase
) {
    val uiState = mutableStateOf(BubbleUiState())

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var fetchJob: Job? = null

    fun showBubble(title: String, year: String?) {
        uiState.value = BubbleUiState(title = title, year = year, isLoading = true)

        fetchJob?.cancel()
        fetchJob = scope.launch {
            val data = getRatingsUseCase(title, year)
            if (uiState.value.title != title) return@launch
            uiState.value = uiState.value.copy(isLoading = false, ratingData = data)

            if (data.error == null && data.imdbId != null) {
                val reviews = getImdbReviewsUseCase(data.imdbId)
                if (uiState.value.title == title && reviews.isNotEmpty()) {
                    uiState.value = uiState.value.copy(
                        ratingData = uiState.value.ratingData?.copy(imdbTopReviews = reviews)
                    )
                }
            }
        }
    }

    fun setPanelVisible(visible: Boolean) {
        uiState.value = uiState.value.copy(isPanelVisible = visible)
    }

    fun onDestroy() {
        fetchJob?.cancel()
        scope.cancel()
    }
}

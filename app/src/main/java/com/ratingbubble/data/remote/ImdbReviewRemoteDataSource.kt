package com.ratingbubble.data.remote

import android.util.Log
import com.ratingbubble.core.config.ApiEndpoints
import com.ratingbubble.core.config.ReviewConfig
import com.ratingbubble.data.mapper.OmdbResponseMapper
import com.ratingbubble.data.source.ImdbReviewDataSource
import com.ratingbubble.domain.model.ImdbReview
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImdbReviewRemoteDataSource @Inject constructor(
    private val client: OkHttpClient,
    private val responseMapper: OmdbResponseMapper
) : ImdbReviewDataSource {

    companion object {
        private const val TAG = "ImdbReviewRemoteDataSource"
        private val REVIEW_CONTAINER_SELECTOR =
            "[data-testid='review-card-container'], .review-container, article.user-review-item"
        private val REVIEW_TITLE_SELECTOR =
            "a.title, .review-title, [data-testid='review-summary']"
        private val REVIEW_RATING_SELECTOR =
            "span.point-scale, .ipl-ratings-bar, [data-testid='review-rating']"
        private val REVIEW_CONTENT_SELECTOR =
            "div.text, .review-text, [data-testid='review-text']"
        private val REVIEW_AUTHOR_SELECTOR =
            "span.display-name-link a, .display-name-link, [data-testid='author-link']"
        private val RATING_PATTERN = Regex("(\\d+(\\.\\d)?)/10")
    }

    override fun fetchReviews(imdbId: String): List<ImdbReview> {
        return try {
            val url = "${ApiEndpoints.IMDB_TITLE_REVIEWS_URL.format(imdbId)}" +
                "?${ApiEndpoints.IMDB_REVIEWS_QUERY}"
            val doc = fetchDocument(url) ?: return emptyList()

            doc.select(REVIEW_CONTAINER_SELECTOR)
                .take(ReviewConfig.MAX_REVIEWS)
                .mapNotNull { container ->
                    val reviewTitle = container.select(REVIEW_TITLE_SELECTOR)
                        .firstOrNull()?.text() ?: ""
                    val reviewRating = container.select(REVIEW_RATING_SELECTOR)
                        .firstOrNull()?.text()?.let { extractRating(it) }
                    val reviewContent = container.select(REVIEW_CONTENT_SELECTOR)
                        .firstOrNull()?.text()?.take(ReviewConfig.MAX_CONTENT_LENGTH) ?: ""
                    val author = container.select(REVIEW_AUTHOR_SELECTOR)
                        .firstOrNull()?.text() ?: ReviewConfig.DEFAULT_AUTHOR

                    if (reviewTitle.isEmpty() && reviewContent.isEmpty()) return@mapNotNull null

                    responseMapper.toImdbReview(
                        title = reviewTitle.ifEmpty { ReviewConfig.DEFAULT_REVIEW_TITLE },
                        rating = reviewRating,
                        content = reviewContent,
                        author = author
                    )
                }
        } catch (e: Exception) {
            Log.e(TAG, "IMDB reviews error", e)
            emptyList()
        }
    }

    private fun fetchDocument(url: String): Document? {
        return try {
            val response = client.newCall(Request.Builder().url(url).build()).execute()
            response.use {
                val body = it.body?.string() ?: return null
                if (it.isSuccessful) Jsoup.parse(body) else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network error for $url", e)
            null
        }
    }

    private fun extractRating(text: String): String? {
        return RATING_PATTERN.find(text)?.value
    }
}

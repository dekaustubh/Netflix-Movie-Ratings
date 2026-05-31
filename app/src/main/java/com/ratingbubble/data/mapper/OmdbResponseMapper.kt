package com.ratingbubble.data.mapper

import com.ratingbubble.domain.model.ImdbReview
import com.ratingbubble.domain.model.RatingData
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OmdbResponseMapper @Inject constructor() {

    companion object {
        private const val RESPONSE_TRUE = "True"
        private const val NOT_AVAILABLE = "N/A"
        private const val ROTTEN_TOMATOES_SOURCE = "Rotten Tomatoes"
        private const val IMDB_ID_PREFIX = "tt"
        private const val VOTES_SUFFIX = " votes"
    }

    fun toRatingData(
        json: JSONObject?,
        requestedTitle: String,
        requestedYear: String?
    ): RatingData {
        if (json == null) {
            return RatingData(
                title = requestedTitle,
                year = requestedYear,
                error = "No match found for \"$requestedTitle\"."
            )
        }

        if (json.optString("Response") != RESPONSE_TRUE) {
            return RatingData(
                title = requestedTitle,
                year = requestedYear,
                error = json.optString("Error", "Title not found.")
            )
        }

        val imdbRating = json.optString("imdbRating").takeIf { it.isNotBlank() && it != NOT_AVAILABLE }
        val imdbVotes = json.optString("imdbVotes").takeIf { it.isNotBlank() && it != NOT_AVAILABLE }
            ?.let { "$it$VOTES_SUFFIX" }
        val imdbId = json.optString("imdbID").takeIf { it.startsWith(IMDB_ID_PREFIX) }
        val rtScore = extractRottenTomatoes(json)
        val awards = json.optString("Awards").takeIf { it.isNotBlank() && it != NOT_AVAILABLE }
        val resolvedTitle = json.optString("Title").takeIf { it.isNotBlank() } ?: requestedTitle
        val resolvedYear = json.optString("Year").takeIf { it.isNotBlank() && it != NOT_AVAILABLE }
            ?: requestedYear

        return RatingData(
            title = resolvedTitle,
            year = resolvedYear,
            imdbId = imdbId,
            imdbRating = imdbRating,
            imdbVotes = imdbVotes,
            rottenTomatoesScore = rtScore,
            awards = awards
        )
    }

    fun toImdbReview(title: String, rating: String?, content: String, author: String): ImdbReview {
        return ImdbReview(title = title, rating = rating, content = content, author = author)
    }

    private fun extractRottenTomatoes(json: JSONObject): String? {
        val ratings = json.optJSONArray("Ratings") ?: return null
        for (i in 0 until ratings.length()) {
            val entry = ratings.optJSONObject(i) ?: continue
            if (entry.optString("Source") == ROTTEN_TOMATOES_SOURCE) {
                return entry.optString("Value").takeIf { it.isNotBlank() && it != NOT_AVAILABLE }
            }
        }
        return null
    }
}

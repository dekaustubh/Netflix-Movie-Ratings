package com.ratingbubble

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object RatingFetcher {

    private const val TAG = "RatingFetcher"

    /**
     * Free OMDb API key. Get your own (1,000 requests/day) in ~30 seconds at:
     *   https://www.omdbapi.com/apikey.aspx
     * Replace the placeholder below with your key.
     */
    private const val OMDB_API_KEY = "6bbc31f7"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            chain.proceed(request)
        }
        .build()

    /**
     * Fast path: a single OMDb request returns IMDb rating + votes, the Rotten
     * Tomatoes critics score, and the IMDb ID — reliable structured JSON instead
     * of brittle HTML scraping. Reviews are fetched separately (see [fetchReviews]).
     */
    suspend fun fetchRatings(title: String, year: String?): RatingData = withContext(Dispatchers.IO) {
        try {
            val json = fetchOmdb(title, year) ?: return@withContext RatingData(
                title = title,
                year = year,
                error = "No match found for \"$title\"."
            )

            if (json.optString("Response") != "True") {
                return@withContext RatingData(
                    title = title,
                    year = year,
                    error = json.optString("Error", "Title not found.")
                )
            }

            val imdbRating = json.optString("imdbRating").takeIf { it.isNotBlank() && it != "N/A" }
            val imdbVotes = json.optString("imdbVotes").takeIf { it.isNotBlank() && it != "N/A" }
                ?.let { "$it votes" }
            val imdbId = json.optString("imdbID").takeIf { it.startsWith("tt") }
            val rtScore = extractRottenTomatoes(json)
            val awards = json.optString("Awards").takeIf { it.isNotBlank() && it != "N/A" }
            val resolvedTitle = json.optString("Title").takeIf { it.isNotBlank() } ?: title
            val resolvedYear = json.optString("Year").takeIf { it.isNotBlank() && it != "N/A" } ?: year

            Log.d(TAG, "OMDb: $resolvedTitle imdb=$imdbRating rt=$rtScore id=$imdbId")

            RatingData(
                title = resolvedTitle,
                year = resolvedYear,
                imdbId = imdbId,
                imdbRating = imdbRating,
                imdbVotes = imdbVotes,
                rottenTomatoesScore = rtScore,
                awards = awards
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching ratings", e)
            RatingData(title = title, year = year, error = "Failed to fetch ratings: ${e.message}")
        }
    }

    private fun fetchOmdb(title: String, year: String?): JSONObject? {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val yearParam = year?.let { "&y=$it" } ?: ""

        // Try exact title match first.
        val byTitle = fetchJson("https://www.omdbapi.com/?apikey=$OMDB_API_KEY&t=$encoded$yearParam")
        if (byTitle?.optString("Response") == "True") return byTitle

        // Fall back to search, then look up the top result by its IMDb ID.
        val searchJson = fetchJson("https://www.omdbapi.com/?apikey=$OMDB_API_KEY&s=$encoded$yearParam")
        if (searchJson?.optString("Response") == "True") {
            val first = searchJson.optJSONArray("Search")?.optJSONObject(0)
            val id = first?.optString("imdbID")?.takeIf { it.startsWith("tt") }
            if (id != null) {
                fetchJson("https://www.omdbapi.com/?apikey=$OMDB_API_KEY&i=$id")?.let { return it }
            }
        }

        // Neither lookup succeeded — return whatever response we got so the caller
        // can surface OMDb's actual error (e.g. "Invalid API key!").
        return byTitle ?: searchJson
    }

    private fun extractRottenTomatoes(json: JSONObject): String? {
        val ratings = json.optJSONArray("Ratings") ?: return null
        for (i in 0 until ratings.length()) {
            val entry = ratings.optJSONObject(i) ?: continue
            if (entry.optString("Source") == "Rotten Tomatoes") {
                return entry.optString("Value").takeIf { it.isNotBlank() && it != "N/A" }
            }
        }
        return null
    }

    /**
     * Best-effort review scraping, keyed directly off the IMDb ID returned by OMDb
     * (no fragile search step). Runs separately so it never blocks the ratings.
     */
    suspend fun fetchReviews(imdbId: String?): List<ImdbReview> = withContext(Dispatchers.IO) {
        if (imdbId.isNullOrBlank()) return@withContext emptyList()
        try {
            val url = "https://www.imdb.com/title/$imdbId/reviews?sort=helpfulnessScore&dir=desc&ratingFilter=0"
            val doc = fetchDocument(url) ?: return@withContext emptyList()

            val containers = doc.select("[data-testid='review-card-container'], .review-container, article.user-review-item")
                .take(3)

            val reviews = mutableListOf<ImdbReview>()
            for (container in containers) {
                val reviewTitle = container.select("a.title, .review-title, [data-testid='review-summary']")
                    .firstOrNull()?.text() ?: ""
                val reviewRating = container.select("span.point-scale, .ipl-ratings-bar, [data-testid='review-rating']")
                    .firstOrNull()?.text()?.let { extractRating(it) }
                val reviewContent = container.select("div.text, .review-text, [data-testid='review-text']")
                    .firstOrNull()?.text()?.take(300) ?: ""
                val author = container.select("span.display-name-link a, .display-name-link, [data-testid='author-link']")
                    .firstOrNull()?.text() ?: "Anonymous"

                if (reviewTitle.isNotEmpty() || reviewContent.isNotEmpty()) {
                    reviews.add(
                        ImdbReview(
                            title = reviewTitle.ifEmpty { "Review" },
                            rating = reviewRating,
                            content = reviewContent,
                            author = author
                        )
                    )
                }
            }
            Log.d(TAG, "Fetched ${reviews.size} IMDB reviews for $imdbId")
            reviews
        } catch (e: Exception) {
            Log.e(TAG, "IMDB reviews error", e)
            emptyList()
        }
    }

    private fun fetchJson(url: String): JSONObject? {
        return try {
            val response = client.newCall(Request.Builder().url(url).build()).execute()
            response.use {
                val body = it.body?.string() ?: return null
                if (it.isSuccessful) JSONObject(body) else null
            }
        } catch (e: Exception) {
            Log.e(TAG, "JSON network error for $url", e)
            null
        }
    }

    private fun fetchDocument(url: String): org.jsoup.nodes.Document? {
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
        return Regex("(\\d+(\\.\\d)?)/10").find(text)?.value
    }
}

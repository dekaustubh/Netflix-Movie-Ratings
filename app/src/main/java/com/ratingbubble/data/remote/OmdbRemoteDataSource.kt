package com.ratingbubble.data.remote

import android.util.Log
import com.ratingbubble.core.config.ApiEndpoints
import com.ratingbubble.data.source.OmdbDataSource
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class OmdbRemoteDataSource @Inject constructor(
    private val client: OkHttpClient,
    @Named("omdbApiKey") private val apiKey: String
) : OmdbDataSource {

    companion object {
        private const val TAG = "OmdbRemoteDataSource"
    }

    override fun fetchByTitle(title: String, year: String?): JSONObject? {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val yearParam = year?.let { "&y=$it" } ?: ""

        val byTitle = fetchJson("${ApiEndpoints.OMDB_BASE_URL}?apikey=$apiKey&t=$encoded$yearParam")
        if (byTitle?.optString("Response") == "True") return byTitle

        val searchJson = fetchJson("${ApiEndpoints.OMDB_BASE_URL}?apikey=$apiKey&s=$encoded$yearParam")
        if (searchJson?.optString("Response") == "True") {
            val first = searchJson.optJSONArray("Search")?.optJSONObject(0)
            val id = first?.optString("imdbID")?.takeIf { it.startsWith("tt") }
            if (id != null) {
                fetchJson("${ApiEndpoints.OMDB_BASE_URL}?apikey=$apiKey&i=$id")?.let { return it }
            }
        }

        return byTitle ?: searchJson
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
}

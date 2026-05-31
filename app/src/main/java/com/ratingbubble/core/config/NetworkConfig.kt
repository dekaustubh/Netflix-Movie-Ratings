package com.ratingbubble.core.config

import java.util.concurrent.TimeUnit

data class NetworkConfig(
    val connectTimeoutSeconds: Long = 8,
    val readTimeoutSeconds: Long = 8,
    val userAgent: String = DEFAULT_USER_AGENT,
    val acceptLanguage: String = "en-US,en;q=0.9"
) {
    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
    }
}

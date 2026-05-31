package com.ratingbubble.data.remote

import com.ratingbubble.core.config.NetworkConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object HttpClientFactory {

    fun create(networkConfig: NetworkConfig): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(networkConfig.connectTimeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(networkConfig.readTimeoutSeconds, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", networkConfig.userAgent)
                    .header("Accept-Language", networkConfig.acceptLanguage)
                    .build()
                chain.proceed(request)
            }
            .build()
    }
}

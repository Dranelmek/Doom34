package com.doom34.app.data.api

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/** Latest API credentials, kept in sync by SettingsRepository so the interceptor can read them synchronously. */
@Singleton
class CredentialsHolder @Inject constructor() {
    @Volatile var userId: String = ""
    @Volatile var apiKey: String = ""
}

/** Appends `user_id` and `api_key` to API requests (not to CDN image requests) when they are set. */
class AuthInterceptor @Inject constructor(
    private val credentials: CredentialsHolder,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val userId = credentials.userId
        val apiKey = credentials.apiKey
        if (request.url.host != API_HOST || userId.isBlank() || apiKey.isBlank()) {
            return chain.proceed(request)
        }
        val url = request.url.newBuilder()
            .addQueryParameter("user_id", userId)
            .addQueryParameter("api_key", apiKey)
            .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }

    private companion object {
        const val API_HOST = "api.rule34.xxx"
    }
}

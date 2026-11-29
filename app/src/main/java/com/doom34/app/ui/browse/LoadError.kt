package com.doom34.app.ui.browse

import com.doom34.app.data.api.Rule34ApiException
import retrofit2.HttpException
import java.io.IOException

/** Why a grid page failed to load. Rendered by `ErrorPanel` with a matching hint and actions. */
sealed interface LoadError {
    /** No user_id/api_key saved. The API refuses post searches without them. */
    data object NoCredentials : LoadError

    /** Credentials are saved, but the API still refused them. */
    data object CredentialsRejected : LoadError

    /** The request never got an answer: offline, DNS failure, timeout, or the site is blocked. */
    data object Network : LoadError

    /** The API or server reported something else. */
    data class Server(val message: String) : LoadError

    /** True if fixing it means going to Settings → API access. */
    val needsSettings: Boolean get() = this == NoCredentials || this == CredentialsRejected

    companion object {
        fun from(error: Throwable, hasCredentials: Boolean): LoadError {
            fun auth() = if (hasCredentials) CredentialsRejected else NoCredentials
            return when (error) {
                is Rule34ApiException.Authentication -> auth()
                is Rule34ApiException.Api -> Server(error.message ?: "Unknown API error")
                is HttpException -> if (error.code() == 401 || error.code() == 403) auth() else Server("HTTP ${error.code()}")
                is IOException -> Network
                else -> Server(error.message ?: error::class.simpleName ?: "Unknown error")
            }
        }
    }
}

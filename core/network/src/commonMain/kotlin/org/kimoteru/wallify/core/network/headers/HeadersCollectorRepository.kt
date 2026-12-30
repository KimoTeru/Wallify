package org.kimoteru.wallify.core.network.headers

import kotlinx.coroutines.flow.StateFlow

/** Holds the current dynamic headers. The HTTP client reads it on every request. */
interface HeadersCollectorRepository {
    /** The headers as they are now. */
    val headersFlow: StateFlow<HeadersRequest>

    /** Replaces all the headers at once. */
    fun setHeaders(headers: HeadersRequest)

    /** Sets the token of the user, `null` after sign-out. */
    fun updateAuthorization(authorization: String?)

    /** Sets the language the backend is asked in. */
    fun updateLanguageTag(languageTag: String?)
}
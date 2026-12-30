package org.kimoteru.wallify.core.network.headers

import kotlinx.coroutines.flow.StateFlow

interface HeadersCollectorRepository {
    val headersFlow: StateFlow<HeadersRequest>

    fun setHeaders(headers: HeadersRequest)

    /** `null` after sign-out. */
    fun updateAuthorization(authorization: String?)

    fun updateLanguageTag(languageTag: String?)
}
package org.kimoteru.wallify.core.network.plugin

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.auth.AuthScheme
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.network.config.OAUTH_BASE_URL
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepository
import org.kimoteru.wallify.core.network.session.SessionExpiryCollector

internal class AuthHeadersConfig {
    lateinit var headersCollector: HeadersCollectorRepository

    lateinit var sessionExpiryCollector: SessionExpiryCollector
}

/**
 * A user token replaces the static `Authorization` header from the config. Only a 401 to a `Bearer` request is an
 * expired session: not one to the anonymous client or to the OAuth pages (the exchange of the sign-in code is answered
 * with 401 when the app itself is rejected).
 */
internal val AuthHeadersPlugin = createClientPlugin("AuthHeaders", ::AuthHeadersConfig) {
    val collector = pluginConfig.headersCollector
    val sessionExpiryCollector = pluginConfig.sessionExpiryCollector

    onRequest { request, _ ->
        val headers = collector.headersFlow.value
        headers.authorization
            ?.nullIfBlank()
            ?.let { request.headers[HttpHeaders.Authorization] = it }
        headers.languageTag
            ?.nullIfBlank()
            ?.let { request.headers[HttpHeaders.AcceptLanguage] = it }
    }

    onResponse { response ->
        val request = response.call.request
        val isSignInRequest = request.url.toString().startsWith(OAUTH_BASE_URL)
        val isTokenRejected = response.status == HttpStatusCode.Unauthorized && !isSignInRequest
        if (isTokenRejected) {
            request.headers[HttpHeaders.Authorization]
                ?.takeIf { it.startsWith(AuthScheme.Bearer, ignoreCase = true) }
                ?.let(sessionExpiryCollector::onRejected)
        }
    }
}
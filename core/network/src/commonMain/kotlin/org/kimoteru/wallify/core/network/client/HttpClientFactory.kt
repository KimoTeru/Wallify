package org.kimoteru.wallify.core.network.client

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import org.kimoteru.wallify.core.common.extensions.Slash
import org.kimoteru.wallify.core.common.log.log
import org.kimoteru.wallify.core.network.config.NetworkConfig
import org.kimoteru.wallify.core.network.headers.HeadersCollectorRepository
import org.kimoteru.wallify.core.network.json.networkJson
import org.kimoteru.wallify.core.network.plugin.AuthHeadersPlugin
import org.kimoteru.wallify.core.network.plugin.RequestStatsPlugin
import org.kimoteru.wallify.core.network.session.SessionExpiryCollector
import org.kimoteru.wallify.core.network.stats.RequestStatsCollector
import org.koin.core.annotation.Singleton

/** Builds the two HTTP clients of the app: the one of the API and the one for files. */
@Singleton
class HttpClientFactory(
    private val networkConfig: NetworkConfig,
    private val headersCollector: HeadersCollectorRepository,
    private val requestStatsCollector: RequestStatsCollector,
    private val sessionExpiryCollector: SessionExpiryCollector
) {
    init {
        require(networkConfig.baseUrl.isNotBlank()) {
            "NetworkConfig.baseUrl must not be blank"
        }
    }

    /**
     * Client for downloading arbitrary files (images, CDN assets).
     * It sends no base URL, API headers or session headers, so credentials never reach third-party hosts.
     */
    fun createPlain(
        engine: HttpClientEngine = platformHttpClientEngine()
    ): HttpClient = HttpClient(engine) {
        expectSuccess = false
        followRedirects = true

        install(HttpTimeout) {
            connectTimeoutMillis = networkConfig.connectTimeoutMillis
            // A large photo over a slow connection takes minutes; a stalled one is caught by the socket timeout.
            requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
            socketTimeoutMillis = networkConfig.socketTimeoutMillis
        }
    }

    /** Client of the API: the base address, the headers of the session, the log and the statistics. */
    fun create(
        engine: HttpClientEngine = platformHttpClientEngine()
    ): HttpClient = HttpClient(engine) {
        expectSuccess = false

        install(HttpTimeout) {
            connectTimeoutMillis = networkConfig.connectTimeoutMillis
            requestTimeoutMillis = networkConfig.requestTimeoutMillis
            socketTimeoutMillis = networkConfig.socketTimeoutMillis
        }

        install(ContentNegotiation) {
            json(networkJson)
        }

        if (networkConfig.isEnabledLogging) installLogging()

        install(AuthHeadersPlugin) {
            headersCollector = this@HttpClientFactory.headersCollector
            sessionExpiryCollector = this@HttpClientFactory.sessionExpiryCollector
        }

        install(RequestStatsPlugin) {
            collector = requestStatsCollector
        }

        defaultRequest {
            url(networkConfig.normalizedBaseUrl())
            accept(ContentType.Application.Json)
            networkConfig.defaultHeaders.forEach { (name, value) -> header(name, value) }
        }
    }

    /** Writes the requests to the log of the app and hides the values of the secret headers. */
    private fun HttpClientConfig<*>.installLogging() {
        install(Logging) {
            logger = AppLogger
            level = LogLevel.INFO
            sanitizeHeader { header ->
                networkConfig.sensitiveHeaders.any { it.equals(header, ignoreCase = true) }
            }
        }
    }
}

/** Tag of the request lines in the log. */
private const val HTTP_LOG_TAG = "Http"

/**
 * The requests go to the log of the app: Logcat on Android, the console on Desktop. The default logger of Ktor writes
 * to SLF4J, which has no provider here, so it drops every line on both.
 */
private object AppLogger : Logger {
    override fun log(message: String) = log(HTTP_LOG_TAG) { message }
}

/** The base address with the trailing slash, without it the last segment of the path would be lost. */
private fun NetworkConfig.normalizedBaseUrl(): String {
    val trimmed = baseUrl.trim()
    return if (trimmed.endsWith(String.Slash)) trimmed else trimmed + String.Slash
}
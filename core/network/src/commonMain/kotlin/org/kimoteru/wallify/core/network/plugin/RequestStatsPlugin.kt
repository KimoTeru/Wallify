package org.kimoteru.wallify.core.network.plugin

import io.ktor.client.plugins.api.createClientPlugin
import org.kimoteru.wallify.core.network.api.EndpointTemplates
import org.kimoteru.wallify.core.network.stats.RequestRecord
import org.kimoteru.wallify.core.network.stats.RequestStatsCollector

internal class RequestStatsConfig {
    lateinit var collector: RequestStatsCollector
}

/** Counts every answered request, any status; those that never reached the backend (no network) are not counted. */
internal val RequestStatsPlugin = createClientPlugin("RequestStats", ::RequestStatsConfig) {
    val collector = pluginConfig.collector

    onResponse { response ->
        val request = response.call.request
        collector.onRequest(
            RequestRecord(
                endpoint = EndpointTemplates.of(request.method.value, request.url.encodedPath),
                rateLimit = response.headers[RATE_LIMIT_HEADER]?.toIntOrNull(),
                rateLimitRemaining = response.headers[RATE_LIMIT_REMAINING_HEADER]?.toIntOrNull()
            )
        )
    }
}

/** The limit of the backend is in requests per hour. */
private const val RATE_LIMIT_HEADER = "X-Ratelimit-Limit"

@PublishedApi
internal const val RATE_LIMIT_REMAINING_HEADER = "X-Ratelimit-Remaining"
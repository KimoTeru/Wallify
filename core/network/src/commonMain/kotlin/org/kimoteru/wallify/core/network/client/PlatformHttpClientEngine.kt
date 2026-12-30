package org.kimoteru.wallify.core.network.client

import io.ktor.client.engine.HttpClientEngine

/** The engine that sends the requests on this platform. */
internal expect fun platformHttpClientEngine(): HttpClientEngine
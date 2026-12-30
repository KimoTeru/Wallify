package org.kimoteru.wallify.core.network.client

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

/** OkHttp: it speaks HTTP/2 and follows the network settings of the system. */
internal actual fun platformHttpClientEngine(): HttpClientEngine = OkHttp.create()
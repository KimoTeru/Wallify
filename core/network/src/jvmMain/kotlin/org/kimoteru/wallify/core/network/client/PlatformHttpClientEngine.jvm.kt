package org.kimoteru.wallify.core.network.client

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

/** OkHttp, the same engine as on Android. */
internal actual fun platformHttpClientEngine(): HttpClientEngine = OkHttp.create()
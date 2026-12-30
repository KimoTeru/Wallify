package org.kimoteru.wallify.core.network.json

import kotlinx.serialization.json.Json

/** How requests and answers are read and written: unknown fields of the backend do not break a model. */
val networkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    explicitNulls = false
}
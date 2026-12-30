package org.kimoteru.wallify.core.network.json

import kotlinx.serialization.json.Json

/** Unknown fields of the backend must not break a model. */
val networkJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    explicitNulls = false
}
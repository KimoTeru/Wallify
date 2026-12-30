package org.kimoteru.wallify.core.common.log

import co.touchlab.kermit.Logger

private const val DEFAULT_TAG = "Wallify"

// Release builds have no calls of `log` at all: R8 and ProGuard remove them by their signatures
// (`-assumenosideeffects` in `proguard-rules.pro` of both apps).

fun log(message: () -> String) = log(DEFAULT_TAG, message)

fun log(tag: String, message: () -> String) = Logger.d(tag = tag, message = message)
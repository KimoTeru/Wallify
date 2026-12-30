package org.kimoteru.wallify.core.network.client

import io.ktor.client.HttpClient

/** A type of its own, so DI does not take it for the API client. */
class DownloadHttpClient(val client: HttpClient)
package org.kimoteru.wallify.core.network.api

import org.kimoteru.wallify.core.network.config.WEB_BASE_URL
import org.koin.core.annotation.Singleton

/** Website pages for what the API cannot do: opened in the browser, they need no session headers. */
@Singleton
class WebLinks {

    /** The API has no upload endpoint. */
    val uploadPageUrl: String = WEB_BASE_URL + UPLOAD_PATH

    private companion object {
        const val UPLOAD_PATH = "submit"
    }
}
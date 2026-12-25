package org.kimoteru.wallify.core.platform.managers.share

import dev.nucleusframework.share.ShareSheet
import dev.nucleusframework.share.share
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/** The picker of macOS and the share window of Windows, over the window of the app that is in front. */
@Singleton
class JvmShareManager : ShareManager {

    override suspend fun shareLink(url: String, title: String): Response<Unit> = responseOf {
        ShareSheet.share {
            this.title = title
            url(url)
        }
    }
}
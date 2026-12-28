package org.kimoteru.wallify.core.platform.managers.share

import android.content.Context
import android.content.Intent
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/** Android Sharesheet: the title is the headline of its preview, and the copy button is its own. */
@Singleton
class AndroidShareManager(
    private val context: Context
) : ShareManager {

    override suspend fun shareLink(url: String, title: String): Response<Unit> = responseOf {
        val link = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_TITLE, title)
        }

        context.startActivity(Intent.createChooser(link, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
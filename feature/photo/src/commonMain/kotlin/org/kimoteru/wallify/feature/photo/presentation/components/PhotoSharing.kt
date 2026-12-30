package org.kimoteru.wallify.feature.photo.presentation.components

import org.jetbrains.compose.resources.getString
import org.kimoteru.wallify.core.common.response.onError
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.platform.managers.clipboard.ClipboardManager
import org.kimoteru.wallify.core.platform.managers.share.ShareManager
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.core.resources.generated.resources.Res
import org.kimoteru.wallify.core.resources.generated.resources.photo_attribution
import org.kimoteru.wallify.core.resources.generated.resources.photo_link_copied
import org.koin.core.annotation.Factory

/** Gives the link of a photo away: the "Share" button of the screen. */
@Factory
class PhotoSharing(
    private val shareManager: ShareManager,
    private val clipboardManager: ClipboardManager,
    private val notifierManager: NotifierManager
) {

    /** The link to the original picture itself. Without a share menu in the system it goes to the clipboard. */
    suspend fun share(photo: Photo) {
        val title = getString(Res.string.photo_attribution, photo.user?.name.orEmpty())

        shareManager.shareLink(url = photo.urls.raw, title = title).onError {
            val copied = getString(Res.string.photo_link_copied)
            clipboardManager.copyText(photo.urls.raw) { notifierManager.showShort(copied) }
        }
    }
}
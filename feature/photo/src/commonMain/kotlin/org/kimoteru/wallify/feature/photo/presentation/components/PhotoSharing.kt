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

@Factory
class PhotoSharing(
    private val shareManager: ShareManager,
    private val clipboardManager: ClipboardManager,
    private val notifierManager: NotifierManager
) {

    /** An error of the share menu means the system has none: the link goes to the clipboard. */
    suspend fun share(photo: Photo) {
        shareManager.shareLink(
            url = photo.urls.raw,
            title = getString(Res.string.photo_attribution, photo.user?.name.orEmpty())
        ).onError {
            val copied = getString(Res.string.photo_link_copied)
            clipboardManager.copyText(photo.urls.raw) { notifierManager.showShort(copied) }
        }
    }
}
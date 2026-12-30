package org.kimoteru.wallify.core.platform.managers.share

import org.kimoteru.wallify.core.common.response.Response

interface ShareManager {

    /**
     * Opens the menu for [url]; [title] says in it what is shared. A success means that the menu is on screen: what
     * the user has chosen there is not told. An error means that this system has no such menu.
     */
    suspend fun shareLink(url: String, title: String): Response<Unit>
}
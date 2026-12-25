package org.kimoteru.wallify.core.platform.managers.wallpaper

import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

@Singleton
class AndroidWallpaperSetter(
    private val context: Context,
    private val dispatchers: AppDispatchers
) : WallpaperSetter {

    // The permission is in the manifest of the app; it is given at the installation.
    @SuppressLint("MissingPermission")
    override suspend fun set(location: String, name: String): Response<Unit> = withContext(dispatchers.io) {
        responseOf {
            val manager = WallpaperManager.getInstance(context)
            check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed) { "The wallpaper cannot be changed" }

            val wallpaperId = checkNotNull(context.contentResolver.openInputStream(Uri.parse(location))).use { file ->
                manager.setStream(file, null, true, WallpaperManager.FLAG_SYSTEM)
            }
            // Zero is the answer of a system that did not take the picture.
            check(wallpaperId != 0) { "The system refused the wallpaper" }
        }
    }
}
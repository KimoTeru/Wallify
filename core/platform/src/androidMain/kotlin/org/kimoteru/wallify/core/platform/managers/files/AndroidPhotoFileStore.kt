package org.kimoteru.wallify.core.platform.managers.files

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/**
 * The gallery, album `Wallify`. Since Android 10 an app adds its pictures there without a permission. Before it the
 * common folder needs one, so the file goes to the folder of the app, which the gallery reads too.
 */
@Singleton
class AndroidPhotoFileStore(
    private val context: Context,
    private val dispatchers: AppDispatchers
) : PhotoFileStore {

    /** There is no common way to a folder of a picture: the gallery opens the picture itself. */
    override val canReveal: Boolean = false

    override suspend fun save(filePath: String, fileName: String): Response<String> = withContext(dispatchers.io) {
        responseOf {
            val file = File(filePath)
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                addToGallery(file, fileName)
            } else {
                addToAppFolder(file, fileName)
            }
            address.toString()
        }
    }

    /** Without a permission an app sees only its own pictures, and these are the ones it looks for. */
    override suspend fun find(fileName: String): String? = withContext(dispatchers.io) {
        val (selection, folder) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Images.Media.RELATIVE_PATH} = ?" to "${Environment.DIRECTORY_PICTURES}/$ALBUM/"
        } else {
            @Suppress("DEPRECATION")
            "${MediaStore.Images.Media.DATA} = ?" to File(appFolder(), fileName).path
        }

        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                "$selection AND ${MediaStore.Images.Media.DISPLAY_NAME} = ?",
                arrayOf(folder, fileName),
                null
            )?.use { rows ->
                if (rows.moveToFirst()) {
                    ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, rows.getLong(0))
                } else {
                    null
                }
            }
        }.getOrNull()?.toString()?.takeIf { location -> exists(location) }
    }

    override suspend fun exists(location: String): Boolean = withContext(dispatchers.io) {
        runCatching { context.contentResolver.openFileDescriptor(Uri.parse(location), "r")?.use { true } }
            .getOrNull() == true
    }

    override suspend fun open(location: String): Response<Unit> = responseOf {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(location), JPEG)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    override suspend fun reveal(location: String): Response<Unit> = open(location)

    /** The picture is pending until it is whole, so the gallery never shows a half of it. The system frees the name. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun addToGallery(file: File, fileName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, JPEG)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$ALBUM")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val address = checkNotNull(
            resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), values)
        ) { "The gallery did not take the photo" }

        try {
            checkNotNull(resolver.openOutputStream(address)) { "The gallery did not open the file" }
                .use { output -> file.inputStream().use { input -> input.copyTo(output) } }
            resolver.update(address, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        } catch (exception: Exception) {
            resolver.delete(address, null, null)
            throw exception
        }

        return address
    }

    private fun appFolder() = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), ALBUM)

    private suspend fun addToAppFolder(file: File, fileName: String): Uri {
        val folder = appFolder().apply { mkdirs() }
        val target = File(folder, fileName)
        file.copyTo(target, overwrite = true)

        val address = suspendCancellableCoroutine<Uri?> { continuation ->
            MediaScannerConnection.scanFile(context, arrayOf(target.path), arrayOf(JPEG)) { _, uri ->
                continuation.resume(uri)
            }
        }

        return checkNotNull(address) { "The gallery did not take the photo" }
    }

    private companion object {
        const val ALBUM = "Wallify"
        const val JPEG = "image/jpeg"
    }
}
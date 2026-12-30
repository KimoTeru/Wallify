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
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import kotlinx.coroutines.withContext
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.log.log
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.responseOf
import org.koin.core.annotation.Singleton

/**
 * The gallery, album `Wallify`. Since Android 10 an app adds its pictures there without a permission. Before it the
 * common folder needs one, so the file goes to the folder of the app: the gallery is told of it, and the app keeps its
 * own `content://` address of it, because reading a gallery address needs a permission there.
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

    override suspend fun find(fileName: String): String? = withContext(dispatchers.io) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) findInGallery(fileName) else findInAppFolder(fileName)
    }

    override suspend fun exists(location: String): Boolean = withContext(dispatchers.io) {
        runCatching { context.contentResolver.openFileDescriptor(location.toUri(), "r")?.use { true } }
            .getOrNull() == true
    }

    override suspend fun open(location: String): Response<Unit> = responseOf {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(location.toUri(), JPEG)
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

    /** Without a permission an app sees only its own pictures, and these are the ones it looks for. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun findInGallery(fileName: String): String? = runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.RELATIVE_PATH} = ? AND ${MediaStore.Images.Media.DISPLAY_NAME} = ?",
            arrayOf("${Environment.DIRECTORY_PICTURES}/$ALBUM/", fileName),
            null
        )?.use { rows ->
            if (rows.moveToFirst()) {
                ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, rows.getLong(0))
            } else {
                null
            }
        }
    }.getOrNull()?.toString()?.takeIf { location -> exists(location) }

    /** The folder of the app where the photos lie before Android 10. */
    private fun appFolder() = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), ALBUM)

    /** Saves the photo before Android 10: a file of the app, whole before it gets its name. */
    private fun addToAppFolder(file: File, fileName: String): Uri {
        val folder = appFolder().apply { mkdirs() }
        val target = File(folder, fileName)
        target.writeWhole { part -> file.copyTo(part, overwrite = true) }
        showInGallery(target)

        return addressOf(target)
    }

    /** The photo is saved by now: a gallery that does not hear of it only shows it later. */
    private fun showInGallery(file: File) {
        runCatching { MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf(JPEG), null) }
            .onFailure { error -> log { "The gallery was not told of the photo: $error" } }
    }

    /**
     * The address of a file of the app folder. The app and, with the flag of [open], another app read it without a
     * permission. The provider is in the manifest of this module.
     */
    private fun addressOf(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    /** Looks at the file itself: the gallery may not know of it, and asking it needs a permission here. */
    private fun findInAppFolder(fileName: String): String? {
        val file = File(appFolder(), fileName)

        return if (file.isFile) addressOf(file).toString() else null
    }

    private companion object {
        /** Folder of the pictures where the photos of the app are found by the user. */
        const val ALBUM = "Wallify"

        /** Type of the saved files, told to the gallery and to the app that opens one. */
        const val JPEG = "image/jpeg"
    }
}

/**
 * Gives this file its name only when [write] has filled it: it writes into `name.part` next to it. So a full disk or a
 * closed app never leaves a half of a photo that is later found by the name.
 */
internal fun File.writeWhole(write: (part: File) -> Unit) {
    val part = File(parentFile, "$name.part")
    try {
        write(part)
        check(part.renameTo(this)) { "The file cannot be renamed: $part" }
    } finally {
        part.delete()
    }
}
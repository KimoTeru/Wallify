package org.kimoteru.wallify.core.platform.managers.files

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore.Images.Media
import java.io.File
import java.io.FileNotFoundException

/**
 * The gallery of the phone, which Robolectric does not have: rows of pictures with their files in [folder]. It knows
 * only what the app asks for, a picture by its folder and name.
 */
internal class FakeGallery(private val folder: File) : ContentProvider() {

    val pictures = mutableMapOf<Long, ContentValues>()

    /** A phone without space takes the row and has no place for the file. */
    var isFull = false

    override fun onCreate(): Boolean = true

    override fun insert(uri: Uri, values: ContentValues?): Uri {
        val id = pictures.size + 1L
        pictures[id] = ContentValues(values)

        return ContentUris.withAppendedId(Media.EXTERNAL_CONTENT_URI, id)
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int {
        pictures.getValue(ContentUris.parseId(uri)).putAll(values)

        return 1
    }

    override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int {
        val id = ContentUris.parseId(uri)
        fileOf(id).delete()

        return if (pictures.remove(id) == null) 0 else 1
    }

    /** The place is compared without the slash at its end: the system adds it by itself. */
    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        args: Array<String>?,
        order: String?
    ): Cursor {
        val (place, name) = checkNotNull(args)
        val column = checkNotNull(selection).substringBefore(" = ")

        return MatrixCursor(arrayOf(Media._ID)).apply {
            pictures
                .filterValues { picture ->
                    picture.getAsString(column).trimEnd('/') == place.trimEnd('/') &&
                        picture.getAsString(Media.DISPLAY_NAME) == name
                }
                .keys
                .forEach { id -> addRow(arrayOf(id)) }
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (isFull && "w" in mode) throw FileNotFoundException("No space left")

        return ParcelFileDescriptor.open(fileOf(ContentUris.parseId(uri)), ParcelFileDescriptor.parseMode(mode))
    }

    override fun getType(uri: Uri): String = "image/jpeg"

    fun fileOf(id: Long) = File(folder, "$id.jpg")
}
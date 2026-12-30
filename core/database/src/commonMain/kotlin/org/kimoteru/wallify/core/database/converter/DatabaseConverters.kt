package org.kimoteru.wallify.core.database.converter

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.model.stats.StatSeries
import org.kimoteru.wallify.core.model.user.ProfileImage
import org.kimoteru.wallify.core.model.user.User

/**
 * Stores nested models and lists in one text column as JSON. `ignoreUnknownKeys` lets a newer app version read a
 * row written by an older one.
 */
class DatabaseConverters {

    /** Writes every field, so a changed default does not change what was saved. */
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /** Tags and collection ids into their column. */
    @TypeConverter
    fun fromStringList(value: List<String>?): String? = value?.let { json.encodeToString<List<String>>(it) }

    /** Tags and collection ids out of their column. */
    @TypeConverter
    fun toStringList(value: String?): List<String>? = value?.let { json.decodeFromString<List<String>>(it) }

    /** A list of numbers into its column. */
    @TypeConverter
    fun fromIntList(value: List<Int>?): String? = value?.let { json.encodeToString<List<Int>>(it) }

    /** A list of numbers out of its column. */
    @TypeConverter
    fun toIntList(value: String?): List<Int>? = value?.let { json.decodeFromString<List<Int>>(it) }

    /** The camera data of a photo into its column. */
    @TypeConverter
    fun fromPhotoExif(value: PhotoExif?): String? = value?.let { json.encodeToString<PhotoExif>(it) }

    /** The camera data of a photo out of its column. */
    @TypeConverter
    fun toPhotoExif(value: String?): PhotoExif? = value?.let { json.decodeFromString<PhotoExif>(it) }

    /** The author or owner into its column. */
    @TypeConverter
    fun fromUser(value: User?): String? = value?.let { json.encodeToString<User>(it) }

    /** The author or owner out of its column. */
    @TypeConverter
    fun toUser(value: String?): User? = value?.let { json.decodeFromString<User>(it) }

    /** A cover photo into its column. */
    @TypeConverter
    fun fromPhoto(value: Photo?): String? = value?.let { json.encodeToString<Photo>(it) }

    /** A cover photo out of its column. */
    @TypeConverter
    fun toPhoto(value: String?): Photo? = value?.let { json.decodeFromString<Photo>(it) }

    /** The avatar links into their column. */
    @TypeConverter
    fun fromProfileImage(value: ProfileImage?): String? = value?.let { json.encodeToString<ProfileImage>(it) }

    /** The avatar links out of their column. */
    @TypeConverter
    fun toProfileImage(value: String?): ProfileImage? = value?.let { json.decodeFromString<ProfileImage>(it) }

    /** A series of statistics into its column. */
    @TypeConverter
    fun fromStatSeries(value: StatSeries?): String? = value?.let { json.encodeToString<StatSeries>(it) }

    /** A series of statistics out of its column. */
    @TypeConverter
    fun toStatSeries(value: String?): StatSeries? = value?.let { json.decodeFromString<StatSeries>(it) }
}
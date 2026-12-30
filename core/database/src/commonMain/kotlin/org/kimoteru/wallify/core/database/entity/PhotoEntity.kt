package org.kimoteru.wallify.core.database.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.user.User

/**
 * Saved photo. [isDetailed] is `true` for a photo loaded by its own request, `false` for the summary that list
 * endpoints send (no [downloads], [exif], [tags], [location]); a summary never overwrites a detailed photo.
 */
@Entity(tableName = "photo")
data class PhotoEntity(
    @PrimaryKey val id: String,
    val width: Int,
    val height: Int,
    val color: String,
    val blurHash: String?,
    val description: String?,
    val altDescription: String?,
    val createdAt: String?,
    val updatedAt: String?,
    val promotedAt: String?,
    val isPublicDomain: Boolean?,
    val urlRaw: String,
    val urlFull: String,
    val urlLarge: String,
    val urlRegular: String,
    val urlSmall: String,
    val urlThumb: String,
    val htmlUrl: String?,
    val downloadLocation: String?,
    val location: String?,
    @Embedded val coordinates: PhotoCoordinates?,
    val tags: List<String>,
    val downloads: Int?,
    val exif: PhotoExif?,
    val currentUserCollectionIds: List<String>,
    val user: User?,
    val isDetailed: Boolean
)

/** The row that saves this photo; [isDetailed] as in [PhotoEntity]. */
fun Photo.toEntity(isDetailed: Boolean): PhotoEntity = PhotoEntity(
    id = id,
    width = width,
    height = height,
    color = color,
    blurHash = blurHash,
    description = description,
    altDescription = altDescription,
    createdAt = createdAt,
    updatedAt = updatedAt,
    promotedAt = promotedAt,
    isPublicDomain = isPublicDomain,
    urlRaw = urls.raw,
    urlFull = urls.full,
    urlLarge = urls.large,
    urlRegular = urls.regular,
    urlSmall = urls.small,
    urlThumb = urls.thumb,
    htmlUrl = htmlUrl,
    downloadLocation = downloadLocation,
    location = location,
    coordinates = coordinates,
    tags = tags,
    downloads = downloads,
    exif = exif,
    currentUserCollectionIds = currentUserCollectionIds,
    user = user,
    isDetailed = isDetailed
)

/** The saved photo as the layers above read it. */
fun PhotoEntity.toDomain(): Photo = Photo(
    id = id,
    width = width,
    height = height,
    color = color,
    blurHash = blurHash,
    description = description,
    altDescription = altDescription,
    createdAt = createdAt,
    updatedAt = updatedAt,
    promotedAt = promotedAt,
    isPublicDomain = isPublicDomain,
    urls = PhotoUrls(
        raw = urlRaw,
        full = urlFull,
        large = urlLarge,
        regular = urlRegular,
        small = urlSmall,
        thumb = urlThumb
    ),
    htmlUrl = htmlUrl,
    downloadLocation = downloadLocation,
    location = location,
    coordinates = coordinates,
    tags = tags,
    downloads = downloads,
    exif = exif,
    currentUserCollectionIds = currentUserCollectionIds,
    user = user
)
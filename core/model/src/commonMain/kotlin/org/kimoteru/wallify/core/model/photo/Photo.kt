package org.kimoteru.wallify.core.model.photo

import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.model.user.User

/**
 * Photo with what the app shows and needs for a download. List endpoints send a summary, so [downloads], [exif],
 * [location], [coordinates] and [isPublicDomain] are `null` and [tags] and [currentUserCollectionIds] are empty there:
 * use `PhotoRepository.getPhoto` for the full photo.
 * [description] is the text of the author or, without one, [altDescription], what is seen in the photo.
 * [createdAt], [updatedAt] and [promotedAt] (when the editors chose it) are ISO 8601 dates.
 * [htmlUrl] is the photo page that attribution links to. [downloadLocation] is the address that must be requested
 * whenever the app downloads the photo (`PhotoRepository.trackDownload`).
 * [currentUserCollectionIds] are the collections of the signed-in user that already hold the photo.
 * [color] (`#RRGGBB`) and [blurHash] stand in for the picture while it loads.
 */
@Serializable
data class Photo(
    val id: String,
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
    val urls: PhotoUrls,
    val htmlUrl: String?,
    val downloadLocation: String?,
    val location: String?,
    val coordinates: PhotoCoordinates?,
    val tags: List<String>,
    val downloads: Int?,
    val exif: PhotoExif?,
    val currentUserCollectionIds: List<String>,
    val user: User?
)

/** Where the photo was taken, in degrees. */
@Serializable
data class PhotoCoordinates(
    val latitude: Double,
    val longitude: Double
)

/** Camera data of a photo; every field is `null` when the photographer did not share it. */
@Serializable
data class PhotoExif(
    val make: String?,
    val model: String?,
    val exposureTime: String?,
    val aperture: String?,
    val focalLength: String?,
    val iso: Int?
)

/**
 * Hotlinked image URLs. Use them as they are; build other sizes from [raw] and keep its `ixid` parameter. [large] is
 * such a size, for a photo that fills a window: [regular] is stretched there and [full] is many times heavier.
 * [small] and [thumb] are for cards and tiny previews.
 */
@Serializable
data class PhotoUrls(
    val raw: String,
    val full: String,
    val large: String,
    val regular: String,
    val small: String,
    val thumb: String
)
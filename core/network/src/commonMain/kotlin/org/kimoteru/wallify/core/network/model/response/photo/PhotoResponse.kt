package org.kimoteru.wallify.core.network.model.response.photo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.kimoteru.wallify.core.common.extensions.CommaSpace
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.extensions.nullIfBlank
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.network.model.response.collection.CollectionResponse
import org.kimoteru.wallify.core.network.model.response.stats.PhotoStatisticsResponse
import org.kimoteru.wallify.core.network.model.response.user.UserResponse
import org.kimoteru.wallify.core.network.model.response.user.toDomain
import org.kimoteru.wallify.core.network.model.response.withReferral

/**
 * Photo as the backend sends it. List endpoints return a summary, so the detail-only fields are `null` there.
 * [urls] are the hotlinked image URLs.
 */
@Serializable
data class PhotoResponse(
    @SerialName("id")
    val id: String,

    @SerialName("created_at")
    val createdAt: String? = null,

    @SerialName("updated_at")
    val updatedAt: String? = null,

    @SerialName("promoted_at")
    val promotedAt: String? = null,

    @SerialName("width")
    val width: Int? = null,

    @SerialName("height")
    val height: Int? = null,

    @SerialName("color")
    val color: String? = null,

    @SerialName("blur_hash")
    val blurHash: String? = null,

    @SerialName("downloads")
    val downloads: Int? = null,

    @SerialName("public_domain")
    val publicDomain: Boolean? = null,

    @SerialName("description")
    val description: String? = null,

    @SerialName("alt_description")
    val altDescription: String? = null,

    @SerialName("exif")
    val exif: ExifResponse? = null,

    @SerialName("location")
    val location: PhotoLocationResponse? = null,

    @SerialName("tags")
    val tags: List<TagResponse> = emptyList(),

    @SerialName("current_user_collections")
    val currentUserCollections: List<CollectionResponse> = emptyList(),

    @SerialName("urls")
    val urls: PhotoUrlsResponse,

    @SerialName("links")
    val links: PhotoLinksResponse? = null,

    @SerialName("user")
    val user: UserResponse? = null,

    @SerialName("statistics")
    val statistics: PhotoStatisticsResponse? = null
)

/** Hotlinked addresses of the photo in the sizes of the backend. */
@Serializable
data class PhotoUrlsResponse(
    @SerialName("raw")
    val raw: String,

    @SerialName("full")
    val full: String? = null,

    @SerialName("regular")
    val regular: String? = null,

    @SerialName("small")
    val small: String? = null,

    @SerialName("thumb")
    val thumb: String? = null
)

/** Addresses of a photo: its page and the download endpoints. */
@Serializable
data class PhotoLinksResponse(
    @SerialName("self")
    val self: String? = null,

    @SerialName("html")
    val html: String? = null,

    @SerialName("download")
    val download: String? = null,

    @SerialName("download_location")
    val downloadLocation: String? = null
)

/** Camera and shooting settings as the backend sends them. */
@Serializable
data class ExifResponse(
    @SerialName("make")
    val make: String? = null,

    @SerialName("model")
    val model: String? = null,

    @SerialName("name")
    val name: String? = null,

    @SerialName("exposure_time")
    val exposureTime: String? = null,

    @SerialName("aperture")
    val aperture: String? = null,

    @SerialName("focal_length")
    val focalLength: String? = null,

    @SerialName("iso")
    val iso: Int? = null
)

/** Where the photo was taken. */
@Serializable
data class PhotoLocationResponse(
    @SerialName("name")
    val name: String? = null,

    @SerialName("city")
    val city: String? = null,

    @SerialName("country")
    val country: String? = null,

    @SerialName("position")
    val position: PositionResponse? = null
)

/** Coordinates of the place. */
@Serializable
data class PositionResponse(
    @SerialName("latitude")
    val latitude: Double? = null,

    @SerialName("longitude")
    val longitude: Double? = null
)

/** A tag of a photo, only its word is used. */
@Serializable
data class TagResponse(
    @SerialName("title")
    val title: String
)

/** Answer of the download tracking endpoint: the URL of the file to download. */
@Serializable
data class PhotoDownloadResponse(
    @SerialName("url")
    val url: String
)

/** The photo of the app; the description falls back to the one written for screen readers. */
fun PhotoResponse.toDomain(): Photo = Photo(
    id = id,
    width = width ?: 0,
    height = height ?: 0,
    color = color ?: String.Empty,
    blurHash = blurHash,
    description = description?.nullIfBlank() ?: altDescription?.nullIfBlank(),
    altDescription = altDescription?.nullIfBlank(),
    createdAt = createdAt,
    updatedAt = updatedAt,
    promotedAt = promotedAt,
    isPublicDomain = publicDomain,
    urls = urls.toDomain(),
    htmlUrl = links?.html?.withReferral(),
    downloadLocation = links?.downloadLocation,
    location = location?.toDisplayName(),
    coordinates = location?.position?.toDomain(),
    tags = tags.map { tag -> tag.title },
    downloads = downloads,
    exif = exif?.toDomain(),
    currentUserCollectionIds = currentUserCollections.map { collection -> collection.id },
    user = user?.toDomain()
)

/** Camera data of the app, empty texts count as missing. */
fun ExifResponse.toDomain(): PhotoExif = PhotoExif(
    make = make?.nullIfBlank(),
    model = model?.nullIfBlank(),
    exposureTime = exposureTime?.nullIfBlank(),
    aperture = aperture?.nullIfBlank(),
    focalLength = focalLength?.nullIfBlank(),
    iso = iso
)

/** The backend sends zeros for a place it does not know, and nobody takes photos at that point of the ocean. */
private fun PositionResponse.toDomain(): PhotoCoordinates? = if (latitude != null && longitude != null) {
    PhotoCoordinates(latitude = latitude, longitude = longitude)
        .takeIf { it != PhotoCoordinates(latitude = 0.0, longitude = 0.0) }
} else {
    null
}

/** The place as one line: its name, else the city and the country. */
private fun PhotoLocationResponse.toDisplayName(): String? =
    name?.nullIfBlank() ?: listOfNotNull(city, country).joinToString(String.CommaSpace).nullIfBlank()
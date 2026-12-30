package org.kimoteru.wallify.core.testing.data

import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoCoordinates
import org.kimoteru.wallify.core.model.photo.PhotoExif
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.topic.Topic
import org.kimoteru.wallify.core.model.user.ProfileImage
import org.kimoteru.wallify.core.model.user.User

/*
 * One model with everything optional left out: a test names only what it is about. Whole, filled models are in
 * `SampleData`.
 */

/** A user without anything optional. */
fun user(
    id: String = "u1",
    username: String = "jane",
    name: String = "Jane Example",
    bio: String? = null,
    location: String? = null,
    email: String? = null,
    totalPhotos: Int = 0,
    totalCollections: Int = 0,
    profileImage: ProfileImage? = null
): User = User(
    id = id,
    username = username,
    name = name,
    firstName = name.substringBefore(' '),
    lastName = null,
    bio = bio,
    location = location,
    portfolioUrl = null,
    instagramUsername = null,
    email = email,
    totalPhotos = totalPhotos,
    totalCollections = totalCollections,
    profileImage = profileImage,
    profileUrl = null
)

/** A photo without anything optional. */
fun photo(
    id: String = "photo",
    width: Int = 300,
    height: Int = 200,
    color: String = "#102030",
    description: String? = null,
    altDescription: String? = null,
    createdAt: String? = null,
    updatedAt: String? = null,
    promotedAt: String? = null,
    isPublicDomain: Boolean? = null,
    htmlUrl: String? = null,
    location: String? = null,
    coordinates: PhotoCoordinates? = null,
    tags: List<String> = emptyList(),
    downloads: Int? = null,
    exif: PhotoExif? = null,
    collectionIds: List<String> = emptyList(),
    user: User? = null
): Photo = Photo(
    id = id,
    width = width,
    height = height,
    color = color,
    blurHash = null,
    description = description,
    altDescription = altDescription,
    createdAt = createdAt,
    updatedAt = updatedAt,
    promotedAt = promotedAt,
    isPublicDomain = isPublicDomain,
    urls = photoUrls(id),
    htmlUrl = htmlUrl,
    downloadLocation = null,
    location = location,
    coordinates = coordinates,
    tags = tags,
    downloads = downloads,
    exif = exif,
    currentUserCollectionIds = collectionIds,
    user = user
)

/** Every size has its own address, so a test sees which quality was taken. */
fun photoUrls(id: String): PhotoUrls = PhotoUrls(
    raw = "https://images.example.com/$id/raw",
    full = "https://images.example.com/$id/full",
    large = "https://images.example.com/$id/large",
    regular = "https://images.example.com/$id/regular",
    small = "https://images.example.com/$id/small",
    thumb = "https://images.example.com/$id/thumb"
)

/** A collection without anything optional. */
fun collection(
    id: String = "1",
    title: String = "Collection $id",
    description: String? = null,
    totalPhotos: Int = 0,
    isPrivate: Boolean = false,
    coverPhoto: Photo? = null,
    user: User? = null
): PhotoCollection = PhotoCollection(
    id = id,
    title = title,
    description = description,
    totalPhotos = totalPhotos,
    isPrivate = isPrivate,
    coverPhoto = coverPhoto,
    user = user
)

/** A topic without anything optional; its id is the slug. */
fun topic(
    slug: String,
    title: String = slug,
    description: String? = null,
    totalPhotos: Int = 0,
    coverPhoto: Photo? = null,
    isIllustration: Boolean = false
): Topic = Topic(
    id = slug,
    slug = slug,
    title = title,
    description = description,
    totalPhotos = totalPhotos,
    coverPhoto = coverPhoto,
    isIllustration = isIllustration
)
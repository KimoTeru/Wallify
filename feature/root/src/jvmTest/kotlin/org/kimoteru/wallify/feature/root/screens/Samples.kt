package org.kimoteru.wallify.feature.root.screens

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.common.response.ResponseException
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoUrls
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi

internal val ServerError = ResponseError(message = "down", code = 500)

private val Ended = LoadState.NotLoading(endOfPaginationReached = true)

/** A list loaded to its end. */
internal fun <T : Any> loaded(vararg items: T): Flow<PagingData<T>> =
    flowOf(PagingData.from(items.toList(), LoadStates(refresh = Ended, prepend = Ended, append = Ended)))

/** A list whose first page is still loading. */
internal fun <T : Any> loading(): Flow<PagingData<T>> =
    flowOf(PagingData.from(emptyList(), LoadStates(refresh = LoadState.Loading, prepend = Ended, append = Ended)))

/** A list whose first page failed. */
internal fun <T : Any> failed(): Flow<PagingData<T>> = flowOf(
    PagingData.from(
        emptyList(),
        LoadStates(refresh = LoadState.Error(ResponseException(ServerError)), prepend = Ended, append = Ended)
    )
)

/** Cards are told apart by their authors: a card has no other text. */
internal fun card(id: String, author: String): PhotoCardUi = PhotoCardUi(
    id = id,
    imageUrl = "",
    lowImageUrl = "",
    aspectRatio = 1f,
    colorArgb = 0xFF336699L,
    author = AvatarUi(name = author, initials = "A", imageUrl = null)
)

internal fun user(): User = User(
    id = "u1",
    username = "jane",
    name = "Jane Example",
    firstName = "Jane",
    lastName = null,
    bio = "Mountains and rain",
    location = "Oslo",
    portfolioUrl = null,
    instagramUsername = null,
    email = null,
    totalPhotos = 12,
    totalCollections = 3,
    profileImage = null,
    profileUrl = null
)

internal fun collection(id: Int, title: String): PhotoCollection = PhotoCollection(
    id = id,
    title = title,
    description = null,
    totalPhotos = 5,
    isPrivate = false,
    coverPhoto = null,
    user = null
)

internal fun photo(): Photo = Photo(
    id = "photo",
    width = 300,
    height = 200,
    color = "#102030",
    blurHash = null,
    description = "A lake",
    urls = PhotoUrls(raw = "raw", full = "full", regular = "regular", small = "small", thumb = "thumb"),
    htmlUrl = "https://example.com/photo",
    downloadLocation = null,
    location = "Oslo",
    tags = listOf("lake"),
    downloads = 5,
    exif = null,
    currentUserCollectionIds = listOf(1),
    user = user()
)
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
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.time.DeviceTime
import org.kimoteru.wallify.core.presentation.collection.CollectionCardUi
import org.kimoteru.wallify.core.presentation.photo.AvatarUi
import org.kimoteru.wallify.core.presentation.photo.PhotoCardUi
import org.kimoteru.wallify.core.presentation.topic.TopicCardUi
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.collection as buildCollection
import org.kimoteru.wallify.core.testing.data.pagingOf

internal val ServerError = ResponseError(message = "down", code = 500)

private val Ended = LoadState.NotLoading(endOfPaginationReached = true)

/** A list loaded to its end. */
internal fun <T : Any> loaded(vararg items: T): Flow<PagingData<T>> = flowOf(pagingOf(items.toList()))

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

internal fun user(): User = SampleData.currentUser

/** The whole photo of [user]: with a description, tags, camera data and a place. */
internal fun photo(): Photo = SampleData.photos.first()

internal fun collection(id: String, title: String): PhotoCollection =
    buildCollection(id = id, title = title, totalPhotos = 5)

internal fun topicCard(slug: String, title: String): TopicCardUi =
    TopicCardUi(slug = slug, title = title, coverUrl = null)

internal fun collectionCard(id: String, title: String): CollectionCardUi =
    CollectionCardUi(id = id, title = title, totalPhotos = 5, coverUrl = null)

/** Saturday, the 26th of December. */
internal val SampleTime = DeviceTime(hour = 20, minute = 41, weekday = 5, day = 26, month = 12, is24Hour = true)
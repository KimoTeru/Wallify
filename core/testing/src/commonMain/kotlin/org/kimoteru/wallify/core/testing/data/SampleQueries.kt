package org.kimoteru.wallify.core.testing.data

import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation

/** The state of a list that has nothing more to load. */
private val Ended = LoadState.NotLoading(endOfPaginationReached = true)

/** What the backend answers for something it does not have. */
val NotFound: ResponseError = ResponseError(message = "Not found", code = 404)

/** A list loaded to its end. */
fun <T : Any> pagingOf(items: List<T>): PagingData<T> =
    PagingData.from(items, LoadStates(refresh = Ended, prepend = Ended, append = Ended))

/** The item, or the failure of a backend that has none. */
internal fun <T> T?.asResource(): Resource<T> = if (this == null) Resource.Error(NotFound) else Resource.Success(this)

/** The photos of one orientation, as the backend filters them; all for `null`. */
internal fun List<Photo>.with(orientation: PhotoOrientation?): List<Photo> = when (orientation) {
    null -> this
    PhotoOrientation.Landscape -> filter { photo -> photo.width > photo.height }
    PhotoOrientation.Portrait -> filter { photo -> photo.width < photo.height }
    PhotoOrientation.Squarish -> filter { photo -> photo.width == photo.height }
}
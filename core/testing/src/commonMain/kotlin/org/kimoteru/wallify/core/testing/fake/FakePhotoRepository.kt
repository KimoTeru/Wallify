package org.kimoteru.wallify.core.testing.fake

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.domain.repository.PhotoRepository
import org.kimoteru.wallify.core.model.photo.ImageQuality
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.testing.data.NotFound
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.asResource
import org.kimoteru.wallify.core.testing.data.pagingOf
import org.kimoteru.wallify.core.testing.data.with

/** Photos in memory: a saved change reaches the flow of the photo, like it does through the database. */
class FakePhotoRepository(photos: List<Photo> = SampleData.photos) : PhotoRepository {
    /** The photos as they are now, changed by the calls. */
    private val saved = MutableStateFlow(photos)

    /** Answer for any single photo instead of the saved ones: loading, a failure, a photo of the test. */
    val photo = MutableStateFlow<Resource<Photo>?>(null)

    /** Answer for a random set instead of the saved photos. */
    var answer: (suspend () -> Response<List<Photo>>)? = null

    /** Answers instead of an immediate success of the download and of a change. */
    var downloadAnswer: (suspend () -> Response<String>)? = null

    /** Answer about the weight of an original file, in bytes. */
    var originalSize: Response<Long> = Response.Success(4_600_000L)

    /** Answers a change of a photo instead of an immediate success. */
    var updateAnswer: (suspend () -> Response<Photo>)? = null

    /** How many times the editorial feed was built. */
    var feedRequests = 0

    /** How many times a photo was asked for. */
    var photoRequests = 0

    /** `forceRefresh` of every request for a random set, in order. */
    val requests = mutableListOf<Boolean>()

    /** Filters of each of [requests]. */
    val queries = mutableListOf<RandomPhotoQuery>()

    /** The quality of the last download, `null` before the first. */
    var downloadQuality: ImageQuality? = null

    /** Ids of the photos whose weight was asked for, in order. */
    val sizeRequests = mutableListOf<String>()

    /** The changes of photos that were asked for, in order. */
    val updates = mutableListOf<UpdatePhotoParams>()

    override fun getPhotosFlow(): Flow<PagingData<Photo>> {
        feedRequests++
        return flowOf(pagingOf(saved.value))
    }

    override fun getPhotoFlow(id: String): Flow<Resource<Photo>> {
        photoRequests++
        return combine(photo, saved) { answer, photos -> answer ?: photos.find { it.id == id }.asResource() }
    }

    override suspend fun getRandomPhoto(query: RandomPhotoQuery): Response<Photo> =
        saved.value.with(query.orientation).firstOrNull()?.let { Response.Success(it) } ?: Response.Error(NotFound)

    override suspend fun getRandomPhotos(
        count: Int,
        query: RandomPhotoQuery,
        forceRefresh: Boolean
    ): Response<List<Photo>> {
        requests += forceRefresh
        queries += query
        return answer?.invoke() ?: Response.Success(saved.value.with(query.orientation).take(count))
    }

    override suspend fun trackDownload(photoId: String, quality: ImageQuality): Response<String> {
        downloadQuality = quality
        return downloadAnswer?.invoke() ?: Response.Success("https://example.com/$photoId")
    }

    override suspend fun getOriginalSize(photo: Photo): Response<Long> {
        sizeRequests += photo.id
        return originalSize
    }

    override suspend fun updatePhoto(id: String, params: UpdatePhotoParams): Response<Photo> {
        updates += params
        updateAnswer?.let { return it() }

        val old = saved.value.find { it.id == id } ?: return Response.Error(NotFound)
        val changed = old.copy(
            description = params.description ?: old.description,
            location = params.location?.name ?: old.location
        )
        saved.update { photos -> photos.map { if (it.id == id) changed else it } }

        return Response.Success(changed)
    }
}
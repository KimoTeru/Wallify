package org.kimoteru.wallify.core.testing.fake

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.repository.UserRepository
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.UserPhotosOrder
import org.kimoteru.wallify.core.model.stats.Statistics
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.testing.data.NotFound
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.data.asResource
import org.kimoteru.wallify.core.testing.data.pagingOf
import org.kimoteru.wallify.core.testing.data.with

/**
 * Users in memory. Nobody is signed in unless [currentUser] says so, like before the first load. The profiles show what
 * is theirs among [savedPhotos] and [savedCollections].
 */
class FakeUserRepository(
    currentUser: User? = null,
    private val users: List<User> = SampleData.users,
    private val savedPhotos: List<Photo> = SampleData.photos,
    private val savedCollections: StateFlow<List<PhotoCollection>> = MutableStateFlow(SampleData.collections),
    private val statistics: Statistics = SampleData.statistics
) : UserRepository {
    override val currentUser = MutableStateFlow(currentUser)
    override val currentUserLoadError = MutableStateFlow<ResponseError?>(null)
    override val uploadPageUrl: String = "https://example.com/upload"

    /** Answers instead of the sample users and collections: loading, a failure, data of the test. */
    val user = MutableStateFlow<Resource<User>?>(null)

    /** The collections of the test instead of [savedCollections]; `null` shows the saved ones. */
    val collections = MutableStateFlow<Resource<List<PhotoCollection>>?>(null)

    /** Answers a change of the profile instead of the fake. */
    var updateAnswer: (suspend () -> Response<User>)? = null

    /** Usernames the profile was asked for, in order. */
    val userRequests = mutableListOf<String>()

    /** Usernames the photos were asked for, in order. */
    val photoRequests = mutableListOf<String>()

    /** Usernames the collections were asked for, in order. */
    val collectionRequests = mutableListOf<String>()

    /** Whose statistics were asked for, in order. */
    val statisticsRequests = mutableListOf<String>()

    /** Filters of the requests for photos. */
    val photoFilters = mutableListOf<Pair<PhotoOrientation?, UserPhotosOrder?>>()

    /** Usernames whose saved data was asked to be taken for old. */
    val invalidated = mutableListOf<String>()

    /** The changes of the profile that were asked for, in order. */
    val updates = mutableListOf<UpdateUserParams>()

    /** How many times the load of the current user was asked to be repeated. */
    var retries = 0

    override fun retryCurrentUserLoad() {
        retries++
    }

    override fun clearCurrentUser() {
        currentUser.value = null
    }

    override suspend fun updateCurrentUser(params: UpdateUserParams): Response<User> {
        updates += params
        updateAnswer?.let { return it() }

        val old = currentUser.value ?: return Response.Error(NotFound)
        val changed = old.copy(
            username = params.username ?: old.username,
            firstName = params.firstName ?: old.firstName,
            lastName = params.lastName ?: old.lastName,
            email = params.email ?: old.email,
            portfolioUrl = params.portfolioUrl ?: old.portfolioUrl,
            location = params.location ?: old.location,
            bio = params.bio ?: old.bio,
            instagramUsername = params.instagramUsername ?: old.instagramUsername
        )
        currentUser.value = changed

        return Response.Success(changed)
    }

    override fun getUserFlow(username: String): Flow<Resource<User>> {
        userRequests += username
        return user.map { answer -> answer ?: users.find { it.username == username }.asResource() }
    }

    override fun getUserPhotosFlow(
        username: String,
        order: UserPhotosOrder?,
        orientation: PhotoOrientation?
    ): Flow<PagingData<Photo>> {
        photoRequests += username
        photoFilters += orientation to order
        return flowOf(pagingOf(savedPhotos.filter { it.user?.username == username }.with(orientation)))
    }

    override suspend fun invalidateUserPhotos(username: String) {
        invalidated += username
    }

    override fun getUserCollectionsFlow(username: String): Flow<PagingData<PhotoCollection>> =
        savedCollections.map { saved -> pagingOf(saved.of(username)) }

    override fun getUserCollectionListFlow(username: String): Flow<Resource<List<PhotoCollection>>> {
        collectionRequests += username
        return combine(collections, savedCollections) { answer, saved ->
            answer ?: Resource.Success(saved.of(username))
        }
    }

    override fun getUserStatisticsFlow(username: String, quantity: Int?): Flow<Resource<Statistics>> {
        statisticsRequests += username
        return flowOf(Resource.Success(statistics))
    }

    /** The collections this user has made. */
    private fun List<PhotoCollection>.of(username: String): List<PhotoCollection> =
        filter { it.user?.username == username }
}
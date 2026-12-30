package org.kimoteru.wallify.feature.root.screens

import kotlin.test.Test
import org.kimoteru.wallify.feature.collections.presentation.ui.CollectionContract
import org.kimoteru.wallify.feature.photo.presentation.ui.PhotoContract
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract
import org.kimoteru.wallify.feature.random.presentation.ui.RandomContract

/**
 * Loading, emptiness and failure of every screen that has them, against the accepted pictures: one each, on a phone at
 * night. A loading picture does not move: a test runs no endless animation, the shimmer and the spinners stand still.
 */
class StateScreenshotTest {

    @Test
    fun feedLoading() = capture("feed-phone-loading") {
        SampleScreens.Feed(photoFlow = loading(), topicFlow = loading(), showcaseFlow = loading())
    }

    @Test
    fun feedEmpty() = capture("feed-phone-empty") {
        SampleScreens.Feed(photoFlow = loaded(), topicFlow = loaded(), showcaseFlow = loaded())
    }

    @Test
    fun feedError() = capture("feed-phone-error") {
        SampleScreens.Feed(photoFlow = failed(), topicFlow = failed(), showcaseFlow = failed())
    }

    @Test
    fun topicsLoading() = capture("topics-phone-loading") {
        SampleScreens.Topics(topicFlow = loading(), photoFlow = loading())
    }

    @Test
    fun topicsEmpty() = capture("topics-phone-empty") { SampleScreens.Topics(photoFlow = loaded()) }

    @Test
    fun topicsError() = capture("topics-phone-error") {
        SampleScreens.Topics(topicFlow = failed(), photoFlow = failed())
    }

    @Test
    fun randomLoading() = capture("random-phone-loading") {
        SampleScreens.Random(state = RandomContract.UiState(isLoading = true))
    }

    @Test
    fun randomEmpty() = capture("random-phone-empty") { SampleScreens.Random(state = RandomContract.UiState()) }

    @Test
    fun randomError() = capture("random-phone-error") {
        SampleScreens.Random(state = RandomContract.UiState(error = ServerError))
    }

    @Test
    fun photoLoading() = capture("photo-phone-loading") { SampleScreens.Photo(state = PhotoContract.UiState()) }

    @Test
    fun photoError() = capture("photo-phone-error") {
        SampleScreens.Photo(state = PhotoContract.UiState(isLoading = false, error = ServerError))
    }

    @Test
    fun collectionsLoading() = capture("collections-phone-loading") {
        SampleScreens.Collections(collectionFlow = loading())
    }

    @Test
    fun collectionsEmpty() = capture("collections-phone-empty") {
        SampleScreens.Collections(collectionFlow = loaded())
    }

    @Test
    fun collectionsError() = capture("collections-phone-error") {
        SampleScreens.Collections(collectionFlow = failed())
    }

    @Test
    fun collectionLoading() = capture("collection-phone-loading") {
        SampleScreens.Collection(photoFlow = loading(), state = CollectionContract.UiState())
    }

    @Test
    fun collectionEmpty() = capture("collection-phone-empty") { SampleScreens.Collection(photoFlow = loaded()) }

    @Test
    fun collectionError() = capture("collection-phone-error") {
        SampleScreens.Collection(state = CollectionContract.UiState(isLoading = false, error = ServerError))
    }

    @Test
    fun profileLoading() = capture("profile-phone-loading") {
        SampleScreens.Profile(photoFlow = loading(), state = ProfileContract.UiState())
    }

    @Test
    fun profileEmpty() = capture("profile-phone-empty") { SampleScreens.Profile(photoFlow = loaded()) }

    @Test
    fun profileError() = capture("profile-phone-error") {
        SampleScreens.Profile(
            photoFlow = failed(),
            state = ProfileContract.UiState(isLoading = false, error = ServerError)
        )
    }

    @Test
    fun downloadsEmpty() = capture("downloads-phone-empty") { SampleScreens.Downloads(downloads = emptyList()) }
}
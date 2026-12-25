package org.kimoteru.wallify.core.testing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.getOrNull
import org.kimoteru.wallify.core.model.photo.Photo
import org.kimoteru.wallify.core.model.photo.PhotoOrientation
import org.kimoteru.wallify.core.model.photo.RandomPhotoQuery
import org.kimoteru.wallify.core.model.photo.UpdatePhotoLocation
import org.kimoteru.wallify.core.model.photo.UpdatePhotoParams
import org.kimoteru.wallify.core.model.settings.UserSettings
import org.kimoteru.wallify.core.model.stats.RequestStats
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.testing.data.SampleData
import org.kimoteru.wallify.core.testing.fake.FakeAuthRepository
import org.kimoteru.wallify.core.testing.fake.FakeCollectionRepository
import org.kimoteru.wallify.core.testing.fake.FakePhotoRepository
import org.kimoteru.wallify.core.testing.fake.FakeRequestStatsRepository
import org.kimoteru.wallify.core.testing.fake.FakeUserRepository

/** The fakes keep the contracts of the interfaces: a test on a fake that does not would prove nothing. */
class FakeRepositoriesTest {

    @Test
    fun sampleDataFitsTogether() {
        val userIds = SampleData.users.map { it.id }
        val collectionIds = SampleData.collections.map { it.id }

        assertTrue(SampleData.photos.mapNotNull { it.user?.id }.all { it in userIds })
        assertTrue(SampleData.photos.flatMap { it.currentUserCollectionIds }.all { it in collectionIds })
        assertEquals(SampleData.photos.size, SampleData.photos.distinctBy { it.id }.size)
    }

    @Test
    fun sampleDataHasPhotosOfEveryOrientation() = runTest {
        val repository = FakePhotoRepository()

        PhotoOrientation.entries.forEach { orientation ->
            assertIs<Response.Success<*>>(repository.getRandomPhoto(RandomPhotoQuery(orientation = orientation)))
        }
    }

    /** A setting that is lost on the way shows up only when its value is not the default one. */
    @Test
    fun sampleSettingsDifferFromTheDefaultInEveryField() {
        val fields = listOf(
            UserSettings::languageTag,
            UserSettings::themeMode,
            UserSettings::glassMode,
            UserSettings::glass,
            UserSettings::animationSpeed,
            UserSettings::motion,
            UserSettings::haptics,
            UserSettings::photoLayout,
            UserSettings::photoColumns,
            UserSettings::screenLayout,
            UserSettings::listImageQuality,
            UserSettings::detailImageQuality,
            UserSettings::downloadImageQuality
        )

        fields.forEach { field ->
            assertNotEquals(field.get(UserSettings.Default), field.get(SampleData.userSettings), field.name)
        }
    }

    @Test
    fun savedChangeOfAPhotoReachesItsFlow() = runTest {
        val repository = FakePhotoRepository()

        repository.updatePhoto("lake", UpdatePhotoParams(location = UpdatePhotoLocation(name = "Bergen")))

        val photo = assertIs<Resource.Success<Photo>>(repository.getPhotoFlow("lake").first()).data
        assertEquals("Bergen", photo.location)
    }

    @Test
    fun unknownPhotoIsNotFound() = runTest {
        val answer = FakePhotoRepository().getPhotoFlow("missing").first()

        assertEquals(404, assertIs<Resource.Error>(answer).error.code)
    }

    @Test
    fun createdCollectionIsThereUntilItIsDeleted() = runTest {
        val repository = FakeCollectionRepository()

        val created = checkNotNull(repository.createCollection(title = "New").getOrNull())
        assertIs<Resource.Success<*>>(repository.getCollectionFlow(created.id).first())

        repository.deleteCollection(created.id)
        assertIs<Resource.Error>(repository.getCollectionFlow(created.id).first())
    }

    @Test
    fun changedProfileIsPublishedToTheCurrentUser() = runTest {
        val repository = FakeUserRepository(currentUser = SampleData.currentUser)

        repository.updateCurrentUser(UpdateUserParams(bio = "Hello"))

        assertEquals(SampleData.currentUser.copy(bio = "Hello"), repository.currentUser.value)
    }

    @Test
    fun sessionFollowsTheSignInAndTheSignOut() = runTest {
        val repository = FakeAuthRepository()

        repository.signIn()
        assertTrue(repository.isSignedIn.first())

        repository.signOut()
        assertEquals(false, repository.isSignedIn.first())
    }

    @Test
    fun resetKeepsTheRateLimitOfTheBackend() = runTest {
        val repository = FakeRequestStatsRepository(SampleData.requestStats)

        repository.reset()

        assertEquals(RequestStats(rateLimit = SampleData.requestStats.rateLimit), repository.stats.value)
    }

    @Test
    fun nobodyIsSignedInAtFirst() {
        assertNull(FakeUserRepository().currentUser.value)
    }
}
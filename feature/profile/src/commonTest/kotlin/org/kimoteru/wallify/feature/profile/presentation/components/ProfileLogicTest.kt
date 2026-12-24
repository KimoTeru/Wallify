package org.kimoteru.wallify.feature.profile.presentation.components

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.kimoteru.wallify.core.common.dispatcher.AppDispatchers
import org.kimoteru.wallify.core.common.extensions.Empty
import org.kimoteru.wallify.core.common.response.Resource
import org.kimoteru.wallify.core.common.response.Response
import org.kimoteru.wallify.core.common.response.ResponseError
import org.kimoteru.wallify.core.domain.usecase.settings.ObserveUserSettingsUseCase
import org.kimoteru.wallify.core.model.collection.PhotoCollection
import org.kimoteru.wallify.core.model.user.UpdateUserParams
import org.kimoteru.wallify.core.model.user.User
import org.kimoteru.wallify.core.platform.managers.intent.IntentNavigator
import org.kimoteru.wallify.core.presentation.components.units.notifier_manager.domain.NotifierManager
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.EditField
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.Tab
import org.kimoteru.wallify.feature.profile.presentation.ui.ProfileContract.UiEvent
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileLogicTest {

    private val dispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(dispatcher)
    private val userRepository = FakeUserRepository()
    private val collectionRepository = FakeCollectionRepository()
    private val intentNavigator = FakeIntentNavigator()
    private val notifierManager = FakeNotifierManager()

    @BeforeTest
    fun startKoinWithFakes() {
        startKoin {
            modules(
                module {
                    single<AppDispatchers> { dispatchers }
                    single<IntentNavigator> { intentNavigator }
                    single<NotifierManager> { notifierManager }
                }
            )
        }
    }

    @AfterTest
    fun stopKoinAfterTest() = stopKoin()

    @Test
    fun ownProfileOpensWithTheSavedUser() = runTest(dispatcher) {
        userRepository.currentUser.value = user()

        val logic = createLogic(ProfileTarget.CurrentUser)

        val state = logic.uiState.value
        assertEquals("jane", state.user?.username)
        assertTrue(state.isOwn)
        assertFalse(state.isLoading)
    }

    @Test
    fun ownProfileWaitsForTheSignedInUser() = runTest(dispatcher) {
        createLogic(ProfileTarget.CurrentUser)
        runCurrent()
        assertTrue(userRepository.userRequests.isEmpty())

        userRepository.currentUser.value = user()
        runCurrent()

        assertEquals(listOf("jane"), userRepository.userRequests)
    }

    @Test
    fun anotherUserIsNotTheOwnProfile() = runTest(dispatcher) {
        userRepository.currentUser.value = user()
        userRepository.user.value = Resource.Success(user(id = "u2", username = "kim"))

        val logic = createLogic(ProfileTarget.Username("kim"))
        runCurrent()

        assertEquals(listOf("kim"), userRepository.userRequests)
        assertFalse(logic.uiState.value.isOwn)
    }

    @Test
    fun ownNameOpenedFromAPhotoIsTheOwnProfile() = runTest(dispatcher) {
        userRepository.currentUser.value = user()
        userRepository.user.value = Resource.Success(user())

        val logic = createLogic(ProfileTarget.Username("jane"))
        runCurrent()

        assertTrue(logic.uiState.value.isOwn)
    }

    @Test
    fun retryAfterAFailureAsksAgain() = runTest(dispatcher) {
        userRepository.user.value = Resource.Error(FAILURE)
        val logic = createLogic(ProfileTarget.Username("kim"))
        runCurrent()
        assertEquals(FAILURE, logic.uiState.value.error)

        userRepository.user.value = Resource.Success(user(id = "u2", username = "kim"))
        logic.obtainUiEvent(UiEvent.Retry)
        runCurrent()

        assertNull(logic.uiState.value.error)
        assertEquals("kim", logic.uiState.value.user?.username)
        assertEquals(2, userRepository.userRequests.size)
    }

    @Test
    fun openedCollectionStaysBehindThePhotosTab() = runTest(dispatcher) {
        val logic = createLogic(ProfileTarget.Username("kim"))
        backgroundScope.launch { logic.collectionPhotos.collect {} }
        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Collections))
        logic.obtainUiEvent(UiEvent.OpenCollection(collection(id = 7)))
        runCurrent()
        assertEquals(listOf(7), collectionRepository.photoRequests)

        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Photos))
        assertNull(logic.uiState.value.shownCollection)

        logic.obtainUiEvent(UiEvent.SelectTab(Tab.Collections))
        assertEquals(7, logic.uiState.value.shownCollection?.id)

        logic.obtainUiEvent(UiEvent.CloseCollection)
        assertNull(logic.uiState.value.shownCollection)
    }

    @Test
    fun onlyChangedFieldsAreSavedAndTheFormCloses() = runTest(dispatcher) {
        val logic = createOwnLogic()
        userRepository.updateAnswer = { Response.Success(user()) }

        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(UiEvent.ChangeEditField(EditField.Bio, "Hello"))
        logic.obtainUiEvent(UiEvent.SaveEdit)
        runCurrent()

        assertEquals(listOf(UpdateUserParams(bio = "Hello")), userRepository.updates)
        assertNull(logic.uiState.value.editForm)
        assertFalse(logic.uiState.value.isSaving)
    }

    @Test
    fun emptyUsernameIsNotSaved() = runTest(dispatcher) {
        val logic = createOwnLogic()

        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(UiEvent.ChangeEditField(EditField.Username, String.Empty))
        logic.obtainUiEvent(UiEvent.SaveEdit)
        runCurrent()

        assertTrue(userRepository.updates.isEmpty())
        assertNotNull(logic.uiState.value.editForm)
    }

    @Test
    fun secondPressOnSaveIsIgnoredWhileSaving() = runTest(dispatcher) {
        val logic = createOwnLogic()
        val answer = CompletableDeferred<Response<User>>()
        userRepository.updateAnswer = { answer.await() }
        logic.obtainUiEvent(UiEvent.ShowEdit)

        logic.obtainUiEvent(UiEvent.SaveEdit)
        runCurrent()
        logic.obtainUiEvent(UiEvent.SaveEdit)
        runCurrent()

        assertTrue(logic.uiState.value.isSaving)
        assertEquals(1, userRepository.updates.size)
    }

    @Test
    fun failedSaveKeepsTheFormAndRepeatsWithItsLastText() = runTest(dispatcher) {
        val logic = createOwnLogic()
        userRepository.updateAnswer = { Response.Error(FAILURE) }
        logic.obtainUiEvent(UiEvent.ShowEdit)
        logic.obtainUiEvent(UiEvent.ChangeEditField(EditField.Bio, "One"))
        logic.obtainUiEvent(UiEvent.SaveEdit)
        val repeat = assertNotNull(notifierManager.awaitShown().onAction)
        runCurrent()
        assertEquals("One", logic.uiState.value.editForm?.bio)

        logic.obtainUiEvent(UiEvent.ChangeEditField(EditField.Bio, "Two"))
        userRepository.updateAnswer = { Response.Success(user()) }
        repeat()
        runCurrent()

        assertEquals(listOf("One", "Two"), userRepository.updates.map { it.bio })
        assertNull(logic.uiState.value.editForm)
    }

    @Test
    fun photosAreLoadedAgainAfterTheUploadPage() = runTest(dispatcher) {
        val logic = createOwnLogic()
        backgroundScope.launch { logic.photos.collect {} }
        runCurrent()
        logic.onResume()
        runCurrent()
        assertTrue(userRepository.invalidated.isEmpty())

        logic.obtainUiEvent(UiEvent.Upload)
        logic.onResume()
        logic.onResume()
        runCurrent()

        assertEquals(listOf(userRepository.uploadPageUrl), intentNavigator.openedUrls)
        assertEquals(listOf("jane"), userRepository.invalidated)
        assertEquals(listOf("jane", "jane"), userRepository.photoRequests)
    }

    private fun createOwnLogic(): ProfileLogic {
        userRepository.currentUser.value = user()
        return createLogic(ProfileTarget.CurrentUser)
    }

    private fun createLogic(target: ProfileTarget): ProfileLogic = ProfileLogic(
        target = target,
        userRepository = userRepository,
        collectionRepository = collectionRepository,
        observeUserSettings = ObserveUserSettingsUseCase(FakeUserSettingsRepository(), dispatchers)
    ).apply { onCreate() }

    private fun user(id: String = "u1", username: String = "jane"): User = User(
        id = id,
        username = username,
        name = "Jane Example",
        firstName = "Jane",
        lastName = null,
        bio = null,
        location = null,
        portfolioUrl = null,
        instagramUsername = null,
        email = null,
        totalPhotos = 0,
        totalCollections = 0,
        profileImage = null,
        profileUrl = null
    )

    private fun collection(id: Int): PhotoCollection = PhotoCollection(
        id = id,
        title = "Collection $id",
        description = null,
        totalPhotos = 0,
        isPrivate = false,
        coverPhoto = null,
        user = null
    )

    private companion object {
        val FAILURE = ResponseError(message = "down", code = 500)
    }
}
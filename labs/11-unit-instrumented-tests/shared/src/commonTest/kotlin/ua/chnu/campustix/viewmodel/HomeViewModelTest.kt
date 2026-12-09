package ua.chnu.campustix.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ua.chnu.campustix.core.DataError
import ua.chnu.campustix.core.Result
import ua.chnu.campustix.domain.auth.LogoutUseCase
import ua.chnu.campustix.domain.posts.GetPostsPageUseCase
import ua.chnu.campustix.domain.saved.ObserveSavedPostsUseCase
import ua.chnu.campustix.domain.saved.SavePostNoteUseCase
import ua.chnu.campustix.domain.saved.ToggleSavedPostUseCase
import ua.chnu.campustix.domain.user.GetCurrentUserUseCase
import ua.chnu.campustix.fakes.FakeSavedPostRepository
import ua.chnu.campustix.fakes.FakeUserRepository
import ua.chnu.campustix.fakes.StubAuthRepository
import ua.chnu.campustix.fakes.StubPostRepository
import ua.chnu.campustix.fakes.testPost
import ua.chnu.campustix.presentation.home.HomeAction
import ua.chnu.campustix.presentation.home.HomeEvent
import ua.chnu.campustix.presentation.home.HomeTab
import ua.chnu.campustix.presentation.home.HomeViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    // viewModelScope uses Dispatchers.Main; in a unit test there is no UI thread,
    // so Main is replaced by a test dispatcher that runs coroutines at once
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val savedRepository = FakeSavedPostRepository()
    private val authRepository = StubAuthRepository()

    private fun viewModel(userRepository: FakeUserRepository = FakeUserRepository()) = HomeViewModel(
        getCurrentUserUseCase = GetCurrentUserUseCase(userRepository),
        getPostsPageUseCase = GetPostsPageUseCase(StubPostRepository()),
        logoutUseCase = LogoutUseCase(authRepository),
        observeSavedPostsUseCase = ObserveSavedPostsUseCase(savedRepository),
        toggleSavedPostUseCase = ToggleSavedPostUseCase(savedRepository),
        savePostNoteUseCase = SavePostNoteUseCase(savedRepository),
    )

    @Test
    fun loadsCurrentUserOnStart() {
        val vm = viewModel()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("Emily Johnson", state.user?.fullName)
        assertEquals(HomeTab.Feed, state.selectedTab)
    }

    @Test
    fun userLoadErrorIsShownAsEvent() = runTest {
        val vm = viewModel(FakeUserRepository(Result.Failure(DataError.NoInternet)))

        assertEquals(HomeEvent.ShowError(DataError.NoInternet), vm.events.first())
        assertNull(vm.state.value.user)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun unauthorizedUserLoadShowsNoError() = runTest {
        val vm = viewModel(FakeUserRepository(Result.Failure(DataError.Unauthorized)))

        // MainViewModel moves to sign in by itself; Home only must not show an extra error
        vm.onAction(HomeAction.OnSettingsClick)
        assertEquals(HomeEvent.NavigateToSettings, vm.events.first())
    }

    @Test
    fun postsSavedBeforeAreMarkedWhenTheScreenOpens() = runTest {
        savedRepository.save(testPost(7))

        val vm = viewModel()

        assertEquals(setOf(7), vm.state.value.savedIds)
        assertEquals(listOf(7), vm.state.value.savedPosts.map { it.post.id })
    }

    @Test
    fun firstPressSavesSecondPressRemoves() = runTest {
        val vm = viewModel()
        val post = testPost(3)

        vm.onAction(HomeAction.OnToggleSave(post))
        assertTrue(3 in vm.state.value.savedIds)
        assertTrue(savedRepository.isSaved(3))

        vm.onAction(HomeAction.OnToggleSave(post))
        assertFalse(3 in vm.state.value.savedIds)
        assertFalse(savedRepository.isSaved(3))
    }

    @Test
    fun savedTabShowsNewestFirst() {
        val vm = viewModel()

        vm.onAction(HomeAction.OnToggleSave(testPost(1)))
        vm.onAction(HomeAction.OnToggleSave(testPost(2)))

        assertEquals(listOf(2, 1), vm.state.value.savedPosts.map { it.post.id })
    }

    @Test
    fun noteIsTrimmedAndBlankNoteRemoved() {
        val vm = viewModel()
        vm.onAction(HomeAction.OnToggleSave(testPost(1)))

        vm.onAction(HomeAction.OnSaveNote(1, "  Read before the seminar  "))
        assertEquals("Read before the seminar", vm.state.value.savedPosts.single().note)

        vm.onAction(HomeAction.OnSaveNote(1, "   "))
        assertNull(vm.state.value.savedPosts.single().note)
    }

    @Test
    fun tabSelectionChangesState() {
        val vm = viewModel()

        vm.onAction(HomeAction.OnTabSelect(HomeTab.Saved))
        assertEquals(HomeTab.Saved, vm.state.value.selectedTab)

        vm.onAction(HomeAction.OnTabSelect(HomeTab.Feed))
        assertEquals(HomeTab.Feed, vm.state.value.selectedTab)
    }

    @Test
    fun logoutCallsRepositoryAndNavigatesToSignIn() = runTest {
        val vm = viewModel()

        vm.onAction(HomeAction.OnLogoutClick)

        assertEquals(HomeEvent.NavigateToAuth, vm.events.first())
        assertEquals(1, authRepository.logoutCalls)
    }
}

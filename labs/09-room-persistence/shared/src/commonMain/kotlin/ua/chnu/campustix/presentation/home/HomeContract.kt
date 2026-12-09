package ua.chnu.campustix.presentation.home

import androidx.compose.runtime.Immutable
import ua.chnu.campustix.core.DataError
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.saved.SavedPost
import ua.chnu.campustix.domain.user.User

// Two pages of the bottom navigation
enum class HomeTab { Feed, Saved }

@Immutable
data class HomeState(
    val isLoading: Boolean = true,
    val user: User? = null,
    val selectedTab: HomeTab = HomeTab.Feed,
    // the result of the SQL query: what is in the database now
    val savedPosts: List<SavedPost> = emptyList(),
    // ids of the saved posts: the feed uses them to draw a filled or an outlined bookmark
    val savedIds: Set<Int> = emptySet(),
)

sealed class HomeAction {
    data object OnSettingsClick : HomeAction()
    data object OnLogoutClick : HomeAction()
    data class OnTabSelect(val tab: HomeTab) : HomeAction()
    data class OnToggleSave(val post: Post) : HomeAction()
    data class OnSaveNote(val postId: Int, val text: String) : HomeAction()
}

sealed class HomeEvent {
    data class ShowError(val error: DataError) : HomeEvent()
    data object NavigateToSettings : HomeEvent()
    data object NavigateToAuth : HomeEvent()
}

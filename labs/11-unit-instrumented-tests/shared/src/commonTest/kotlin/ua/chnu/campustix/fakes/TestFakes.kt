package ua.chnu.campustix.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ua.chnu.campustix.core.DataError
import ua.chnu.campustix.core.Result
import ua.chnu.campustix.domain.auth.AuthRepository
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.posts.PostRepository
import ua.chnu.campustix.domain.posts.PostsPage
import ua.chnu.campustix.domain.saved.SavedPost
import ua.chnu.campustix.domain.saved.SavedPostRepository
import ua.chnu.campustix.domain.user.User
import ua.chnu.campustix.domain.user.UserRepository

// Fakes replace the real data layer in ViewModel tests: no network, no database, full control.

fun testPost(id: Int, title: String = "Post $id") = Post(
    id = id,
    title = title,
    body = "Body of $id",
    tags = listOf("campus"),
    likes = 10,
    dislikes = 1,
    views = 100,
    authorId = 5,
)

// Works like the Room repository: a Flow that emits after every change
class FakeSavedPostRepository : SavedPostRepository {
    private val saved = MutableStateFlow<List<SavedPost>>(emptyList())
    private var time = 0L

    override fun observeSavedPosts(): Flow<List<SavedPost>> =
        saved.map { list -> list.sortedByDescending { it.savedAt } }

    override suspend fun isSaved(postId: Int): Boolean = saved.value.any { it.post.id == postId }

    override suspend fun save(post: Post) {
        saved.update { it + SavedPost(post = post, note = null, savedAt = ++time) }
    }

    override suspend fun remove(postId: Int) {
        saved.update { list -> list.filterNot { it.post.id == postId } }
    }

    override suspend fun saveNote(postId: Int, text: String) {
        saved.update { list ->
            list.map { if (it.post.id == postId) it.copy(note = text.ifBlank { null }) else it }
        }
    }
}

class FakeUserRepository(
    private val result: Result<User> = Result.Success(User(id = 1, username = "emilys", fullName = "Emily Johnson")),
) : UserRepository {
    override suspend fun getCurrentUser(): Result<User> = result
}

// The feed is not collected in ViewModel tests, so the page is never asked for
class StubPostRepository : PostRepository {
    override suspend fun getPostsPage(limit: Int, skip: Int): Result<PostsPage> = Result.Failure(DataError.Unknown)
}

class StubAuthRepository(private val authorized: Boolean = true) : AuthRepository {
    var logoutCalls = 0
    override val sessionExpired: Flow<Unit> = emptyFlow()
    override suspend fun login(username: String, password: String): Result<Unit> = Result.Success(Unit)
    override suspend fun isAuthorized(): Boolean = authorized
    override suspend fun logout() {
        logoutCalls++
    }
}

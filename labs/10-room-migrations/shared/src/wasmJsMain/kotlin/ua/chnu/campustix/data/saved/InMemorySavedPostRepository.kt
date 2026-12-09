package ua.chnu.campustix.data.saved

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.saved.SavedPost
import ua.chnu.campustix.domain.saved.SavedPostRepository
import kotlin.time.Clock

// Web only. Room on wasmJs needs a separate Web Worker with the SQLite WASM build
// (androidx.sqlite:sqlite-web), which is outside this lab. In the browser the saved posts
// are kept in memory and disappear after the page is reloaded.
class InMemorySavedPostRepository : SavedPostRepository {

    private val saved = MutableStateFlow<Map<Int, SavedPost>>(emptyMap())

    override fun observeSavedPosts(): Flow<List<SavedPost>> =
        saved.map { map -> map.values.sortedByDescending { it.savedAt } }

    override suspend fun isSaved(postId: Int): Boolean = postId in saved.value

    override suspend fun save(post: Post) {
        val item = SavedPost(post = post, note = null, savedAt = Clock.System.now().toEpochMilliseconds())
        saved.update { it + (post.id to item) }
    }

    override suspend fun remove(postId: Int) {
        saved.update { it - postId }
    }

    override suspend fun saveNote(postId: Int, text: String) {
        saved.update { map ->
            val item = map[postId] ?: return@update map
            map + (postId to item.copy(note = text.ifBlank { null }))
        }
    }
}

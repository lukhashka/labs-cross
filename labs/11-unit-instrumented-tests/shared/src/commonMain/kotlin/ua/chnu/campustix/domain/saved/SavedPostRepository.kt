package ua.chnu.campustix.domain.saved

import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.domain.posts.Post

// Local storage of saved posts. The domain does not know that it is Room.
interface SavedPostRepository {
    // newest first; emits again after every change
    fun observeSavedPosts(): Flow<List<SavedPost>>
    suspend fun isSaved(postId: Int): Boolean
    suspend fun save(post: Post)
    suspend fun remove(postId: Int)
    // an empty text removes the note
    suspend fun saveNote(postId: Int, text: String)
}

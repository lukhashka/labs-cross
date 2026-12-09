package ua.chnu.campustix.domain.saved

import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.domain.posts.Post

class ObserveSavedPostsUseCase(
    private val savedPostRepository: SavedPostRepository,
) {
    operator fun invoke(): Flow<List<SavedPost>> = savedPostRepository.observeSavedPosts()
}

// The bookmark button: the first press saves the post, the second press removes it.
// The database decides what "saved" means, not the button state on the screen.
class ToggleSavedPostUseCase(
    private val savedPostRepository: SavedPostRepository,
) {
    // returns true if the post is saved after the call
    suspend operator fun invoke(post: Post): Boolean {
        return if (savedPostRepository.isSaved(post.id)) {
            savedPostRepository.remove(post.id)
            false
        } else {
            savedPostRepository.save(post)
            true
        }
    }
}

class SavePostNoteUseCase(
    private val savedPostRepository: SavedPostRepository,
) {
    suspend operator fun invoke(postId: Int, text: String) {
        savedPostRepository.saveNote(postId, text.trim())
    }
}

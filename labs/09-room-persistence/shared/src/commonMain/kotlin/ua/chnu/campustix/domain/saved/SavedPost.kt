package ua.chnu.campustix.domain.saved

import ua.chnu.campustix.domain.posts.Post

// A post the student saved for later, with an optional own note
data class SavedPost(
    val post: Post,
    val note: String?,
    val savedAt: Long,
)

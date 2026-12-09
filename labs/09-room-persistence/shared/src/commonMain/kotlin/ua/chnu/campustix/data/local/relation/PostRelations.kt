package ua.chnu.campustix.data.local.relation

import androidx.room3.Embedded
import androidx.room3.Relation
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity

// Relation classes are not tables: Room fills them with two queries
// (the posts, then their children by post_id), that is why the DAO methods need @Transaction.

// 1:1 - a post and its note (null if there is no note)
data class PostWithNote(
    @Embedded val post: PostEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val note: PostNoteEntity?,
)

// 1:N - a post and all its tags
data class PostWithTags(
    @Embedded val post: PostEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val tags: List<PostTagEntity>,
)

// Both relations at once: everything the "Saved" tab shows about one post
data class SavedPostDetails(
    @Embedded val post: PostEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val tags: List<PostTagEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val note: PostNoteEntity?,
)

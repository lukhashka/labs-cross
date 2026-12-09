package ua.chnu.campustix.data.local.relation

import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.local.entity.TagEntity

// Relation classes are not tables: Room fills them with extra queries
// (the posts, then their children), that is why the DAO methods need @Transaction.

// 1:1 - a post and its note (null if there is no note)
data class PostWithNote(
    @Embedded val post: PostEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val note: PostNoteEntity?,
)

// 1:N - a post and all its tags.
// v4: the tags are reached through the post_tags table (Junction):
// posts.id = post_tags.post_id, post_tags.tag_id = tags.id
data class PostWithTags(
    @Embedded val post: PostEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(PostTagEntity::class, parentColumns = ["post_id"], entityColumns = ["tag_id"]),
    )
    val tags: List<TagEntity>,
)

// Both relations at once: everything the "Saved" tab shows about one post
data class SavedPostDetails(
    @Embedded val post: PostEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(PostTagEntity::class, parentColumns = ["post_id"], entityColumns = ["tag_id"]),
    )
    val tags: List<TagEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["post_id"])
    val note: PostNoteEntity?,
)

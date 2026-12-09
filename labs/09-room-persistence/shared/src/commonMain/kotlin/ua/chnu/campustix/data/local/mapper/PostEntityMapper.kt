package ua.chnu.campustix.data.local.mapper

import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.local.relation.SavedPostDetails
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.saved.SavedPost

// Entities stay in the data layer: the UI and the domain only see Post / SavedPost

fun Post.toEntity(savedAt: Long): PostEntity = PostEntity(
    id = id,
    title = title,
    body = body,
    authorId = authorId,
    likes = likes,
    views = views,
    savedAt = savedAt,
)

fun Post.toTagEntities(): List<PostTagEntity> =
    tags.map { tag -> PostTagEntity(postId = id, name = tag) }

fun SavedPostDetails.toDomain(): SavedPost = SavedPost(
    post = Post(
        id = post.id,
        title = post.title,
        body = post.body,
        // keep the order in which the tags were saved
        tags = tags.sortedBy { it.id }.map { it.name },
        likes = post.likes,
        // version 1 of the database does not store dislikes
        dislikes = 0,
        views = post.views,
        authorId = post.authorId,
    ),
    note = note?.text,
    savedAt = post.savedAt,
)

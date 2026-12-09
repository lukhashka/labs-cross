package ua.chnu.campustix.data.local.mapper

import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.relation.SavedPostDetails
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.saved.SavedPost

// Entities stay in the data layer: the UI and the domain only see Post / SavedPost

fun Post.toEntity(savedAt: Long): PostEntity = PostEntity(
    id = id,
    title = title,
    content = body,
    authorId = authorId,
    likes = likes,
    dislikes = dislikes,
    views = views,
    savedAt = savedAt,
)

fun SavedPostDetails.toDomain(): SavedPost = SavedPost(
    post = Post(
        id = post.id,
        title = post.title,
        body = post.content,
        tags = tags.map { it.name },
        likes = post.likes,
        dislikes = post.dislikes,
        views = post.views,
        authorId = post.authorId,
    ),
    note = note?.text,
    savedAt = post.savedAt,
)

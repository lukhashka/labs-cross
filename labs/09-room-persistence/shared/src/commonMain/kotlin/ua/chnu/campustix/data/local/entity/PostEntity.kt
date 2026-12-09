package ua.chnu.campustix.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

// A saved post. The id comes from the API, so it is not auto-generated:
// the same post always has the same row, and the feed can check "is it saved?" by id.
// `dislikes` is left out on purpose: it is added by a migration in lab 10.
@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey
    val id: Int,

    val title: String,

    val body: String,

    @ColumnInfo(name = "author_id")
    val authorId: Int,

    val likes: Int,

    val views: Int,

    // when the post was saved: the "Saved" tab shows the newest first
    @ColumnInfo(name = "saved_at")
    val savedAt: Long,
)

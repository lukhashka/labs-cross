package ua.chnu.campustix.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

// A saved post. The id comes from the API, so it is not auto-generated:
// the same post always has the same row, and the feed can check "is it saved?" by id.
@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey
    val id: Int,

    val title: String,

    // v3: renamed from `body` (see Migration2To3)
    val content: String,

    @ColumnInfo(name = "author_id")
    val authorId: Int,

    val likes: Int,

    // v2: a new NOT NULL column. Old rows get the default value 0 during the migration,
    // that is why defaultValue is required (a nullable column would simply get NULL).
    @ColumnInfo(defaultValue = "0")
    val dislikes: Int = 0,

    val views: Int,

    // when the post was saved: the "Saved" tab shows the newest first
    @ColumnInfo(name = "saved_at")
    val savedAt: Long,
)

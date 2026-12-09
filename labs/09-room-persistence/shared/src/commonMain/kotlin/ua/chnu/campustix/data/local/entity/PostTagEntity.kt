package ua.chnu.campustix.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// One tag of a post: post 1 -> N tags.
// CASCADE: when the post is deleted (un-saved), its tags are deleted too.
@Entity(
    tableName = "post_tags",
    // always index a foreign key column, otherwise every delete scans the whole table
    indices = [Index(value = ["post_id"])],
    foreignKeys = [
        ForeignKey(
            entity = PostEntity::class,
            parentColumns = ["id"],
            childColumns = ["post_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PostTagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "post_id")
    val postId: Int,

    val name: String,
)

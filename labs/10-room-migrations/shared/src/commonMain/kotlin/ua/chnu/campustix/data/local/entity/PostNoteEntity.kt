package ua.chnu.campustix.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey

// The student's own note about a saved post: post 1 -> 0..1 note.
// The primary key is also the foreign key, so a post cannot have two notes.
@Entity(
    tableName = "post_notes",
    foreignKeys = [
        ForeignKey(
            entity = PostEntity::class,
            parentColumns = ["id"],
            childColumns = ["post_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PostNoteEntity(
    @PrimaryKey
    @ColumnInfo(name = "post_id")
    val postId: Int,

    val text: String,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

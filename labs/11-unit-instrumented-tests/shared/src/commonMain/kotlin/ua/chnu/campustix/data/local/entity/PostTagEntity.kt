package ua.chnu.campustix.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

// One tag of a post. v1-v3: (id, post_id, name).
// v4: the name moved to the `tags` table, here only the link (post_id, tag_id) stays.
// The ids of the rows and post_id did not change in the migration (see MIGRATION_3_4).
@Entity(
    tableName = "post_tags",
    // always index foreign key columns, otherwise every delete scans the whole table
    indices = [Index(value = ["post_id"]), Index(value = ["tag_id"])],
    foreignKeys = [
        // the post is deleted (un-saved) -> its links are deleted too
        ForeignKey(
            entity = PostEntity::class,
            parentColumns = ["id"],
            childColumns = ["post_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class PostTagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "post_id")
    val postId: Int,

    @ColumnInfo(name = "tag_id")
    val tagId: Long,
)

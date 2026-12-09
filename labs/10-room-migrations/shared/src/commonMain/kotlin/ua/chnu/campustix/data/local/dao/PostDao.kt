package ua.chnu.campustix.data.local.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.local.entity.TagEntity
import ua.chnu.campustix.data.local.relation.PostWithNote
import ua.chnu.campustix.data.local.relation.PostWithTags
import ua.chnu.campustix.data.local.relation.SavedPostDetails

// Room 3: every DAO function is `suspend` or returns a Flow - no blocking calls.
// A Flow query emits again every time one of its tables changes.
@Dao
interface PostDao {

    @Insert
    suspend fun insert(post: PostEntity)

    // IGNORE: the tag already exists (another saved post has it) -> keep the old row
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Query("SELECT id FROM tags WHERE name = :name")
    suspend fun getTagId(name: String): Long

    @Insert
    suspend fun insertPostTag(link: PostTagEntity)

    // The post, its tags and the links are written together: either all or nothing
    @Transaction
    suspend fun insertWithTags(post: PostEntity, tagNames: List<String>) {
        insert(post)
        for (name in tagNames) {
            insertTag(TagEntity(name = name))
            insertPostTag(PostTagEntity(postId = post.id, tagId = getTagId(name)))
        }
    }

    @Delete
    suspend fun delete(post: PostEntity): Int

    // CASCADE removes the tags and the note of this post as well
    @Query("DELETE FROM posts WHERE id = :id")
    suspend fun deleteById(id: Int): Int

    @Query("SELECT EXISTS(SELECT 1 FROM posts WHERE id = :id)")
    suspend fun exists(id: Int): Boolean

    @Query("SELECT * FROM posts ORDER BY saved_at DESC")
    fun observeAll(): Flow<List<PostEntity>>

    // 1:1
    @Transaction
    @Query("SELECT * FROM posts ORDER BY saved_at DESC")
    fun observePostsWithNote(): Flow<List<PostWithNote>>

    // 1:N
    @Transaction
    @Query("SELECT * FROM posts ORDER BY saved_at DESC")
    fun observePostsWithTags(): Flow<List<PostWithTags>>

    // both relations - used by the "Saved" tab
    @Transaction
    @Query("SELECT * FROM posts ORDER BY saved_at DESC")
    fun observeSavedPosts(): Flow<List<SavedPostDetails>>
}

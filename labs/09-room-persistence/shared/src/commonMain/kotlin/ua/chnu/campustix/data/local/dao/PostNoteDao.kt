package ua.chnu.campustix.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.data.local.entity.PostNoteEntity

@Dao
interface PostNoteDao {

    @Insert
    suspend fun insert(note: PostNoteEntity)

    @Update
    suspend fun update(note: PostNoteEntity): Int

    // insert the note, or update it if the post already has one
    @Upsert
    suspend fun upsert(note: PostNoteEntity)

    @Query("DELETE FROM post_notes WHERE post_id = :postId")
    suspend fun deleteById(postId: Int): Int

    @Query("SELECT * FROM post_notes WHERE post_id = :postId")
    suspend fun getByPostId(postId: Int): PostNoteEntity?

    @Query("SELECT * FROM post_notes ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<PostNoteEntity>>
}

package ua.chnu.campustix.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.data.local.entity.PostTagEntity

@Dao
interface PostTagDao {

    @Insert
    suspend fun insert(tag: PostTagEntity): Long

    @Update
    suspend fun update(tag: PostTagEntity): Int

    @Query("DELETE FROM post_tags WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM post_tags ORDER BY name")
    fun observeAll(): Flow<List<PostTagEntity>>

    @Query("SELECT * FROM post_tags WHERE post_id = :postId ORDER BY id")
    fun observeByPost(postId: Int): Flow<List<PostTagEntity>>
}

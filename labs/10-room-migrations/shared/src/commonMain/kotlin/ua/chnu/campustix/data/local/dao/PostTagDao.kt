package ua.chnu.campustix.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.local.entity.TagEntity

@Dao
interface PostTagDao {

    // links post <-> tag
    @Insert
    suspend fun insert(link: PostTagEntity): Long

    @Update
    suspend fun update(link: PostTagEntity): Int

    @Query("DELETE FROM post_tags WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT * FROM post_tags ORDER BY id")
    fun observeAll(): Flow<List<PostTagEntity>>

    // every tag name once (the tags table, v4)
    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>
}

package ua.chnu.campustix.data.saved

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ua.chnu.campustix.data.local.dao.PostDao
import ua.chnu.campustix.data.local.dao.PostNoteDao
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.mapper.toDomain
import ua.chnu.campustix.data.local.mapper.toEntity
import ua.chnu.campustix.data.local.mapper.toTagEntities
import ua.chnu.campustix.domain.posts.Post
import ua.chnu.campustix.domain.saved.SavedPost
import ua.chnu.campustix.domain.saved.SavedPostRepository
import kotlin.time.Clock

class RoomSavedPostRepository(
    private val postDao: PostDao,
    private val postNoteDao: PostNoteDao,
    // a function instead of Clock.System, so tests can pass a fixed time
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : SavedPostRepository {

    override fun observeSavedPosts(): Flow<List<SavedPost>> =
        postDao.observeSavedPosts().map { list -> list.map { it.toDomain() } }

    override suspend fun isSaved(postId: Int): Boolean = postDao.exists(postId)

    override suspend fun save(post: Post) {
        postDao.insertWithTags(post.toEntity(savedAt = now()), post.toTagEntities())
    }

    override suspend fun remove(postId: Int) {
        postDao.deleteById(postId)
    }

    override suspend fun saveNote(postId: Int, text: String) {
        if (text.isBlank()) {
            postNoteDao.deleteById(postId)
        } else {
            postNoteDao.upsert(PostNoteEntity(postId = postId, text = text, updatedAt = now()))
        }
    }
}

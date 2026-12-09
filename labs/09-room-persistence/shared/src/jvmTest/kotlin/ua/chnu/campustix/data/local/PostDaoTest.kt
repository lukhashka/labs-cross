package ua.chnu.campustix.data.local

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.saved.RoomSavedPostRepository
import ua.chnu.campustix.domain.posts.Post
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Runs on the desktop JVM with an in-memory database: fast, no file, no device
class PostDaoTest {
    private lateinit var db: CampusTixDatabase

    @BeforeTest
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder<CampusTixDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() = db.close()

    private fun post(id: Int, savedAt: Long = 0) =
        PostEntity(id = id, title = "Post $id", body = "Body", authorId = 7, likes = 1, views = 2, savedAt = savedAt)

    @Test
    fun oneToMany_postWithTags() = runTest {
        val dao = db.postDao()
        dao.insertWithTags(post(1), listOf(PostTagEntity(postId = 1, name = "history"), PostTagEntity(postId = 1, name = "crime")))
        dao.insertWithTags(post(2), emptyList())

        val result = dao.observePostsWithTags().first().associateBy { it.post.id }
        assertEquals(listOf("history", "crime"), result.getValue(1).tags.map { it.name })
        assertEquals(emptyList(), result.getValue(2).tags)
    }

    @Test
    fun oneToOne_postWithNote() = runTest {
        db.postDao().insert(post(1))
        db.postDao().insert(post(2))
        db.postNoteDao().upsert(PostNoteEntity(postId = 1, text = "Read before the exam", updatedAt = 5))

        val result = db.postDao().observePostsWithNote().first().associateBy { it.post.id }
        assertEquals("Read before the exam", result.getValue(1).note?.text)
        assertNull(result.getValue(2).note)
    }

    @Test
    fun deletingPost_cascadesToTagsAndNote() = runTest {
        db.postDao().insertWithTags(post(1), listOf(PostTagEntity(postId = 1, name = "love")))
        db.postNoteDao().upsert(PostNoteEntity(postId = 1, text = "note", updatedAt = 0))

        db.postDao().deleteById(1)

        assertTrue(db.postTagDao().observeAll().first().isEmpty())
        assertNull(db.postNoteDao().getByPostId(1))
    }

    @Test
    fun repository_savesRemovesAndKeepsNewestFirst() = runTest {
        var time = 100L
        val repository = RoomSavedPostRepository(db.postDao(), db.postNoteDao(), now = { time++ })
        val first = Post(1, "First", "b", listOf("a", "b"), likes = 3, dislikes = 1, views = 9, authorId = 4)
        val second = first.copy(id = 2, title = "Second")

        repository.save(first)
        repository.save(second)
        repository.saveNote(1, "my note")

        val saved = repository.observeSavedPosts().first()
        assertEquals(listOf(2, 1), saved.map { it.post.id })
        assertEquals(listOf("a", "b"), saved.last().post.tags)
        assertEquals("my note", saved.last().note)

        repository.remove(1)
        assertFalse(repository.isSaved(1))
        assertTrue(repository.isSaved(2))
    }
}

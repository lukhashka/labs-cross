package ua.chnu.campustix.data.local

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.saved.RoomSavedPostRepository
import ua.chnu.campustix.domain.posts.Post
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Instrumented tests: they run inside the app process on an emulator or a real phone,
// with the real Android Context and the same SQLite driver the app uses.
class CampusTixDatabaseInstrumentedTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var db: CampusTixDatabase
    private lateinit var repository: RoomSavedPostRepository
    private var time = 1000L

    @BeforeTest
    fun setUp() {
        // in memory: every test starts with an empty database, nothing is left on the device
        db = Room.inMemoryDatabaseBuilder<CampusTixDatabase>(context)
            .setDriver(BundledSQLiteDriver())
            .build()
        repository = RoomSavedPostRepository(db.postDao(), db.postNoteDao(), now = { time++ })
    }

    @AfterTest
    fun tearDown() = db.close()

    private fun post(id: Int, tags: List<String>) = Post(
        id = id,
        title = "Post $id",
        body = "Body $id",
        tags = tags,
        likes = id * 10,
        dislikes = id,
        views = id * 100,
        authorId = 5,
    )

    @Test
    fun savedPostIsReadBackWithTagsAndNote() = runTest {
        repository.save(post(1, listOf("study", "campus")))
        repository.saveNote(1, "Before the session")

        val saved = repository.observeSavedPosts().first().single()

        assertEquals(post(1, listOf("study", "campus")).copy(tags = saved.post.tags), saved.post)
        assertEquals(setOf("study", "campus"), saved.post.tags.toSet())
        assertEquals("Before the session", saved.note)
        assertEquals(1000L, saved.savedAt)
    }

    @Test
    fun sameTagIsStoredOnceForManyPosts() = runTest {
        repository.save(post(1, listOf("campus", "study")))
        repository.save(post(2, listOf("campus")))

        val tags = db.postTagDao().observeTags().first().map { it.name }
        val links = db.postTagDao().observeAll().first()

        assertEquals(listOf("campus", "study"), tags)
        assertEquals(3, links.size)
    }

    @Test
    fun removingPostCascadesToLinksAndNote() = runTest {
        repository.save(post(1, listOf("campus")))
        repository.saveNote(1, "note")

        repository.remove(1)

        assertFalse(repository.isSaved(1))
        assertTrue(db.postTagDao().observeAll().first().isEmpty())
        assertNull(db.postNoteDao().getByPostId(1))
        // the tag itself stays: another post may use it later
        assertEquals(listOf("campus"), db.postTagDao().observeTags().first().map { it.name })
    }

    @Test
    fun noteUpsertReplacesAndBlankNoteDeletes() = runTest {
        repository.save(post(1, emptyList()))

        repository.saveNote(1, "first")
        repository.saveNote(1, "second")
        assertEquals("second", db.postNoteDao().getByPostId(1)?.text)
        assertEquals(1, db.postNoteDao().observeAll().first().size)

        repository.saveNote(1, "")
        assertNull(db.postNoteDao().getByPostId(1))
    }

    @Test
    fun foreignKeyRejectsNoteForUnknownPost() = runTest {
        // Room turns on PRAGMA foreign_keys, so a note cannot point to a post that does not exist
        assertFails {
            db.postNoteDao().insert(PostNoteEntity(postId = 99, text = "orphan", updatedAt = 0))
        }
    }

    @Test
    fun primaryKeyDoesNotAllowSavingTheSamePostTwice() = runTest {
        val entity = PostEntity(1, "t", "c", authorId = 1, likes = 0, dislikes = 0, views = 0, savedAt = 0)
        db.postDao().insert(entity)

        assertFails { db.postDao().insert(entity) }
        assertEquals(1, db.postDao().observeAll().first().size)
    }

    @Test
    fun flowEmitsNewListAfterEveryChange() = runTest {
        val dao = db.postDao()
        assertTrue(dao.observeSavedPosts().first().isEmpty())

        repository.save(post(1, emptyList()))
        repository.save(post(2, emptyList()))
        assertEquals(listOf(2, 1), dao.observeSavedPosts().first().map { it.post.id })

        repository.remove(2)
        assertEquals(listOf(1), dao.observeSavedPosts().first().map { it.post.id })
    }

    // A database file of version 1 (as lab 09 wrote it) is opened on the device exactly
    // like the app opens it: getRoomDatabase() runs 1 -> 2 -> 3 (auto) and 3 -> 4 (MIGRATION_3_4).
    @Test
    fun version1FileIsMigratedTo4OnDevice() = runTest {
        val name = "instrumented-migration-test.db"
        context.deleteDatabase(name)
        val path = context.getDatabasePath(name).absolutePath

        // SQL copied from shared/schemas/.../1.json
        BundledSQLiteDriver().open(path).apply {
            execSQL("CREATE TABLE IF NOT EXISTS `posts` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `author_id` INTEGER NOT NULL, `likes` INTEGER NOT NULL, `views` INTEGER NOT NULL, `saved_at` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            execSQL("CREATE TABLE IF NOT EXISTS `post_tags` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `post_id` INTEGER NOT NULL, `name` TEXT NOT NULL, FOREIGN KEY(`post_id`) REFERENCES `posts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
            execSQL("CREATE INDEX IF NOT EXISTS `index_post_tags_post_id` ON `post_tags` (`post_id`)")
            execSQL("CREATE TABLE IF NOT EXISTS `post_notes` (`post_id` INTEGER NOT NULL, `text` TEXT NOT NULL, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`post_id`), FOREIGN KEY(`post_id`) REFERENCES `posts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
            execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$VERSION_1_HASH')")
            execSQL("PRAGMA user_version = 1")
            execSQL("INSERT INTO posts VALUES (1, 'Exam tips', 'Sleep well', 7, 10, 100, 1000)")
            execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (11, 1, 'study'), (12, 1, 'campus')")
            execSQL("INSERT INTO post_notes VALUES (1, 'Before the session', 1500)")
            close()
        }

        val migrated = getRoomDatabase(Room.databaseBuilder<CampusTixDatabase>(context, path))
        val saved = migrated.postDao().observeSavedPosts().first().single()
        val links = migrated.postTagDao().observeAll().first()
        migrated.close()
        context.deleteDatabase(name)

        assertEquals("Sleep well", saved.post.content)
        assertEquals(0, saved.post.dislikes)
        assertEquals(setOf("study", "campus"), saved.tags.map { it.name }.toSet())
        assertEquals("Before the session", saved.note?.text)
        // the ids of the link rows did not change
        assertEquals(listOf(11L, 12L), links.map { it.id })
    }

    private companion object {
        // "identityHash" from schemas/.../1.json
        const val VERSION_1_HASH = "46dc4b51451420b94d2f96f425c85910"
    }
}

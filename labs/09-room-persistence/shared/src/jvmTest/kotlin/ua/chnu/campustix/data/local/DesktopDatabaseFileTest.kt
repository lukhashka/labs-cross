package ua.chnu.campustix.data.local

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.campustix.data.saved.RoomSavedPostRepository
import ua.chnu.campustix.domain.posts.Post
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Opens the database exactly like the desktop app does (a file in ~/.campustix),
// closes it and opens it again - the same as restarting the app.
// user.home points to a temp folder, so the real app data is not touched.
class DesktopDatabaseFileTest {
    private lateinit var oldHome: String
    private lateinit var tempHome: File

    @BeforeTest
    fun setUp() {
        oldHome = System.getProperty("user.home")
        tempHome = Files.createTempDirectory("campustix-home").toFile()
        System.setProperty("user.home", tempHome.absolutePath)
    }

    @AfterTest
    fun tearDown() {
        System.setProperty("user.home", oldHome)
        tempHome.deleteRecursively()
    }

    @Test
    fun savedPostsSurviveRestart() = runTest {
        val post = Post(5, "Saved on desktop", "body", listOf("campus"), likes = 1, dislikes = 0, views = 2, authorId = 3)

        val first = getRoomDatabase(getDatabaseBuilder())
        RoomSavedPostRepository(first.postDao(), first.postNoteDao()).apply {
            save(post)
            saveNote(post.id, "remember")
        }
        first.close()

        assertTrue(File(tempHome, ".campustix/$DATABASE_FILE_NAME").exists())

        val second = getRoomDatabase(getDatabaseBuilder())
        val saved = RoomSavedPostRepository(second.postDao(), second.postNoteDao()).observeSavedPosts().first()
        second.close()

        assertEquals(listOf("Saved on desktop"), saved.map { it.post.title })
        assertEquals(listOf("campus"), saved.single().post.tags)
        assertEquals("remember", saved.single().note)
    }
}

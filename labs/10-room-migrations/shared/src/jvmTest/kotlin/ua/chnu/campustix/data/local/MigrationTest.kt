package ua.chnu.campustix.data.local

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// MigrationTestHelper creates a database of an OLD version from schemas/<N>.json,
// runs the migrations and then checks that the result matches the schema of the new version.
// The rows are inserted with plain SQL: the entity classes already describe the newest version.
class MigrationTest {
    private val databasePath = Files.createTempDirectory("migration-test").resolve("test.db")

    private val helper = MigrationTestHelper(
        schemaDirectoryPath = java.nio.file.Path.of("schemas"),
        databasePath = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = CampusTixDatabase::class,
        databaseFactory = { CampusTixDatabaseConstructor.initialize() },
    )

    // the same data in every test: post 1 with two tags and a note, post 2 with one tag
    private fun SQLiteConnection.insertVersion1Data() {
        execSQL("INSERT INTO posts (id, title, body, author_id, likes, views, saved_at) VALUES (1, 'Exam tips', 'Sleep well', 7, 10, 100, 1000)")
        execSQL("INSERT INTO posts (id, title, body, author_id, likes, views, saved_at) VALUES (2, 'Hackathon', 'Who is in?', 8, 20, 200, 2000)")
        execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (11, 1, 'study')")
        execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (12, 1, 'campus')")
        execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (13, 2, 'campus')")
        execSQL("INSERT INTO post_notes (post_id, text, updated_at) VALUES (1, 'Before the session', 1500)")
    }

    @Test
    fun migrate1To2_oldRowsGetDefaultDislikes() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Data()
            close()
        }

        val connection = helper.runMigrationsAndValidate(2)

        connection.querySingleRow("SELECT dislikes, likes, body FROM posts WHERE id = 1") {
            assertEquals(0, getLong(0))
            assertEquals(10, getLong(1))
            assertEquals("Sleep well", getText(2))
        }
        connection.close()
    }

    @Test
    fun migrate2To3_dataIsKeptInRenamedColumn() = runTest {
        helper.createDatabase(2).apply {
            insertVersion1Data()
            execSQL("UPDATE posts SET dislikes = 3 WHERE id = 1")
            close()
        }

        val connection = helper.runMigrationsAndValidate(3)

        connection.querySingleRow("SELECT content, dislikes FROM posts WHERE id = 1") {
            assertEquals("Sleep well", getText(0))
            assertEquals(3, getLong(1))
        }
        // `posts` was recreated by the migration - the children must survive
        connection.querySingleRow("SELECT COUNT(*) FROM post_tags") { assertEquals(3, getLong(0)) }
        connection.querySingleRow("SELECT text FROM post_notes WHERE post_id = 1") {
            assertEquals("Before the session", getText(0))
        }
        connection.close()
    }

    @Test
    fun migrate3To4_tagsMovedToSeparateTable() = runTest {
        helper.createDatabase(3).apply {
            execSQL("INSERT INTO posts (id, title, content, author_id, likes, dislikes, views, saved_at) VALUES (1, 'Exam tips', 'Sleep well', 7, 10, 1, 100, 1000)")
            execSQL("INSERT INTO posts (id, title, content, author_id, likes, dislikes, views, saved_at) VALUES (2, 'Hackathon', 'Who is in?', 8, 20, 2, 200, 2000)")
            execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (11, 1, 'study')")
            execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (12, 1, 'campus')")
            execSQL("INSERT INTO post_tags (id, post_id, name) VALUES (13, 2, 'campus')")
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        // every name once
        connection.querySingleRow("SELECT COUNT(*), COUNT(DISTINCT name) FROM tags") {
            assertEquals(2, getLong(0))
            assertEquals(2, getLong(1))
        }
        // the row ids and post_id did not change, the name is now reached through tag_id
        val rows = connection.queryRows(
            "SELECT pt.id, pt.post_id, t.name FROM post_tags pt JOIN tags t ON t.id = pt.tag_id ORDER BY pt.id"
        ) { "${getLong(0)}:${getLong(1)}:${getText(2)}" }
        assertEquals(listOf("11:1:study", "12:1:campus", "13:2:campus"), rows)
        connection.close()
    }

    // End-to-end: a version 1 database with data goes through the whole chain 1 -> 2 -> 3 -> 4
    @Test
    fun migrateAll_from1To4() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Data()
            close()
        }

        val connection = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        connection.querySingleRow("SELECT title, content, dislikes, saved_at FROM posts WHERE id = 1") {
            assertEquals("Exam tips", getText(0))
            assertEquals("Sleep well", getText(1))
            assertEquals(0, getLong(2))
            assertEquals(1000, getLong(3))
        }
        val tags = connection.queryRows(
            "SELECT t.name FROM post_tags pt JOIN tags t ON t.id = pt.tag_id WHERE pt.post_id = 1 ORDER BY pt.id"
        ) { getText(0) }
        assertEquals(listOf("study", "campus"), tags)
        connection.querySingleRow("SELECT text FROM post_notes WHERE post_id = 1") {
            assertEquals("Before the session", getText(0))
        }
        connection.close()
    }

    // Opens an old file exactly like the app does. Fails if MIGRATION_3_4 is not added in getRoomDatabase():
    // "A migration from 3 to 4 was required but not found"
    @Test
    fun appConfiguration_opensVersion1Database() = runTest {
        helper.createDatabase(1).apply {
            insertVersion1Data()
            close()
        }

        val db = getRoomDatabase(Room.databaseBuilder<CampusTixDatabase>(name = databasePath.toString()))
        val saved = db.postDao().observeSavedPosts().first()
        db.close()

        assertEquals(listOf(2, 1), saved.map { it.post.id })
        val examTips = saved.first { it.post.id == 1 }
        assertEquals("Sleep well", examTips.post.content)
        assertEquals(setOf("study", "campus"), examTips.tags.map { it.name }.toSet())
        assertEquals("Before the session", examTips.note?.text)
        assertTrue(saved.first { it.post.id == 2 }.tags.single().name == "campus")
    }
}

internal suspend fun SQLiteConnection.querySingleRow(sql: String, block: SQLiteStatement.() -> Unit) {
    prepare(sql).use { statement ->
        assertTrue(statement.step(), "no rows for: $sql")
        statement.block()
    }
}

internal suspend fun <T> SQLiteConnection.queryRows(sql: String, read: SQLiteStatement.() -> T): List<T> {
    val result = mutableListOf<T>()
    prepare(sql).use { statement ->
        while (statement.step()) {
            result += statement.read()
        }
    }
    return result
}

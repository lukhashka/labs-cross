package ua.chnu.campustix.data.local

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import ua.chnu.campustix.data.local.dao.PostDao
import ua.chnu.campustix.data.local.dao.PostNoteDao
import ua.chnu.campustix.data.local.dao.PostTagDao
import ua.chnu.campustix.data.local.entity.PostEntity
import ua.chnu.campustix.data.local.entity.PostNoteEntity
import ua.chnu.campustix.data.local.entity.PostTagEntity
import ua.chnu.campustix.data.local.entity.TagEntity

const val DATABASE_FILE_NAME = "campustix.db"

@Database(
    entities = [PostEntity::class, PostTagEntity::class, PostNoteEntity::class, TagEntity::class],
    version = 4,
    exportSchema = true,
    // auto migrations: Room compares two schema files (N.json and N+1.json) and writes the SQL itself
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3, spec = Migration2To3::class),
        // 3 -> 4 is a manual migration: MIGRATION_3_4, registered in getRoomDatabase()
    ],
)
@ConstructedBy(CampusTixDatabaseConstructor::class)
abstract class CampusTixDatabase : RoomDatabase() {
    abstract fun postDao(): PostDao
    abstract fun postTagDao(): PostTagDao
    abstract fun postNoteDao(): PostNoteDao
}

// Room's compiler (KSP) generates the `actual` object for every platform
@Suppress("KotlinNoActualForExpect")
expect object CampusTixDatabaseConstructor : RoomDatabaseConstructor<CampusTixDatabase> {
    override fun initialize(): CampusTixDatabase
}

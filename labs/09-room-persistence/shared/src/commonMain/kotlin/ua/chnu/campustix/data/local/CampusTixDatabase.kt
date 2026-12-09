package ua.chnu.campustix.data.local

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

const val DATABASE_FILE_NAME = "campustix.db"

@Database(
    entities = [PostEntity::class, PostTagEntity::class, PostNoteEntity::class],
    version = 1,
    exportSchema = true,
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

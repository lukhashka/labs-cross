package ua.chnu.campustix.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import java.io.File

// ~/.campustix/campustix.db - the same folder where KSafe keeps the tokens on desktop
fun getDatabaseBuilder(): RoomDatabase.Builder<CampusTixDatabase> {
    val dir = File(System.getProperty("user.home"), ".campustix").apply { mkdirs() }
    val dbFile = File(dir, DATABASE_FILE_NAME)
    return Room.databaseBuilder<CampusTixDatabase>(name = dbFile.absolutePath)
}

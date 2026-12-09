package ua.chnu.campustix.data.local

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase

// /data/data/ua.chnu.campustix/databases/campustix.db (removed together with the app)
fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<CampusTixDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath(DATABASE_FILE_NAME)
    return Room.databaseBuilder<CampusTixDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}

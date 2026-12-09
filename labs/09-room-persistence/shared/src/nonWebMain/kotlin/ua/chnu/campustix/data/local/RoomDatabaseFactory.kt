package ua.chnu.campustix.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

// The same setup for Android and Desktop; only the builder (where the file lives) is per platform.
// BundledSQLiteDriver = SQLite compiled into the app, so the SQLite version is the same everywhere.
fun getRoomDatabase(builder: RoomDatabase.Builder<CampusTixDatabase>): CampusTixDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

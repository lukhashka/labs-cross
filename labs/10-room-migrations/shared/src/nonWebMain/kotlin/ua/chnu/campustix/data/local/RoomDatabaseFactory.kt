package ua.chnu.campustix.data.local

import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

// The same setup for Android and Desktop; only the builder (where the file lives) is per platform.
// BundledSQLiteDriver = SQLite compiled into the app, so the SQLite version is the same everywhere.
fun getRoomDatabase(builder: RoomDatabase.Builder<CampusTixDatabase>): CampusTixDatabase =
    builder
        // manual migrations must be registered; auto migrations (1->2, 2->3) are found by Room itself
        .addMigrations(MIGRATION_3_4)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

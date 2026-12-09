package ua.chnu.campustix.di

import org.koin.dsl.module
import ua.chnu.campustix.data.local.CampusTixDatabase
import ua.chnu.campustix.data.local.getRoomDatabase
import ua.chnu.campustix.data.saved.RoomSavedPostRepository
import ua.chnu.campustix.domain.saved.SavedPostRepository

// Android and Desktop: saved posts live in Room.
// The platform module gives only RoomDatabase.Builder (the file location).
val databaseModule = module {
    // single: one database object for the whole app (each one keeps its own connections)
    single<CampusTixDatabase> { getRoomDatabase(get()) }
    single { get<CampusTixDatabase>().postDao() }
    single { get<CampusTixDatabase>().postTagDao() }
    single { get<CampusTixDatabase>().postNoteDao() }
    single<SavedPostRepository> { RoomSavedPostRepository(get(), get()) }
}

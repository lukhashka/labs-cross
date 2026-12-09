package ua.chnu.campustix.di

import eu.anifantakis.lib.ksafe.KSafe
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js
import org.koin.dsl.module
import ua.chnu.campustix.data.saved.InMemorySavedPostRepository
import ua.chnu.campustix.domain.saved.SavedPostRepository

actual val platformModule = module {
    single { KSafe() }
    single<HttpClientEngine> { Js.create() }
    // no Room on Web: see InMemorySavedPostRepository
    single<SavedPostRepository> { InMemorySavedPostRepository() }
}

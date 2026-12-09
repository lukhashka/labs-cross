package ua.chnu.campustix.di

import eu.anifantakis.lib.ksafe.KSafe
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.android.Android
import org.koin.android.ext.koin.androidApplication
import org.koin.dsl.module
import ua.chnu.campustix.data.local.getDatabaseBuilder

actual val platformModule = module {
    includes(databaseModule)
    single { KSafe(androidApplication()) }
    single<HttpClientEngine> { Android.create() }
    single { getDatabaseBuilder(androidApplication()) }
}

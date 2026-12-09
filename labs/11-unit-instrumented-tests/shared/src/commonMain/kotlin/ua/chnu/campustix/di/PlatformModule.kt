package ua.chnu.campustix.di

import org.koin.core.module.Module

// KSafe, the Ktor engine and the saved posts storage (Room / in memory) differ on every platform.
expect val platformModule: Module

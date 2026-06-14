package com.prytuladanyl.bookfinder.di

import com.prytuladanyl.bookfinder.core.network.AndroidConnectivityMonitor
import com.prytuladanyl.bookfinder.core.network.ConnectivityMonitor
import com.prytuladanyl.bookfinder.data.local.BookFileStorage
import com.prytuladanyl.bookfinder.data.local.RecentSearchDataSource
import com.prytuladanyl.bookfinder.data.local.RecentSearchStore
import com.prytuladanyl.bookfinder.data.local.SavedBookStorage
import com.prytuladanyl.bookfinder.data.network.NetworkModule
import com.prytuladanyl.bookfinder.data.repository.BookRepository
import com.prytuladanyl.bookfinder.data.repository.BookRepositoryImpl
import com.prytuladanyl.bookfinder.ui.details.BookDetailsViewModel
import com.prytuladanyl.bookfinder.ui.search.SearchViewModel
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.io.File

val appModule = module {
    single { Dispatchers.IO }
    single { NetworkModule.moshi() }
    single { NetworkModule.okHttpClient() }
    single { NetworkModule.gutendexApi(client = get(), moshi = get()) }
    single<ConnectivityMonitor> { AndroidConnectivityMonitor(androidContext()) }
    single<RecentSearchDataSource> { RecentSearchStore(androidContext(), get()) }
    single { File(androidContext().filesDir, "saved_books") }
    single { SavedBookStorage(rootDir = get(), moshi = get()) }
    single { BookFileStorage(rootDir = get(), client = get(), ioDispatcher = get()) }
    single<BookRepository> {
        BookRepositoryImpl(
            api = get(),
            recentSearchStore = get(),
            savedBookStorage = get(),
            bookFileStorage = get(),
            ioDispatcher = get(),
        )
    }
    viewModel { SearchViewModel(repository = get(), connectivityMonitor = get()) }
    viewModel { BookDetailsViewModel(repository = get()) }
}

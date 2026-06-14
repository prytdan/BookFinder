package com.prytuladanyl.bookfinder

import android.app.Application
import com.prytuladanyl.bookfinder.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class BookFinderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@BookFinderApplication)
            modules(appModule)
        }
    }
}

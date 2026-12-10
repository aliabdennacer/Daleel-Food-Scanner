package com.daleel.scanner

import android.app.Application
import com.daleel.scanner.data.HistoryStore
import com.daleel.scanner.data.LocalProductStore
import com.daleel.scanner.data.ProductRepository

/** Holds the app's single instances. Small app, so no dependency-injection library. */
class DaleelApp : Application() {
    lateinit var repository: ProductRepository
        private set
    lateinit var history: HistoryStore
        private set
    lateinit var localProducts: LocalProductStore
        private set

    override fun onCreate() {
        super.onCreate()
        repository = ProductRepository()
        history = HistoryStore(this)
        localProducts = LocalProductStore(this)
    }
}

package com.daleel.scanner

import android.app.Application
import com.daleel.scanner.data.GeminiClient
import com.daleel.scanner.data.HistoryStore
import com.daleel.scanner.data.LocalProductStore
import com.daleel.scanner.data.ProductRepository
import com.daleel.scanner.data.SettingsStore

/** Holds the app's single instances. Small app, so no dependency-injection library. */
class DaleelApp : Application() {
    lateinit var repository: ProductRepository
        private set
    lateinit var history: HistoryStore
        private set
    lateinit var localProducts: LocalProductStore
        private set
    lateinit var settings: SettingsStore
        private set
    val gemini = GeminiClient()

    override fun onCreate() {
        super.onCreate()
        repository = ProductRepository()
        history = HistoryStore(this)
        localProducts = LocalProductStore(this)
        settings = SettingsStore(this)
    }
}

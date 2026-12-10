package com.daleel.scanner.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User settings kept privately on the phone. The Gemini key never leaves the device except to call Google. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("daleel_settings", Context.MODE_PRIVATE)
    private val _geminiKey = MutableStateFlow(prefs.getString(KEY_GEMINI, "").orEmpty())
    val geminiKey: StateFlow<String> = _geminiKey.asStateFlow()

    fun setGeminiKey(key: String) {
        val clean = key.trim()
        prefs.edit().putString(KEY_GEMINI, clean).apply()
        _geminiKey.value = clean
    }

    private companion object {
        const val KEY_GEMINI = "gemini_api_key"
    }
}

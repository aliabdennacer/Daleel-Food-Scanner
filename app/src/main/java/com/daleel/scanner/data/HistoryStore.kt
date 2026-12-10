package com.daleel.scanner.data

import android.content.Context
import com.daleel.scanner.domain.ProductKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class HistoryEntry(
    val barcode: String,
    val kind: ProductKind,
    val name: String?,
    val brand: String?,
    val score: Int?,
    val imageUrl: String?,
    val timestamp: Long,
)

/** Keeps the most recent scans on the device. Small enough that SharedPreferences + JSON is fine. */
class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("daleel_history", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val _entries = MutableStateFlow(load())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    fun add(entry: HistoryEntry) {
        val updated = (listOf(entry) + _entries.value.filterNot { it.barcode == entry.barcode }).take(MAX)
        _entries.value = updated
        prefs.edit().putString(KEY, json.encodeToString(updated)).apply()
    }

    private fun load(): List<HistoryEntry> = try {
        prefs.getString(KEY, null)?.let { json.decodeFromString<List<HistoryEntry>>(it) } ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    private companion object {
        const val KEY = "entries"
        const val MAX = 200
    }
}

package com.pokerassistant.data

import android.content.Context
import com.pokerassistant.domain.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SavedSetup(val names: List<String>, val settings: Settings)

/** Remembers the new-game form (names and settings) when the app is closed. */
class SetupStore(context: Context) {
    private val prefs = context.getSharedPreferences("setup", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    /** Null when nothing was saved or it cannot be read. */
    fun load(): SavedSetup? = try {
        prefs.getString("setup", null)?.let { json.decodeFromString<SavedSetup>(it) }
    } catch (_: IllegalArgumentException) { // includes SerializationException
        null
    }

    fun save(setup: SavedSetup) = prefs.edit().putString("setup", json.encodeToString(setup)).apply()
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nocturnePrefs: DataStore<Preferences> by preferencesDataStore(name = "nocturne_prefs")

enum class RepeatModePreference {
    OFF, ALL, ONE
}

data class UserPlaybackPrefs(
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModePreference = RepeatModePreference.OFF,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val lastTrackId: Long = -1L,
    val lastPositionMs: Long = 0L,
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT = intPreferencesKey("repeat_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val LAST_TRACK_ID = longPreferencesKey("last_track_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val prefsFlow: Flow<UserPlaybackPrefs> = context.nocturnePrefs.data.map { prefs ->
        val repeatIdx = prefs[Keys.REPEAT] ?: 0
        val repeat = RepeatModePreference.entries.getOrElse(repeatIdx) { RepeatModePreference.OFF }
        val sortName = prefs[Keys.SORT_ORDER] ?: SortOrder.TITLE_ASC.name
        val sort = runCatching { SortOrder.valueOf(sortName) }.getOrDefault(SortOrder.TITLE_ASC)
        UserPlaybackPrefs(
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = repeat,
            sortOrder = sort,
            lastTrackId = prefs[Keys.LAST_TRACK_ID] ?: -1L,
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L,
        )
    }

    suspend fun setShuffle(enabled: Boolean) {
        context.nocturnePrefs.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModePreference) {
        context.nocturnePrefs.edit { it[Keys.REPEAT] = mode.ordinal }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.nocturnePrefs.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun saveLastPlayback(trackId: Long, positionMs: Long) {
        context.nocturnePrefs.edit {
            it[Keys.LAST_TRACK_ID] = trackId
            it[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
        }
    }
}

package com.example.gamehub.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.gamehub.domain.BoostMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore(name = "gamehub")

/** Values changed by a mode, saved so Restore can put them back. */
data class Snapshot(val rotation: Int, val brightnessMode: Int, val dndFilter: Int)

class GameHubPrefs(context: Context) {
    private val ds = context.applicationContext.store

    private val modeKey = stringPreferencesKey("mode")
    private val manualKey = stringSetPreferencesKey("manual_games")
    private val removedKey = stringSetPreferencesKey("removed_games")
    private val rotKey = intPreferencesKey("snap_rotation")
    private val brightKey = intPreferencesKey("snap_brightness_mode")
    private val dndKey = intPreferencesKey("snap_dnd")

    val mode: Flow<BoostMode> = ds.data.map { BoostMode.fromName(it[modeKey]) }
    val manualGames: Flow<Set<String>> = ds.data.map { it[manualKey] ?: emptySet() }
    val removedGames: Flow<Set<String>> = ds.data.map { it[removedKey] ?: emptySet() }

    suspend fun setMode(m: BoostMode) {
        ds.edit { it[modeKey] = m.name }
    }

    suspend fun addGame(pkg: String) {
        ds.edit {
            it[manualKey] = (it[manualKey] ?: emptySet()) + pkg
            it[removedKey] = (it[removedKey] ?: emptySet()) - pkg
        }
    }

    suspend fun removeGame(pkg: String) {
        ds.edit {
            it[removedKey] = (it[removedKey] ?: emptySet()) + pkg
            it[manualKey] = (it[manualKey] ?: emptySet()) - pkg
        }
    }

    fun note(pkg: String): Flow<String> {
        val key = stringPreferencesKey("note_$pkg")
        return ds.data.map { it[key] ?: "" }
    }

    suspend fun setNote(pkg: String, text: String) {
        val key = stringPreferencesKey("note_$pkg")
        ds.edit { it[key] = text }
    }

    /** Only saves if no snapshot exists yet, so repeated mode changes keep the original values. */
    suspend fun saveSnapshotIfAbsent(s: Snapshot) {
        ds.edit {
            if (!it.contains(rotKey)) {
                it[rotKey] = s.rotation
                it[brightKey] = s.brightnessMode
                it[dndKey] = s.dndFilter
            }
        }
    }

    suspend fun readSnapshot(): Snapshot? {
        val p = ds.data.first()
        val rot = p[rotKey] ?: return null
        return Snapshot(rot, p[brightKey] ?: 0, p[dndKey] ?: 1)
    }

    suspend fun clearSnapshot() {
        ds.edit {
            it.remove(rotKey)
            it.remove(brightKey)
            it.remove(dndKey)
        }
    }
}

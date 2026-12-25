package kr.biho.matjip.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** 설정(TRD.md 3장): 마지막 백업 시각 하나. */
class SettingsStore(private val context: Context) {
    private val lastBackupKey = longPreferencesKey("last_backup_at")

    val lastBackupAt: Flow<Instant?> =
        context.settingsDataStore.data.map { prefs -> prefs[lastBackupKey]?.let { Instant.ofEpochMilli(it) } }

    suspend fun getLastBackupAt(): Instant? = lastBackupAt.first()

    suspend fun setLastBackupAt(at: Instant) {
        context.settingsDataStore.edit { it[lastBackupKey] = at.toEpochMilli() }
    }
}

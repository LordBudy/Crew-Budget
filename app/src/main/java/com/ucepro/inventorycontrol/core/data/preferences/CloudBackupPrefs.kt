package com.ucepro.inventorycontrol.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CloudBackupPrefs(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("cloud_enabled")
        val YANDEX_ACCESS_TOKEN = stringPreferencesKey("yandex_access_token")
        val DIRTY = booleanPreferencesKey("db_dirty")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_ERROR = stringPreferencesKey("cloud_last_error")

        val LAST_SEEN_REMOTE_MODIFIED_AT = longPreferencesKey("last_seen_remote_modified_at")
        val PENDING_REMOTE_UPDATE = booleanPreferencesKey("pending_remote_update")
        val REMOTE_MODIFIED_AT = longPreferencesKey("remote_modified_at")
        val LAST_RESTORE_AT = longPreferencesKey("last_restore_at")
    }

    val enabledFlow: Flow<Boolean> = dataStore.data.map { it[Keys.ENABLED] ?: false }

    val connectedFlow: Flow<Boolean> =
        dataStore.data.map { !it[Keys.YANDEX_ACCESS_TOKEN].isNullOrBlank() }

    val lastBackupAtFlow: Flow<Long> = dataStore.data.map { it[Keys.LAST_BACKUP_AT] ?: 0L }
    val dirtyFlow: Flow<Boolean> = dataStore.data.map { it[Keys.DIRTY] ?: false }
    val lastErrorFlow: Flow<String?> = dataStore.data.map { it[Keys.LAST_ERROR] }

    val pendingRemoteUpdateFlow: Flow<Boolean> =
        dataStore.data.map { it[Keys.PENDING_REMOTE_UPDATE] ?: false }

    val remoteModifiedAtFlow: Flow<Long> =
        dataStore.data.map { it[Keys.REMOTE_MODIFIED_AT] ?: 0L }

    // --- setters ---
    suspend fun setEnabled(v: Boolean) = dataStore.edit { it[Keys.ENABLED] = v }

    suspend fun setAccessToken(token: String) = dataStore.edit {
        it[Keys.YANDEX_ACCESS_TOKEN] = token
    }

    suspend fun clearToken() = dataStore.edit {
        it.remove(Keys.YANDEX_ACCESS_TOKEN)
        it[Keys.PENDING_REMOTE_UPDATE] = false
        it[Keys.REMOTE_MODIFIED_AT] = 0L
    }

    suspend fun setDirty(v: Boolean) = dataStore.edit { it[Keys.DIRTY] = v }
    suspend fun setLastBackupAt(ms: Long) = dataStore.edit { it[Keys.LAST_BACKUP_AT] = ms }

    suspend fun setLastError(msg: String?) = dataStore.edit {
        if (msg == null) it.remove(Keys.LAST_ERROR) else it[Keys.LAST_ERROR] = msg
    }

    suspend fun setLastSeenRemoteModifiedAt(ms: Long) = dataStore.edit {
        it[Keys.LAST_SEEN_REMOTE_MODIFIED_AT] = ms
    }

    suspend fun setPendingRemoteUpdate(pending: Boolean, remoteModifiedAt: Long = 0L) =
        dataStore.edit {
            it[Keys.PENDING_REMOTE_UPDATE] = pending
            it[Keys.REMOTE_MODIFIED_AT] = remoteModifiedAt
        }

    suspend fun setLastRestoreAt(ms: Long) = dataStore.edit { it[Keys.LAST_RESTORE_AT] = ms }

    // --- getters ---
    suspend fun getAccessTokenOrNull(): String? =
        dataStore.data.map { it[Keys.YANDEX_ACCESS_TOKEN] }.first()

    suspend fun isEnabled(): Boolean =
        dataStore.data.map { it[Keys.ENABLED] ?: false }.first()

    suspend fun isDirty(): Boolean =
        dataStore.data.map { it[Keys.DIRTY] ?: false }.first()

    suspend fun isConnected(): Boolean =
        !getAccessTokenOrNull().isNullOrBlank()

    suspend fun getLastSeenRemoteModifiedAt(): Long =
        dataStore.data.map { it[Keys.LAST_SEEN_REMOTE_MODIFIED_AT] ?: 0L }.first()

    suspend fun isPendingRemoteUpdate(): Boolean =
        dataStore.data.map { it[Keys.PENDING_REMOTE_UPDATE] ?: false }.first()

    suspend fun getRemoteModifiedAt(): Long =
        dataStore.data.map { it[Keys.REMOTE_MODIFIED_AT] ?: 0L }.first()

    suspend fun getLastBackupAt(): Long =
        dataStore.data.map { it[Keys.LAST_BACKUP_AT] ?: 0L }.first()

    suspend fun getLastRestoreAt(): Long =
        dataStore.data.map { it[Keys.LAST_RESTORE_AT] ?: 0L }.first()

}

package com.ucepro.inventorycontrol.core.backup.cloud

import android.util.Log
import com.ucepro.inventorycontrol.core.backup.YandexDiskClient
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CloudUpdateChecker(
    private val prefs: CloudBackupPrefs,
    private val disk: YandexDiskClient
) {
    companion object {
        private const val TAG = "CloudUpdateChecker"
        private const val REMOTE_ZIP_PATH = "app:/InventoryControl/inventory_backup.zip"
    }

    /**
     * Вызывается при старте приложения:
     * - если облако выключено / нет токена -> ничего не делаем
     * - читаем modified облачного zip
     * - если modified новее последнего локального backup/seen -> ставим pendingRemoteUpdate=true
     */
    suspend fun checkOnAppStart(): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val enabled = prefs.isEnabled()
            val token = prefs.getAccessTokenOrNull()
            if (!enabled || token.isNullOrBlank()) return@withContext

            val remoteMs = disk.getRemoteModifiedAtMillis(token, REMOTE_ZIP_PATH)
                ?: run {
                    Log.d(TAG, "No remote backup file yet")
                    prefs.setPendingRemoteUpdate(false, 0L)
                    return@withContext
                }

            val lastBackupAt = prefs.getLastBackupAt()
            val lastSeenRemote = prefs.getLastSeenRemoteModifiedAt()
            val lastRestoreAt = prefs.getLastRestoreAt()

            val localPoint = maxOf(lastBackupAt, lastSeenRemote, lastRestoreAt)

            Log.d(TAG, "remoteMs=$remoteMs localPoint=$localPoint")

            if (remoteMs > localPoint) {
                prefs.setPendingRemoteUpdate(true, remoteMs)
                // “видел” мы обычно обновляем когда:
                // - пользователь открыл настройки/увидел плашку, или
                // - пользователь нажал “восстановить”
            } else {
                prefs.setPendingRemoteUpdate(false, remoteMs)
            }
        }
    }
}

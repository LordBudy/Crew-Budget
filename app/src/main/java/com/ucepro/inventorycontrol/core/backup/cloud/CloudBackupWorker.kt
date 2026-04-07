package com.ucepro.inventorycontrol.core.backup.cloud

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ucepro.inventorycontrol.core.backup.BackupManager
import com.ucepro.inventorycontrol.core.backup.YandexDiskClient
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs

class CloudBackupWorker(
    context: Context,
    params: WorkerParameters,
    private val backupManager: BackupManager,
    private val diskClient: YandexDiskClient,
    private val cloudPrefs: CloudBackupPrefs
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val enabled = cloudPrefs.isEnabled()
        val token = cloudPrefs.getAccessTokenOrNull()
        val dirty = cloudPrefs.isDirty()

        if (!enabled || token.isNullOrBlank()) return Result.success()
        if (!dirty) return Result.success()

        return try {
            val zip = backupManager.exportZip()

            val appDir = "app:/InventoryControl"
            val remoteFile = "$appDir/inventory_backup.zip"

            diskClient.ensureDir(token, appDir)
            diskClient.uploadZipToAppFolder(token, remoteFile, zip)

            val remoteModified = diskClient.getResourceModifiedAt(token, remoteFile)
            cloudPrefs.setLastSeenRemoteModifiedAt(remoteModified)
            cloudPrefs.setPendingRemoteUpdate(false, 0L)

            cloudPrefs.setLastBackupAt(System.currentTimeMillis())
            cloudPrefs.setDirty(false)
            cloudPrefs.setLastError(null)

            Result.success()
        } catch (t: Throwable) {
            cloudPrefs.setLastError(t.message ?: "Cloud backup error")
            Result.retry()
        }
    }
}

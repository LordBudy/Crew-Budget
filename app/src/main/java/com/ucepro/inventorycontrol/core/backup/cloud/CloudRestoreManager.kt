package com.ucepro.inventorycontrol.core.backup.cloud

import android.content.Context
import android.util.Log
import com.ucepro.inventorycontrol.core.backup.YandexDiskClient
import com.ucepro.inventorycontrol.core.data.db.AppDatabase
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

class CloudRestoreManager(
    private val context: Context,
    private val disk: YandexDiskClient,
    private val prefs: CloudBackupPrefs,
    private val db: AppDatabase
) {
    companion object {
        private const val TAG = "RESTORE"
        private const val REMOTE_ZIP_PATH = "app:/InventoryControl/inventory_backup.zip"
    }

    suspend fun restoreLatest(): Result<Unit> = runCatching {
        Log.d(TAG, "restoreLatest() started")

        val token = prefs.getAccessTokenOrNull()
            ?: error("Нет токена. Подключи Яндекс.Диск заново.")

        val dbName = db.openHelper.databaseName ?: error("Room databaseName is null")
        Log.d(TAG, "dbName = $dbName")
        Log.d(TAG, "checking path: $REMOTE_ZIP_PATH")
        Log.d(TAG, "token starts with: ${token.take(10)}")
        // ── 1. Проверяем что файл существует на диске ─────────────────────────
        val remoteModified = try {
            val pathEnc = java.net.URLEncoder.encode(REMOTE_ZIP_PATH, "UTF-8")
            val url = "https://cloud-api.yandex.net/v1/disk/resources?path=$pathEnc"
            Log.d(TAG, "request url: $url")
            disk.getResourceModifiedAt(token, REMOTE_ZIP_PATH)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                "404" in msg -> error(
                    "Файл бэкапа не найден на Яндекс.Диске. " +
                            "Убедись что бэкап делался хотя бы раз, " +
                            "или переподключи аккаунт: Настройки → Отключить → включить снова."
                )
                "401" in msg || "403" in msg -> error(
                    "Нет прав на доступ к файлу. " +
                            "Переподключи Яндекс.Диск: Настройки → Отключить → включить снова."
                )
                else -> throw e
            }
        }
        Log.d(TAG, "remote file found, modified=$remoteModified")

        // ── 2. Скачиваем zip ──────────────────────────────────────────────────
        val zipFile = File(context.cacheDir, "restore_inventory_backup.zip")
        if (zipFile.exists()) zipFile.delete()

        Log.d(TAG, "downloading: $REMOTE_ZIP_PATH → ${zipFile.absolutePath}")
        try {
            disk.downloadToFile(token, REMOTE_ZIP_PATH, zipFile)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            when {
                "401" in msg || "403" in msg -> error(
                    "Токен устарел или не имеет нужных прав. " +
                            "Переподключи Яндекс.Диск в настройках."
                )
                else -> throw e
            }
        }
        Log.d(TAG, "download done, size=${zipFile.length()}")

        if (!zipFile.exists() || zipFile.length() == 0L) {
            error("Zip не скачался или пустой")
        }

        // ── 3. Распаковываем ──────────────────────────────────────────────────
        val (dbEntry, walEntry, shmEntry) = pickDbEntries(zipFile, dbName)
        val outDir = File(context.cacheDir, "restore_db_out").apply { mkdirs() }

        val extractedDb = File(outDir, dbName).apply { if (exists()) delete() }
        unzipEntry(zipFile, dbEntry, extractedDb)

        val extractedWal = walEntry?.let {
            File(outDir, "$dbName-wal").apply { if (exists()) delete() }
        }
        if (walEntry != null && extractedWal != null) unzipEntry(zipFile, walEntry, extractedWal)

        val extractedShm = shmEntry?.let {
            File(outDir, "$dbName-shm").apply { if (exists()) delete() }
        }
        if (shmEntry != null && extractedShm != null) unzipEntry(zipFile, shmEntry, extractedShm)

        if (!extractedDb.exists() || extractedDb.length() == 0L) {
            error("Не удалось извлечь базу из zip (entry=$dbEntry)")
        }

        // ── 4. Закрываем Room и подменяем файлы ──────────────────────────────
        db.close()

        val targetDb = context.getDatabasePath(dbName)
        targetDb.parentFile?.mkdirs()
        extractedDb.copyTo(targetDb, overwrite = true)

        extractedWal?.let { wal ->
            File(targetDb.parentFile, "$dbName-wal").also { wal.copyTo(it, overwrite = true) }
        }
        extractedShm?.let { shm ->
            File(targetDb.parentFile, "$dbName-shm").also { shm.copyTo(it, overwrite = true) }
        }

        // ── 5. Обновляем prefs ────────────────────────────────────────────────
        if (remoteModified > 0L) prefs.setLastSeenRemoteModifiedAt(remoteModified)
        prefs.setPendingRemoteUpdate(false, 0L)
        prefs.setLastRestoreAt(System.currentTimeMillis())

        Log.d(TAG, "restore finished OK")
        Unit
    }.onFailure { e ->
        Log.e(TAG, "restore failed: ${e.message}", e)
    }

    // ── приватные хелперы ────────────────────────────────────────────────────

    private fun pickDbEntries(zip: File, dbName: String): Triple<String, String?, String?> {
        ZipFile(zip).use { zf ->
            val names = zf.entries().asSequence()
                .filter { !it.isDirectory }
                .map { it.name }
                .toList()

            val exactDb = names.firstOrNull { it == dbName || it.endsWith("/$dbName") }
            val fallbackDb = names.firstOrNull { n ->
                n.endsWith(".db", ignoreCase = true) ||
                        n.endsWith(".sqlite", ignoreCase = true) ||
                        n.endsWith(".sqlite3", ignoreCase = true)
            }

            val chosenDb = exactDb ?: fallbackDb ?: error(
                buildString {
                    append("В zip не найден файл базы. Содержимое zip:\n")
                    names.forEach { append(" - ").append(it).append("\n") }
                }
            )

            fun findSidecar(suffix: String): String? {
                val byChosen = "$chosenDb$suffix"
                val byName   = "$dbName$suffix"
                return names.firstOrNull { it == byChosen || it.endsWith("/$byChosen") }
                    ?: names.firstOrNull { it == byName   || it.endsWith("/$byName") }
            }

            return Triple(chosenDb, findSidecar("-wal"), findSidecar("-shm"))
        }
    }

    private fun unzipEntry(zip: File, entryName: String, outFile: File) {
        ZipInputStream(zip.inputStream().buffered()).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory && entry.name == entryName) {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    return
                }
            }
        }
        error("Entry '$entryName' not found in zip")
    }
}
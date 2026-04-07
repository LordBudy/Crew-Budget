package com.ucepro.inventorycontrol.core.backup

import android.content.Context
import com.ucepro.inventorycontrol.core.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val dbName: String = "inventory.db"
) {
    private val fileFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    private fun dbFile(): File = context.getDatabasePath(dbName)
    private fun walFile(): File = File(dbFile().absolutePath + "-wal")
    private fun shmFile(): File = File(dbFile().absolutePath + "-shm")

    /**
     * Создаёт ZIP в cacheDir/backups/..., содержащий:
     * inventory.db, inventory.db-wal, inventory.db-shm (если есть)
     */
    suspend fun exportZip(): File = withContext(Dispatchers.IO) {
        val base = dbFile()
        if (!base.exists()) error("База данных не найдена: ${base.absolutePath}")

        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val outFile = File(dir, "InventoryControl_backup_${fileFmt.format(Date())}.zip")

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            fun put(file: File, entryName: String) {
                if (!file.exists()) return
                FileInputStream(file).use { fis ->
                    zos.putNextEntry(ZipEntry(entryName))
                    fis.copyTo(zos)
                    zos.closeEntry()
                }
            }

            // Важно: db + wal + shm (иначе возможна потеря последних операций)
            put(base, base.name)
            put(walFile(), walFile().name)
            put(shmFile(), shmFile().name)
        }

        outFile
    }

    /**
     * Импорт: перезаписывает текущую базу файлами из ZIP.
     * После импорта приложение нужно перезапустить.
     */
    suspend fun importZip(zipFile: File): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!zipFile.exists()) return@withContext Result.failure(IllegalArgumentException("Файл не найден"))

            // Закрываем Room перед заменой файлов
            db.close()

            val targetDir = dbFile().parentFile ?: error("Не найден каталог базы данных")
            val targetDb = dbFile()
            val targetWal = walFile()
            val targetShm = shmFile()

            // На всякий случай удалим старые -wal/-shm, чтобы не было несоответствий
            targetWal.delete()
            targetShm.delete()

            // Распаковываем во временную папку
            val tmpDir = File(context.cacheDir, "restore_tmp").apply {
                deleteRecursively()
                mkdirs()
            }

            ZipInputStream(FileInputStream(zipFile)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val out = File(tmpDir, entry.name)
                    FileOutputStream(out).use { fos -> zis.copyTo(fos) }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            // Ожидаемые файлы
            val newDb = File(tmpDir, dbName)
            if (!newDb.exists()) {
                return@withContext Result.failure(IllegalArgumentException("В архиве нет $dbName"))
            }

            // Перезапись
            newDb.copyTo(targetDb, overwrite = true)

            val newWal = File(tmpDir, "$dbName-wal")
            if (newWal.exists()) newWal.copyTo(targetWal, overwrite = true)

            val newShm = File(tmpDir, "$dbName-shm")
            if (newShm.exists()) newShm.copyTo(targetShm, overwrite = true)

            tmpDir.deleteRecursively()
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }
}
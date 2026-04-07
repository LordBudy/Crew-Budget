package com.ucepro.inventorycontrol.core.backup

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.time.OffsetDateTime

private const val TAG = "YandexDisk"

class YandexDiskClient(
    private val http: OkHttpClient = OkHttpClient()
) {
    private fun auth(token: String) = "OAuth $token"

    // ── Создать папку (если не существует) ───────────────────────────────────

    suspend fun ensureDir(token: String, appDir: String) = withContext(Dispatchers.IO) {
        val path = URLEncoder.encode(appDir, "UTF-8")
        val url = "https://cloud-api.yandex.net/v1/disk/resources?path=$path"
        val emptyBody = ByteArray(0).toRequestBody(null)

        val req = Request.Builder()
            .url(url)
            .put(emptyBody)
            .header("Authorization", auth(token))
            .build()

        http.newCall(req).execute().use { resp ->
            if (!(resp.code == 201 || resp.code == 409)) {
                val body = resp.body?.string().orEmpty()
                error("ensureDir failed: ${resp.code} $body")
            }
        }
    }

    // ── Загрузить zip на диск ────────────────────────────────────────────────

    suspend fun uploadZipToAppFolder(token: String, remoteAppPath: String, zip: File) = withContext(Dispatchers.IO) {
        val pathEnc = URLEncoder.encode(remoteAppPath, "UTF-8")
        val url = "https://cloud-api.yandex.net/v1/disk/resources/upload?path=$pathEnc&overwrite=true"

        val href = http.newCall(
            Request.Builder().url(url).get().header("Authorization", auth(token)).build()
        ).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("getUploadLink failed: ${resp.code} $body")
            JSONObject(body).getString("href")
        }

        http.newCall(
            Request.Builder()
                .url(href)
                .put(zip.asRequestBody("application/zip".toMediaType()))
                .build()
        ).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("upload failed: ${resp.code} $body")
        }
    }

    // ── Получить время изменения файла ────────────────────────────────────────

    /**
     * Возвращает epochMillis времени изменения файла.
     * Бросает exception если файл не найден или нет прав.
     * Используется в CloudRestoreManager перед скачиванием.
     */
    suspend fun getResourceModifiedAt(token: String, remotePath: String): Long = withContext(Dispatchers.IO) {
        val pathEnc = URLEncoder.encode(remotePath, "UTF-8")
        val url = "https://cloud-api.yandex.net/v1/disk/resources?path=$pathEnc"

        Log.d(TAG, "getResourceModifiedAt path=$remotePath")

        http.newCall(
            Request.Builder().url(url).get().header("Authorization", auth(token)).build()
        ).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            Log.d(TAG, "getResourceModifiedAt code=${resp.code} body=${body.take(200)}")
            if (!resp.isSuccessful) error("getResource failed: ${resp.code} $body")
            val modifiedStr = JSONObject(body).optString("modified", "")
            if (modifiedStr.isBlank()) 0L
            else OffsetDateTime.parse(modifiedStr).toInstant().toEpochMilli()
        }
    }

    /**
     * Возвращает epochMillis или null если файл не найден (404).
     * Используется в CloudUpdateChecker — тихая проверка без ошибки.
     */
    fun getRemoteModifiedAtMillis(token: String, remotePath: String): Long? {
        val pathEnc = URLEncoder.encode(remotePath, "UTF-8")
        val url = "https://cloud-api.yandex.net/v1/disk/resources?path=$pathEnc&fields=modified"

        Log.d(TAG, "getRemoteModifiedAtMillis path=$remotePath")

        http.newCall(
            Request.Builder().url(url).get().header("Authorization", auth(token)).build()
        ).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            Log.d(TAG, "getRemoteModifiedAtMillis code=${resp.code} body=${body.take(200)}")

            if (resp.code == 404) return null
            if (!resp.isSuccessful) error("getRemoteModifiedAtMillis failed: ${resp.code} $body")

            val modified = JSONObject(body).optString("modified", "")
            if (modified.isBlank()) return null
            return OffsetDateTime.parse(modified).toInstant().toEpochMilli()
        }
    }

    // ── Скачать файл ─────────────────────────────────────────────────────────

    suspend fun downloadToFile(token: String, remotePath: String, outFile: File) = withContext(Dispatchers.IO) {
        val pathEnc = URLEncoder.encode(remotePath, "UTF-8")
        val url = "https://cloud-api.yandex.net/v1/disk/resources/download?path=$pathEnc"

        val href = http.newCall(
            Request.Builder().url(url).get().header("Authorization", auth(token)).build()
        ).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("getDownloadLink failed: ${resp.code} $body")
            JSONObject(body).getString("href")
        }

        http.newCall(Request.Builder().url(href).get().build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val body = resp.body?.string().orEmpty()
                error("download failed: ${resp.code} $body")
            }
            val stream = resp.body?.byteStream() ?: error("download: empty body stream")
            outFile.parentFile?.mkdirs()
            FileOutputStream(outFile).use { fos -> stream.copyTo(fos) }
        }
    }
}
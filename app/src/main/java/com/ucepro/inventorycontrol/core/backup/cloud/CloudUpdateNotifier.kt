package com.ucepro.inventorycontrol.core.backup.cloud

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.ucepro.inventorycontrol.R

class CloudUpdateNotifier(
    private val context: Context
) {
    companion object {
        private const val CHANNEL_ID = "cloud_backup_updates"
        private const val NOTIF_ID = 1002
    }

    fun showUpdateAvailable() {
        // Android 13+ runtime permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) return
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Обновления бэкапа",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nm.createNotificationChannel(ch)
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Доступен новый бэкап")
            .setContentText("В облаке есть более новые данные. Открой настройки и восстановись-обновись.")
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIF_ID, notif)
    }
}

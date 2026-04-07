package com.ucepro.inventorycontrol

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.ucepro.inventorycontrol.core.backup.cloud.CloudUpdateChecker
import com.ucepro.inventorycontrol.core.backup.cloud.CloudUpdateNotifier
import com.ucepro.inventorycontrol.core.backup.cloud.OAuthIntentHandler
import com.ucepro.inventorycontrol.core.data.preferences.CloudBackupPrefs
import com.ucepro.inventorycontrol.core.navigation.AppNav              // ← обновлён в шаге 1
import com.ucepro.inventorycontrol.core.presentation.inactivityTimer.IdleTimer
import com.ucepro.inventorycontrol.core.presentation.screens.splash.SplashScreenTypingBoom
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppBackground
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppRoot
import com.ucepro.inventorycontrol.core.presentation.ui.theme.InventoryControlTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val cloudPrefs:         CloudBackupPrefs   by inject()
    private val cloudUpdateChecker: CloudUpdateChecker by inject()
    private val cloudUpdateNotifier: CloudUpdateNotifier by inject()

    // OAuth-хендлер — чистый класс без зависимостей, легко тестировать
    private val oauthHandler = OAuthIntentHandler()

    // launcher запроса разрешения на уведомления (Android 13+)
    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                lifecycleScope.launch { showCloudNotificationIfNeeded() }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        handleOAuth(intent)

        lifecycleScope.launch {
            cloudUpdateChecker.checkOnAppStart()
            showOrRequestCloudNotification()
        }

        setContent {
            InventoryControlTheme(dynamicColor = false) {
                AppRoot {
                    AppBackground {
                        var showSplash by rememberSaveable { mutableStateOf(true) }

                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent()
                                            IdleTimer.reset()
                                        }
                                    }
                                }
                        ) {
                            AppNav()
                            if (showSplash) {
                                SplashScreenTypingBoom(onFinished = { showSplash = false })
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuth(intent)

        // токен только что прилетел — сразу перепроверяем облако
        lifecycleScope.launch {
            cloudUpdateChecker.checkOnAppStart()
            showOrRequestCloudNotification()
        }
    }

    // ---- OAuth ---------------------------------------------------------------

    private fun handleOAuth(intent: Intent) {
        val token = oauthHandler.extractToken(intent) ?: return
        // токен получен — сохраняем в корутине (suspend-вызовы здесь безопасны)
        lifecycleScope.launch {
            cloudPrefs.setAccessToken(token)
            cloudPrefs.setEnabled(true)
            Log.d("OAuth", "Token saved, cloud enabled")
        }
    }

    // ---- уведомления об обновлении облака ------------------------------------

    private suspend fun showOrRequestCloudNotification() {
        if (!cloudPrefs.isPendingRemoteUpdate()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

            if (granted) cloudUpdateNotifier.showUpdateAvailable()
            else notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // до Android 13 разрешение не нужно
            cloudUpdateNotifier.showUpdateAvailable()
        }
    }

    private suspend fun showCloudNotificationIfNeeded() {
        if (cloudPrefs.isPendingRemoteUpdate()) {
            cloudUpdateNotifier.showUpdateAvailable()
        }
    }
    override fun onPause() {
        super.onPause()
        IdleTimer.stop()
    }

    override fun onResume() {
        super.onResume()
        // таймер перезапустит LaunchedEffect в AppNav при следующей recomposition
        IdleTimer.reset()
    }
}
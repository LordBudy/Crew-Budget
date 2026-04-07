package com.ucepro.inventorycontrol.core.presentation.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ucepro.inventorycontrol.core.presentation.screens.splash.SplashScreenTypingBoom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel) {

    val state      by vm.state.collectAsState()
    val uriHandler  = LocalUriHandler.current
    val context     = LocalContext.current
    val activity    = context as? android.app.Activity

    var yearInput      by remember(state.startYear)  { mutableStateOf(state.startYear) }
    var monthInput     by remember(state.startMonth) { mutableStateOf(state.startMonth) }
    var showSplashDemo by remember { mutableStateOf(false) }

    // ── Пересоздаём Activity после успешного restore (без убийства процесса) ──
    LaunchedEffect(Unit) {
        vm.recreateEvent.collect {
            activity?.recreate()
        }
    }

    LaunchedEffect(state.pendingRemoteUpdate, state.remoteModifiedAt) {
        if (state.pendingRemoteUpdate && state.remoteModifiedAt > 0L) {
            vm.markRemoteSeen(state.remoteModifiedAt)
        }
    }

    // ── Демо сплэша ───────────────────────────────────────────────────────────
    if (showSplashDemo) {
        SplashScreenTypingBoom(onFinished = { showSplashDemo = false })
        return
    }

    // ── Диалог ввода пароля ───────────────────────────────────────────────────
    if (state.showUnlockDialog) {
        UnlockAccessDialog(
            error     = state.unlockError,
            onConfirm = { password -> vm.unlockFullAccess(password) },
            onDismiss = { vm.dismissUnlock() }
        )
    }

    // ── Диалог подтверждения восстановления (с предупреждением о перезапуске) ─
    if (state.showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { vm.cancelRestore() },
            title = { Text("Восстановление из облака") },
            text  = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Это заменит все локальные данные данными из облака.")
                    HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment     = Alignment.Top
                    ) {
                        Text(
                            text  = "⚠️",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text  = "После восстановления приложение перезапустится автоматически",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    Text(
                        text  = "Продолжить?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick  = { vm.restoreNow() },
                    enabled  = !state.saving
                ) { Text("Восстановить") }
            },
            dismissButton = {
                TextButton(onClick = { vm.cancelRestore() }) { Text("Отмена") }
            }
        )
    }

    // ── Прогресс восстановления ───────────────────────────────────────────────
    if (state.saving) {
        AlertDialog(
            onDismissRequest = {},  // не закрывается тапом — операция в процессе
            title = { Text("Восстановление...") },
            text  = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("Скачиваем и применяем бэкап...")
                }
            },
            confirmButton = {}
        )
    }

    // ── Fallback: если recreate не сработал (редкий случай) ───────────────────
    if (state.showRestartHint) {
        AlertDialog(
            onDismissRequest = { vm.hideRestartHint() },
            title = { Text("Готово") },
            text  = { Text("Восстановление завершено. Перезапусти приложение чтобы данные подхватились.") },
            confirmButton = {
                TextButton(onClick = { vm.hideRestartHint() }) { Text("Ок") }
            }
        )
    }

    // ── Основной экран ────────────────────────────────────────────────────────
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopAppBar(title = { Text("Настройки") }) },
        floatingActionButton = {
            SmallFloatingActionButton(
                onClick        = { showSplashDemo = true },
                shape          = CircleShape,
                containerColor = Color(0xFF1E293B),
                contentColor   = Color(0xFF6366F1)
            ) {
                Text(text = "✦", fontSize = 16.sp)
            }
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ── Режим доступа ─────────────────────────────────────────────
            Text("Режим доступа", color = Color.White)

            if (state.isRestricted) {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text  = "🔒 Ограниченный доступ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text  = "Редактирование товаров, финансов, бэкап и импорт/экспорт заблокированы.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick  = { vm.requestUnlock() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Получить полный доступ") }
                    }
                }
            } else {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text  = "🔓 Полный доступ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text  = "Все функции приложения доступны.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick  = { vm.lock() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Заблокировать") }
                    }
                }
            }

            HorizontalDivider()

            // ── Аналитика ─────────────────────────────────────────────────
            Text("Аналитика", color = Color.White)

            OutlinedTextField(
                value           = yearInput,
                onValueChange   = { yearInput = it },
                label           = { Text("Дата начала аналитики: год") },
                singleLine      = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier        = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value           = monthInput,
                onValueChange   = { monthInput = it },
                label           = { Text("Дата начала аналитики: месяц (1-12)") },
                singleLine      = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier        = Modifier.fillMaxWidth()
            )
            Button(
                onClick  = { vm.saveStartDate(yearInput, monthInput) },
                modifier = Modifier.fillMaxWidth(),
                enabled  = !state.saving
            ) { Text(if (state.saving) "Сохранение..." else "Сохранить") }

            HorizontalDivider()

            // ── Облачный бэкап ────────────────────────────────────────────
            Text("Облачный бэкап", color = Color.White)

            Row(
                modifier              = Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Включить облако", color = Color.White)
                Switch(
                    checked         = state.cloudEnabled,
                    onCheckedChange = { vm.setCloudEnabled(it) }
                )
            }

            val lastText = if (state.lastBackupAt <= 0L) "Последний бэкап: нет"
            else "Последний бэкап: ${
                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(state.lastBackupAt))
            }"
            Text(lastText, color = Color.White.copy(alpha = 0.85f))
            Text(
                "Изменения с последнего бэкапа: " + if (state.cloudDirty) "есть" else "нет",
                color = Color.White.copy(alpha = 0.85f)
            )

            if (state.pendingRemoteUpdate && state.remoteModifiedAt > 0L) {
                Text(
                    "В облаке есть более новый бэкап: ${
                        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                            .format(Date(state.remoteModifiedAt))
                    }",
                    color = Color(0xFFFFC909)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!state.cloudConnected) {
                    Button(
                        onClick  = { uriHandler.openUri(vm.buildYandexAuthUrl()) },
                        enabled  = state.cloudEnabled && !state.saving
                    ) { Text("Подключить Я.Диск") }
                } else {
                    Button(
                        onClick  = { vm.disconnectCloud() },
                        enabled  = !state.saving
                    ) { Text("Отключить") }
                }

                // Недоступна в ограниченном режиме
                Button(
                    onClick  = { vm.backupNow() },
                    enabled  = state.cloudEnabled
                            && state.cloudConnected
                            && !state.saving
                            && !state.isRestricted,
                ) { Text("Сделать бэкап сейчас") }
            }

            Button(
                onClick  = { vm.askRestore() },
                enabled  = state.cloudEnabled && state.cloudConnected && !state.saving,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Восстановить из облака") }

            if (state.error != null) {
                Spacer(Modifier.height(6.dp))
                Text(state.error!!, color = Color.Red)
                TextButton(onClick = { vm.clearError() }) { Text("Ок") }
            }
        }
    }
}

// ── Диалог ввода пароля ───────────────────────────────────────────────────────

@Composable
private fun UnlockAccessDialog(
    error: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var passwordInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Полный доступ") },
        text  = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Введите пароль для получения полного доступа.")
                OutlinedTextField(
                    value                = passwordInput,
                    onValueChange        = { passwordInput = it },
                    label                = { Text("Пароль") },
                    singleLine           = true,
                    isError              = error != null,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions      = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier             = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        text  = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick  = { onConfirm(passwordInput) },
                enabled  = passwordInput.isNotEmpty()
            ) { Text("Войти") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
package com.ucepro.inventorycontrol.core.presentation.screens.report

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.ucepro.inventorycontrol.core.backup.BackupManager
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import com.ucepro.inventorycontrol.core.pdf.PdfMode
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PDFScreen(
    reportVm: ReportViewModel,
    onOpenPreview: (mode: String, from: Long, to: Long, title: String) -> Unit
) {
    val accessManager: AccessManager = koinInject()
    val isRestricted = accessManager.isRestricted()

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    // ✅ форматтер не static — без предупреждений и корректно при смене языка
    val dayFmt = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    }

    // Backup менеджер (экспорт/импорт БД)
    val backup: BackupManager = koinInject()

    var isGenerating by remember { mutableStateOf(false) }
    var isBackupBusy by remember { mutableStateOf(false) }

    var error by remember { mutableStateOf<String?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    if (error != null) {
        AlertDialog(
            onDismissRequest = { error = null },
            confirmButton = { TextButton(onClick = { error = null }) { Text("ОК") } },
            title = { Text("Ошибка") },
            text = { Text(error ?: "") }
        )
    }

    // Выбор zip-файла для импорта
    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        scope.launch {
            isBackupBusy = true
            error = null
            try {
                val temp = copyUriToCache(ctx, uri)
                val res = backup.importZip(temp)
                if (res.isFailure) {
                    error = res.exceptionOrNull()?.message ?: "Ошибка импорта"
                } else {
                    // перезапуск, чтобы Room открыл уже новую базу
                    restartApp(ctx)
                }
            } catch (t: Throwable) {
                error = t.message ?: "Ошибка импорта"
            } finally {
                isBackupBusy = false
            }
        }
    }

    // ======= логика периодов =======
    val now = remember { System.currentTimeMillis() }
    val releaseMs = remember { releaseStartMs() }


    fun startOfTodayMs(): Long =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis


    fun clampFrom(from: Long): Long = maxOf(from, releaseMs)

    fun lastDays(days: Int): Pair<Long, Long> {
        val fromRaw = now - TimeUnit.DAYS.toMillis(days.toLong())
        return clampFrom(fromRaw) to now
    }

    val releaseStr = remember { dayFmt.format(Date(releaseMs)) }

    // ======= Диалог экспорта =======
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBackupBusy) showExportDialog = false },
            title = { Text("Экспорт базы данных") },
            text = {
                Text(
                    "Экспорт НЕ удаляет данные с этого устройства.\n\n" +
                            "Будет создан ZIP с базой (db + wal + shm).\n" +
                            "Его можно отправить через Bluetooth/Wi-Fi/мессенджер.\n\n" +
                            "Импорт на другом устройстве перезапишет данные там."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBackupBusy,
                    onClick = {
                        scope.launch {
                            isBackupBusy = true
                            error = null
                            try {
                                val zip = backup.exportZip()
                                shareZip(ctx, zip)
                                showExportDialog = false
                            } catch (t: Throwable) {
                                error = t.message ?: "Ошибка экспорта"
                            } finally {
                                isBackupBusy = false
                            }
                        }
                    }
                ) { Text("Создать и поделиться") }
            },
            dismissButton = {
                TextButton(enabled = !isBackupBusy, onClick = { showExportDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // ======= Диалог импорта =======
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBackupBusy) showImportDialog = false },
            title = { Text("Импорт базы данных") },
            text = {
                Text(
                    "ВНИМАНИЕ: Импорт полностью перезапишет данные на этом устройстве.\n\n" +
                            "Выбери ZIP, который был создан экспортом.\n" +
                            "После импорта приложение перезапустится."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isBackupBusy,
                    onClick = {
                        showImportDialog = false
                        pickZip.launch(arrayOf("application/zip", "application/octet-stream"))
                    }
                ) { Text("Выбрать ZIP и импортировать") }
            },
            dismissButton = {
                TextButton(enabled = !isBackupBusy, onClick = { showImportDialog = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    // ======= UI (✅ прокрутка) =======
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("PDF отчёты") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    TextButton(onClick = { reportVm.refresh() }) { Text("Обновить") }
                    TextButton(
                        enabled = !isGenerating && !isBackupBusy,
                        onClick = { onOpenPreview(PdfMode.STOCK.id, 0L, 0L, "Склад сейчас") }
                    ) { Text("На складе сейчас") }
                }
            )
        }
    ) { padding ->
        val scroll = rememberScrollState()

        Column(
            Modifier
                .padding(padding)
                .verticalScroll(scroll)
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text("Дата отчёта от: $releaseStr", color = Color.White)

            if (isGenerating || isBackupBusy) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp))
                    Text(if (isGenerating) "Генерация PDF…" else "Операция с базой…")
                }
            }

            val actions = remember(releaseStr, isGenerating, isBackupBusy) {
                listOf(
                    PdfAction(
                        title = "Весь период",
                        subtitle = "с $releaseStr",
                        enabled = !isGenerating && !isBackupBusy
                    ) {
                        onOpenPreview("sales", releaseMs, now, "За весь период (с $releaseStr)")
                    },
                    PdfAction(
                        title = "Сегодня",
                        subtitle = "продажи",
                        enabled = !isGenerating && !isBackupBusy,
                        isAccent = true
                    ) {
                        val from = startOfTodayMs()
                        val to = System.currentTimeMillis()
                        onOpenPreview("sales", from, to, "Продажи за сегодня")
                    }
                )
            }

            val rangedActions = remember(now, isGenerating, isBackupBusy) {
                fun add(days: Int, label: String): PdfAction {
                    return PdfAction(
                        title = label,
                        subtitle = "$days дней",
                        enabled = !isGenerating && !isBackupBusy
                    ) {
                        val (from, to) = lastDays(days)
                        onOpenPreview(
                            "sales",
                            from,
                            to,
                            "$label: ${dayFmt.format(Date(from))} — ${dayFmt.format(Date(to))}"
                        )
                    }
                }

                listOf(
                    add(7, "Неделя"),
                    add(14, "2 недели"),
                    add(21, "3 недели"),
                    add(30, "Месяц"),
                    add(60, "2 месяца"),
                    add(90, "3 месяца")
                )
            }

            PdfActionGrid(
                actions = actions + rangedActions,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, color = Color.White)

            Text("Перенос данных", color = Color.White)

            Button(
                onClick = { showExportDialog = true },
                enabled = !isGenerating && !isBackupBusy && !isRestricted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Экспорт базы (создать ZIP и поделиться)")
            }

            Button(
                onClick = { showImportDialog = true },
                enabled = !isGenerating && !isBackupBusy && !isRestricted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Импорт базы (выбрать ZIP и восстановить)")
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun releaseStartMs(): Long =
    Calendar.getInstance().apply {
        set(2026, Calendar.JANUARY, 20, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private data class PdfAction(
    val title: String,
    val subtitle: String? = null,
    val enabled: Boolean = true,
    val isAccent: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun PdfActionGrid(
    actions: List<PdfAction>,
    modifier: Modifier = Modifier
) {
    // 2 колонки, компактно и красиво
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        actions.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { a ->
                    GlassActionButton(
                        title = a.title,
                        subtitle = a.subtitle,
                        enabled = a.enabled,
                        accent = a.isAccent,
                        onClick = a.onClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GlassActionButton(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    accent: Boolean = false,
    onClick: () -> Unit,

) {
    val orange = Color(0xFFFC754B)

    val bg = MaterialTheme.colorScheme.surface.copy(alpha = if (accent) 0.82f else 0.72f)
    val border = (if (accent) orange else MaterialTheme.colorScheme.onSurfaceVariant)
        .copy(alpha = if (accent) 0.55f else 0.25f)

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = bg,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .heightIn(min = 54.dp)
    ) {
        Column(
            Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (accent) orange else MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun shareZip(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/zip"             // ← просто присваивание через apply
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться"))
}

private fun copyUriToCache(context: Context, uri: Uri): File {
    val outFile = File(context.cacheDir,  "restore.zip")
    context.contentResolver.openInputStream(uri).use { input ->
        requireNotNull(input) { "Не удалось открыть файл" }
        FileOutputStream(outFile).use { output -> input.copyTo(output) }
    }
    return outFile
}

private fun restartApp(context: Context) {
    val pm = context.packageManager
    val intent = pm.getLaunchIntentForPackage(context.packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(intent)
    Process.killProcess(Process.myPid())
}
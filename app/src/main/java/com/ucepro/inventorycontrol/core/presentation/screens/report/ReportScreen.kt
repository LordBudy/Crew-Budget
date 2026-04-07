package com.ucepro.inventorycontrol.core.presentation.screens.report

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import com.ucepro.inventorycontrol.core.pdf.FinanceOnlyPdf
import com.ucepro.inventorycontrol.core.pdf.sharePdf
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.DecimalFormat

private val moneyFmt = DecimalFormat("#,##0.00")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(vm: ReportViewModel) {

    val accessManager: AccessManager = koinInject()
    val isRestricted = accessManager.isRestricted()

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val financePdf: FinanceOnlyPdf = koinInject()

    val state by vm.state.collectAsState()

    LaunchedEffect(Unit) { vm.refresh() }

    // --- редактирование "Выделено средств" ---
    var showEditAllocated by remember { mutableStateOf(false) }
    var allocatedText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    if (localError != null) {
        AlertDialog(
            onDismissRequest = { localError = null },
            confirmButton = { TextButton(onClick = { localError = null }) { Text("ОК") } },
            title = { Text("Ошибка") },
            text = { Text(localError ?: "") }
        )
    }

    if (showEditAllocated) {
        AlertDialog(
            onDismissRequest = { showEditAllocated = false },
            title = { Text("Изменить выделенные средства") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = allocatedText,
                        onValueChange = { allocatedText = it },
                        singleLine = true,
                        label = { Text("Сумма") }
                    )
                    Text(
                        "Это значение заменит текущее «Выделено средств».",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = allocatedText.trim().replace(",", ".").toDoubleOrNull()
                    if (v == null || v < 0.0) {
                        localError = "Введите корректную сумму (>= 0)"
                        return@TextButton
                    }
                    vm.setAllocatedTotal(v)
                    showEditAllocated = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showEditAllocated = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Финансовый отчет") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    TextButton(onClick = { vm.refresh() }) { Text("Обновить") }
                    TextButton(onClick = {
                        scope.launch {
                            val fresh = vm.computeNow()
                            val salaryLines = vm.getSalaryLines()
                            val file = financePdf.generate(ctx, "Финансовый отчёт", fresh)
                            sharePdf(ctx, file)
                        }
                    }) { Text("PDF") }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Итоги за весь период",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.Green)


            // ✅ кликабельная строка "Выделено средств"

            ReportRow(
                label = "ВЫДЕЛЕНО НА РАЗВИТИЕ",
                value = moneyFmt.format(state.allocatedTotal),
                accentLabel = true,
                onClick = if (isRestricted) null else {
                    {
                        allocatedText = state.allocatedTotal.toString()
                        showEditAllocated = true
                    }
                }
            )
            ReportRow(
                "Сумма (выделено + прибыль + неучтёнка)",
                moneyFmt.format(state.capitalAdjusted)
            )
            ReportRow(
                label = "Внереализационный доход 'неучтенка' (средства не тратились на закупку)",
                value = moneyFmt.format(state.unaccountedCogs),
                highlightRed = state.unaccountedCogs > 0
            )

            HorizontalDivider(Modifier, DividerDefaults.Thickness, color = Color.White)

            ReportRow("Себестоимость материала на складе", moneyFmt.format(state.materialNow))

            HorizontalDivider(Modifier, DividerDefaults.Thickness, color = Color.White)

            ReportRow("Свободные средства в кассе", moneyFmt.format(state.cashOnHand))

            HorizontalDivider(Modifier, DividerDefaults.Thickness, color = Color.White)

            // зарплата — показываем только если есть выплаты
            if (state.totalSalaryPaid > 0.0) {
                ReportRow(
                    label        = "Выплачено из кассы (З/П)",
                    value        = moneyFmt.format(state.totalSalaryPaid),
                    highlightRed = true,
                )
            }
            if (state.debt > 0) {
                ReportRow("Долг", moneyFmt.format(state.debt), highlightRed = true)
            }
        }
    }
}

@Composable
private fun ReportRow(
    label: String,
    value: String,
    accentLabel: Boolean = false,
    highlightRed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val labelClr = if (accentLabel)  AppColors.Orange else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier
                .clickable { onClick() } else Modifier),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {

        Text(
            text = label,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = labelClr
        )

        Text(
            text = value,
            modifier = Modifier.widthIn(min = 90.dp, max = 140.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            color = if (highlightRed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
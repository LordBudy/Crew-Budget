package com.ucepro.inventorycontrol.core.presentation.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.DecimalFormat
private val moneyFmt = DecimalFormat("#,##0.00")
private val numFmt = DecimalFormat("#,##0.##")
@Composable
fun SellDialog(
    productName: String,
    purchasePrice: Double,
    defaultMarkupPercent: Double,
    onDismiss: () -> Unit,
    onSell: (qty: Int?, markup: Double?) -> Unit
) {
    var qtyText by remember { mutableStateOf("") }
    var markupText by remember { mutableStateOf("") }

    // Показывать ошибки только после попытки продажи
    var triedSubmit by remember { mutableStateOf(false) }

    val qty = qtyText.toIntOrNull()
    val markupPreview = markupText.toDoubleOrNull() ?: defaultMarkupPercent

    // ✅ ПРОИЗВЕДЕНИЕ: себестоимость * количество * процент
    // процент берём введённый или дефолтный
    val productPreview =
        if (qty != null && qty > 0)
            purchasePrice * (1.0 + (markupPreview / 100.0)) * qty
        else 0.0

    val qtyError: String? = when {
        !triedSubmit -> null
        qtyText.isBlank() -> "Введите количество"
        qty == null -> "Некорректное число"
        qty <= 0 -> "Количество должно быть больше 0"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Продать: $productName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { newValue ->
                        // оставляем только цифры
                        qtyText = newValue.filter { it.isDigit() }
                        // если пользователь правит — можно сразу “снимать” ошибку
                        if (triedSubmit) triedSubmit = false
                    },
                    label = { Text("Количество") },
                    singleLine = true,
                    isError = qtyError != null,
                    supportingText = {
                        if (qtyError != null) Text(qtyError)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = markupText,
                    onValueChange = { markupText = it.replace(',', '.') },
                    label = { Text("Процент наценки (необяз.)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                // ✅  поле: произведение
                OutlinedTextField(
                    value = if (qty != null && qty > 0) moneyFmt.format(productPreview) else "—",
                    onValueChange = {},
                    label = { Text("Произведение (себест + % × кол-в)") },
                    singleLine = true,
                    readOnly = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Используется процент: ${numFmt.format(markupPreview)}" +
                            if (markupText.isBlank()) " (по умолчанию)" else " (введённый)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            val canSubmit = (qty != null && qty > 0)
            TextButton(
                enabled = canSubmit,
                onClick = {
                    triedSubmit = true
                    // финальная проверка, чтобы точно не закрывать при ошибке
                    if (qty == null || qty <= 0) return@TextButton

                    val markupVal = markupText.toDoubleOrNull() // null => дефолт в репозитории
                    onSell(qty, markupVal)
                    onDismiss() // ✅ закрываем только при успехе
                }
            ) { Text("Продать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
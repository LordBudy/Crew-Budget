package com.ucepro.inventorycontrol.core.presentation.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun EditProductDialog(
    initialName: String,
    initialPercent: Double,
    initialPurchasedQty: Int,
    onDismiss: () -> Unit,
    onSave: (newName: String, newPercent: Double?, newPurchasedQty: Int?) -> Unit
) {
    var nameText by remember { mutableStateOf(initialName) }
    var percentText by remember { mutableStateOf(initialPercent.toString()) }
    var purchasedText by remember { mutableStateOf(initialPurchasedQty.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Редактировать товар") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it.replace(',', '.') },
                    label = { Text("Процент наценки (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = purchasedText,
                    onValueChange = { purchasedText = it.filter(Char::isDigit) },
                    label = { Text("Количество закупленного (всего)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Остаток пересчитается как: закуплено − продано. Закуплено не может быть меньше проданного.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val newName = nameText.trim()
                val newPercent = percentText.trim().toDoubleOrNull()
                val newPurchased = purchasedText.trim().toIntOrNull()

                // базовая валидация ввода (чтобы не закрывать зря)
                if (newName.isEmpty()) return@TextButton
                if (newPercent == null || newPercent < 0.0) return@TextButton
                if (newPurchased == null || newPurchased < 0) return@TextButton

                onSave(newName, newPercent, newPurchased)
                onDismiss()
            }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
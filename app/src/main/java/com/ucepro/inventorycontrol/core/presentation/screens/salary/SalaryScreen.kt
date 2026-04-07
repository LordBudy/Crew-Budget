package com.ucepro.inventorycontrol.core.presentation.screens.salary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import com.ucepro.inventorycontrol.core.presentation.screens.title.rememberMoneyFormatter
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalaryScreen(
    vm: SalaryViewModel,
    onBack: () -> Unit,
) {
    val state   by vm.state.collectAsState()
    val moneyFmt = rememberMoneyFormatter()
    val dateFmt  = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    var showAddDialog by remember { mutableStateOf(false) }
    var amountInput   by remember { mutableStateOf("") }
    var commentInput  by remember { mutableStateOf("") }
    var deleteTarget  by remember { mutableStateOf<SalaryEntity?>(null) }

    // Диалог добавления выплаты
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                amountInput   = ""
                commentInput  = ""
                vm.clearError()
            },
            title   = { Text("Новая выплата") },
            text    = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value         = amountInput,
                        onValueChange = { amountInput = it },
                        label         = { Text("Сумма, ₽") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine    = true,
                        modifier      = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value         = commentInput,
                        onValueChange = { commentInput = it },
                        label         = { Text("Комментарий") },
                        singleLine    = false,
                        maxLines      = 3,
                        modifier      = Modifier.fillMaxWidth(),
                    )
                    if (state.error != null) {
                        Text(
                            text  = state.error ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.addPayment(amountInput, commentInput)
                        if (state.error == null) {
                            showAddDialog = false
                            amountInput   = ""
                            commentInput  = ""
                        }
                    }
                ) { Text("Добавить") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        amountInput   = ""
                        commentInput  = ""
                        vm.clearError()
                    }
                ) { Text("Отмена") }
            }
        )
    }

    // Диалог подтверждения удаления
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title   = { Text("Удалить выплату?") },
            text    = {
                Text(
                    "Выплата на сумму ${moneyFmt.format(target.amount)}₽\n" +
                            "(${target.comment.ifBlank { "без комментария" }})\n\n" +
                            "Это действие нельзя отменить."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!state.isRestricted) {
                            vm.deletePayment(target.id)
                        }
                        deleteTarget = null
                    }
                ) {
                    Text("Удалить", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Выплаты З/П") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (!state.isRestricted) {
                        showAddDialog = true
                    }
                },
                containerColor = if (state.isRestricted)
                    MaterialTheme.colorScheme.surfaceVariant
                else
                    AppColors.Indigo,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Добавить выплату")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {

            //  Итоговая карточка
            Spacer(Modifier.height(12.dp))
            Card(
                modifier  = Modifier.fillMaxWidth(),
                colors    = CardDefaults.cardColors(containerColor = AppColors.Surface),
                shape     = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Row(
                    modifier              = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment     = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text  = "Итого выплачено",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.6f),
                        )
                        Text(
                            text  = "${moneyFmt.format(state.totalPaid)}₽",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = AppColors.Red,
                        )
                    }
                    Text(
                        text  = "${state.payments.size} записей",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.45f),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // --- Список ---
            if (state.payments.isEmpty()) {
                Box(
                    modifier          = Modifier.fillMaxSize(),
                    contentAlignment  = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text  = "Выплат пока нет",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.55f),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text  = "Нажмите + чтобы добавить",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.35f),
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding      = PaddingValues(bottom = 80.dp), // отступ под FAB
                ) {
                    items(
                        items = state.payments,
                        key   = { it.id },
                    ) { payment ->
                        SalaryPaymentCard(
                            payment  = payment,
                            moneyFmt = moneyFmt,
                            dateFmt  = dateFmt,
                            onDelete = {
                                if (!state.isRestricted) {
                                    deleteTarget = payment
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
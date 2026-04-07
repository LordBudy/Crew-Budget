package com.ucepro.inventorycontrol.core.presentation.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.dialogs.EditProductDialog
import com.ucepro.inventorycontrol.core.presentation.dialogs.SellDialog
import java.text.DecimalFormat

private val moneyFmt = DecimalFormat("#,##0.00")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    vm: DetailViewModel,
    onBack: () -> Unit
) {
    val product by vm.product.collectAsState()
    val stats by vm.stats.collectAsState()
    val error by vm.error.collectAsState()
    val hasSales by vm.hasSales.collectAsState()

    var showSell by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showSell) {
        SellDialog(
            productName = product?.name ?: "",
            purchasePrice = stats.purchasePrice,
            defaultMarkupPercent = stats.defaultMarkup,
            onDismiss = { showSell = false },
            onSell = { qty, markup ->
                vm.sell(qty, markup)
            }
        )
    }

    if (error != null) {
        AlertDialog(
            onDismissRequest = { vm.clearError() },
            confirmButton = { TextButton(onClick = { vm.clearError() }) { Text("ОК") } },
            title = { Text("Ошибка") },
            text = { Text(error ?: "") }
        )
    }

    if (showEdit) {
        EditProductDialog(
            initialName = product?.name ?: "",
            initialPercent = product?.defaultMarkupPercent ?: 0.0,
            initialPurchasedQty = product?.purchasedQtyTotal ?: 0,
            onDismiss = { showEdit = false },
            onSave = { name, percent, purchased ->
                vm.updateProduct(name, percent, purchased)
            }
        )
    }
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Удалить товар?") },
            text = { Text("Товар и все его продажи будут удалены безвозвратно.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    vm.deleteProduct { onBack() }
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Отмена") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(product?.name ?: "Детали") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    TextButton(onClick = { vm.archiveOrUnarchive() }) {
                        Text(if (product?.isArchived == true) "Из архива" else "В архив")
                    }
                    TextButton(onClick = { showDeleteConfirm = true }) { Text("Удалить") }
                }
            )
        },
        floatingActionButton = {
            val canSell = (product?.stockQty ?: 0) > 0
            FloatingActionButton(
                onClick = { if (canSell) showSell = true },
                modifier = Modifier
                    .alpha(if (canSell) 1f else 0.4f)
                    .then(if (!canSell) Modifier.semantics { disabled() } else Modifier),
                containerColor = if (canSell)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (canSell)
                    MaterialTheme.colorScheme.onPrimary
                else
                    MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Text("Продать")
            }
        }
    ) { padding ->
        val p = product
        if (p == null) {
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Загрузка...")
            }
            return@Scaffold
        }

        val salePriceDefault = stats.purchasePrice * (1.0 + stats.defaultMarkup / 100.0)
        val orange = Color(0xFFFC754B)
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),


            ) {
            Text(
                "Показатели",
                style = MaterialTheme.typography.titleLarge,
                color = orange,
                fontWeight = FontWeight.SemiBold
            )

            StatRow("Закуплено", "${stats.purchasedTotal}")
            StatRow("Остаток на складе", "${stats.stockQty}", highlightRed = stats.stockQty <= 5)
            StatRow("Себестоимость (за 1)", moneyFmt.format(stats.purchasePrice))
            StatRow(
                "Наценка по умолчанию ",
                "${DecimalFormat("#,##0.##").format(stats.defaultMarkup)}%"
            )
            StatRow("Стоимость с наценкой (по умолч.)", moneyFmt.format(salePriceDefault))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { showEdit = true }) {
                    Text("Редактировать")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = { vm.undoLastSale() },
                    enabled = hasSales
                ) {
                    Text("Отменить последнюю продажу")
                }
            }
            HorizontalDivider(Modifier, DividerDefaults.Thickness, color = Color.White)

            StatRow("Продано за весь период (шт)", "${stats.soldQtyTotal}")
            StatRow("Общая сумма (выручка)", moneyFmt.format(stats.revenueTotal))
            StatRow("Чистая прибыль", moneyFmt.format(stats.profitTotal))
            StatRow("Учет вложений", if (p.excludeFromInvested) "Не учитывается" else "Учитывается")
        }
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    highlightRed: Boolean = false,
    labelColor: Color = Color.White,
    valueColor: Color = Color.White
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label,
            color = labelColor)
        Text(
            value,
            color = if (highlightRed) MaterialTheme.colorScheme.error else  valueColor,
            fontWeight = FontWeight.Medium
        )
    }
}

package com.ucepro.inventorycontrol.core.presentation.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.domain.manager.AccessManager
import com.ucepro.inventorycontrol.core.presentation.dialogs.AddProductDialog
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import org.koin.compose.koinInject
import java.text.DecimalFormat

private val moneyFmt = DecimalFormat("#,##0.00")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    vm: MainViewModel,
    onOpenArchive: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onOpenDashboard: () -> Unit          // ← кнопка "Главная"
) {
    val accessManager: AccessManager = koinInject()
    val isRestricted = accessManager.isRestricted()

    val products by vm.products.collectAsState()
    val error by vm.error.collectAsState()

    var showAdd by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }

    if (showAdd) {
        AddProductDialog(
            onDismiss = { showAdd = false },
            onSave = { name, qty, price, markup, exclude ->
                vm.addProduct(name, qty, price, markup, exclude)
            }
        )
    }

    // Диалог быстрого поиска
    if (showSearch) {
        QuickSearchDialog(
            products = products,
            isRestricted = isRestricted,
            onDismiss = { showSearch = false },
            onOpenDetails = { id ->
                showSearch = false
                onOpenDetails(id)
            }
        )
    }

    if (error != null) {
        AlertDialog(
            onDismissRequest = { vm.clearError() },
            confirmButton = {
                TextButton(onClick = { vm.clearError() }) { Text("ОК") }
            },
            title = { Text("Ошибка") },
            text = { Text(error ?: "") }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Text(
                        text = "Товары",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onOpenDashboard) {
                        Text(
                            text = "Главная",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    // Иконка поиска
                    IconButton(onClick = { showSearch = true }) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Поиск",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            if (!isRestricted) {
                                showAdd = true
                            }
                        },
                        enabled = !isRestricted
                    ) {
                        Text("+ Добавить")
                    }
                    TextButton(
                        onClick = {
                            if (!isRestricted) {
                                onOpenArchive()
                            }
                        },
                        enabled = !isRestricted
                    ) {
                        Text("Архив")
                    }
                }
            )
        }
    ) { padding ->
        if (products.isEmpty()) {
            Box(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Список пуст. Нажми «+ Добавить».")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(products) { index, p ->
                    ProductRow(
                        index = index,
                        product = p,
                        isRestricted = isRestricted,
                        onClick = {
                            if (!isRestricted) {
                                onOpenDetails(p.id)
                            }
                        },
                        onArchive = {
                            if (!isRestricted) {
                                vm.archive(p)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickSearchDialog(
    products: List<ProductEntity>,
    isRestricted: Boolean,
    onDismiss: () -> Unit,
    onOpenDetails: (Long) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(products, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) products
        else products.filter { it.name.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable { onDismiss() }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.75f)
                    .align(Alignment.Center)
                    .clickable { /* не закрывать при клике на карточку */ },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = AppColors.Surface.copy(alpha = 0.97f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Быстрый поиск",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Название товара...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppColors.Indigo,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = AppColors.Indigo,
                            focusedPlaceholderColor = Color.White.copy(alpha = 0.4f),
                            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.4f)
                        )
                    )

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Ничего не найдено",
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(filtered) { _, p ->
                                val salePrice =
                                    p.purchasePrice * (1.0 + p.defaultMarkupPercent / 100.0)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (!isRestricted) {
                                                onOpenDetails(p.id)
                                            }
                                        }
                                        .background(
                                            Color.White.copy(alpha = 0.07f),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Остаток: ${p.stockQty}  •  ${
                                                moneyFmt.format(
                                                    salePrice
                                                )
                                            }₽",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (p.stockQty <= 3)
                                                AppColors.Chart.Amber
                                            else
                                                Color.White.copy(alpha = 0.55f)
                                        )
                                    }
                                    Text(
                                        text = "→",
                                        color =  AppColors.Indigo,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductRow(
    index: Int,
    product: ProductEntity,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onArchive: () -> Unit
) {
    val salePrice = product.purchasePrice * (1.0 + product.defaultMarkupPercent / 100.0)
    val lowStock = product.stockQty <= 5

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = !isRestricted
            ) {
                onClick()
            }
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = "${index + 1}. ${product.name}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(5.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
            Spacer(Modifier.height(5.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Остаток: ${product.stockQty}",
                    color = if (lowStock) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Наценка: ${product.defaultMarkupPercent}%  •  ${
                        moneyFmt.format(
                            salePrice
                        )
                    }₽",
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}
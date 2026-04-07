package com.ucepro.inventorycontrol.core.presentation.screens.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.data.db.model.ProductEntity
import com.ucepro.inventorycontrol.core.data.repository.InventoryRepository
import com.ucepro.inventorycontrol.core.pdf.PdfMode
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.text.DecimalFormat

private val moneyFmt = DecimalFormat("#,##0.00")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    onBack: () -> Unit,
    onOpenDetails: (Long) -> Unit,
    onOpenPreview: (modeRaw: String, from: Long, to: Long, title: String) -> Unit
) {
    val repo: InventoryRepository = koinInject()
    val archived by repo.observeArchivedProducts().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Архив") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Назад") } },
                actions = {
                    // ✅ Открываем предпросмотр PDF архива
                    TextButton(onClick = {
                        onOpenPreview(PdfMode.ARCHIVE.id, 0L, 0L, "Архивные товары")
                    }) { Text("Отчёт") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        if (archived.isEmpty()) {
            Box(
                Modifier.padding(padding).fillMaxSize(),
                contentAlignment = Alignment.Center
            ) { Text("Архив пуст.") }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(archived) { index, p ->
                    ArchiveRow(
                        index = index,
                        product = p,
                        onClick = { onOpenDetails(p.id) },
                        onRestore = { scope.launch { repo.unarchive(p) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchiveRow(
    index: Int,
    product: ProductEntity,
    onClick: () -> Unit,
    onRestore: () -> Unit
) {
    val salePrice = product.purchasePrice * (1.0 + product.defaultMarkupPercent / 100.0)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(12.dp)) {

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${index + 1}. ${product.name}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    color = Color.White
                )

                TextButton(onClick = onRestore) {
                    Text("Восстановить", color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Остаток: ${product.stockQty}",
                    color = Color.White.copy(alpha = 0.90f)
                )
                Text(
                    text = "Наценка: ${product.defaultMarkupPercent}%  Цена: ${moneyFmt.format(salePrice)}",
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}

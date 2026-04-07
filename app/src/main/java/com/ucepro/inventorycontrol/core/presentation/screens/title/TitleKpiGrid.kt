package com.ucepro.inventorycontrol.core.presentation.screens.title


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors

@Composable
fun TitleKpiGrid(
    totalItems:    Int,
    lowStockItems: List<String>,
    salesToday:    Long,
    profitToday:   Double,
    onSalesClick:  () -> Unit,
    modifier:      Modifier = Modifier,
) {

    val moneyFmt = rememberMoneyFormatter()

    Column(
        modifier            = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleKpiCard(
                modifier    = Modifier.weight(1f),
                title       = "На складе",
                value       = totalItems.toString(),
                hint        = "активных товаров",
                accentColor =  AppColors.Indigo,
            )
            LowStockCard(
                modifier = Modifier.weight(1f),
                items    = lowStockItems,
            )
        }

        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TitleKpiCard(
                modifier    = Modifier
                    .weight(1f)
                    .clickable { onSalesClick() },
                title       = "Продано сегодня",
                value       = salesToday.toString(),
                hint        = "позиций  •  → PDF",
                accentColor = AppColors.SkyBlue,
            )
            TitleKpiCard(
                modifier    = Modifier.weight(1f),
                title       = "Прибыль сегодня",
                value       = "${moneyFmt.format(profitToday)}₽",
                hint        = "обновляется авто",
                accentColor =  AppColors.Green,
            )
        }
    }
}

// ---- приватный компонент --------------------------------------------------

@Composable
private fun LowStockCard(
    items:    List<String>,
    modifier: Modifier = Modifier,
) {
    val accentColor = if (items.isEmpty()) AppColors.Amber else AppColors.Surface

    Card(
        modifier  = modifier,
        colors    = CardDefaults.cardColors(containerColor = AppColors.Surface),
        shape     = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accentColor)
            )
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text  = "Низкий остаток",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.6f),
                )
                if (items.isEmpty()) {
                    Text(
                        text  = "Всё ок",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                } else {
                    Text(
                        text  = items.size.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    items.take(3).forEach { name ->
                        Text(
                            text     = "• $name",
                            style    = MaterialTheme.typography.bodySmall,
                            color    = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (items.size > 3) {
                        Text(
                            text  = "и ещё ${items.size - 3}...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.45f),
                        )
                    }
                }
            }
        }
    }
}
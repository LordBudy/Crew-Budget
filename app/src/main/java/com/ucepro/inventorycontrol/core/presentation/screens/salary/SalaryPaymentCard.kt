package com.ucepro.inventorycontrol.core.presentation.screens.salary

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.data.db.model.SalaryEntity
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun SalaryPaymentCard(
    payment: SalaryEntity,
    moneyFmt: java.text.NumberFormat,
    dateFmt: SimpleDateFormat,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${moneyFmt.format(payment.amount)}₽",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AppColors.Red,
                )
                if (payment.comment.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = payment.comment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dateFmt.format(Date(payment.createdAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.4f),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить",
                    tint = Color.White.copy(alpha = 0.4f),
                )
            }
        }
    }
}
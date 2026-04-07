package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors

@Composable
fun TitleQuickActions(
    onOpenProducts: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReport: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onOpenProducts,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Indigo)
        ) { Text("Товары") }

        Button(
            onClick = onOpenAnalytics,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor =  AppColors.SkyBlue)
        ) { Text("Аналитика") }

        Button(
            onClick = onOpenReport,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor =  AppColors.Green)
        ) { Text("Отчёт") }
    }
}
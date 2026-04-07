package com.ucepro.inventorycontrol.core.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors

// Нижняя навигационная панель приложения

@Composable
fun AppBottomBar(
    visible: Boolean,
    isMainSelected: Boolean,
    isReportSelected: Boolean,
    isPdfSelected: Boolean,
    isSettingsSelected: Boolean,
    isAnalyticsSelected: Boolean,
    onMainClick: () -> Unit,
    onReportClick: () -> Unit,
    onPdfClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAnalyticsClick: () -> Unit,
) {
    if (!visible) return

    val itemColors = NavigationBarItemDefaults.colors(
        selectedTextColor = AppColors.Orange,
        selectedIconColor = AppColors.Orange,
        indicatorColor = AppColors.Orange.copy(alpha = 0.18f),
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = isMainSelected,
            onClick = onMainClick,
            label = { Text("Товар") },
            icon = {},                  // TODO: добавить иконки
            colors = itemColors,
        )
        NavigationBarItem(
            selected = isReportSelected,
            onClick = onReportClick,
            label = { Text("Фин.отчет") },
            icon = {},
            colors = itemColors,
        )
        NavigationBarItem(
            selected = isPdfSelected,
            onClick = onPdfClick,
            label = { Text("PDF") },
            icon = {},
            colors = itemColors,
        )
        NavigationBarItem(
            selected = isSettingsSelected,
            onClick = onSettingsClick,
            label = { Text("Настройки") },
            icon = {},
            colors = itemColors,
        )
        NavigationBarItem(
            selected = isAnalyticsSelected,
            onClick = onAnalyticsClick,
            label = { Text("График") },
            icon = {},
            colors = itemColors,
        )
    }
}
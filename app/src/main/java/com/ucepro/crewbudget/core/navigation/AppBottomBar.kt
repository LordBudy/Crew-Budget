package com.ucepro.crewbudget.core.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.ucepro.crewbudget.core.presentation.ui.theme.AppColors

// Нижняя навигационная панель приложения

@Composable
fun AppBottomBar(
    isMainSelected: Boolean,
    isArchiveSelected: Boolean,
    onMainClick: () -> Unit,
    onArchiveClick: () -> Unit,

) {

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
            label = { Text("Заметки") },
            icon = {},                  // TODO: добавить иконки
            colors = itemColors,
        )
        NavigationBarItem(
            selected = isArchiveSelected,
            onClick = onArchiveClick,
            label = { Text("Архив") },
            icon = {},
            colors = itemColors,
        )
    }
}
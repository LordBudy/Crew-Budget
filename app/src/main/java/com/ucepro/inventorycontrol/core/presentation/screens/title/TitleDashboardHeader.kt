package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors


@Composable
fun TitleDashboardHeader(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(
                    listOf(
                        AppColors.Indigo.copy(alpha = 0.25f),
                        Color.Transparent,
                    )
                ),
                shape = RoundedCornerShape(18.dp),
            )
            .padding(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text  = "Учёт товаров",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Text(
                text  = "Сводка по складу и продажам",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text  = "● Сегодня",
                style = MaterialTheme.typography.labelLarge,
                color = AppColors.Green
            )
        }
    }
}
package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun TitleFinanceCard(
    modifier: Modifier = Modifier,
    report: ReportUiState,
    totalSalaryPaid: Double = 0.0,
    onOpenSalary: () -> Unit = {},
) {
    val moneyFmt = rememberMoneyFormatter()

    Card(
        modifier  = modifier.fillMaxWidth(),
        colors    = CardDefaults.cardColors(containerColor = AppColors.Surface),
        shape     = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Column(
            modifier            = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            //   заголовок
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 20.dp)
                        .background(AppColors.Indigo, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text  = "Финансы",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            FinanceRow(
                label       = "Прибыль за весь период",
                value       = "${moneyFmt.format(report.profitAdjusted)}₽",
                accentColor = AppColors.Amber,
            )
            FinanceRow(
                label       = "Валовый оборот",
                value       = "${moneyFmt.format(report.capitalAdjusted)}₽",
                accentColor = AppColors.SkyBlue,
            )
            FinanceRow(
                label       = "Свободные средства",
                value       = "${moneyFmt.format(report.cashOnHand)}₽",
                accentColor = AppColors.Green,
                hint        = "деньги на руках",
            )

            //   кликабельная строка зарплаты
            FinanceRow(
                label       = "Выплачено средств",
                value       = "${moneyFmt.format(totalSalaryPaid)}₽",
                accentColor = AppColors.Red,
                hint        = "З/П  •  нажмите для деталей →",
                onClick     = onOpenSalary,
            )
        }
    }
}

//  приватные компоненты

@Composable
private fun FinanceRow(
    label:       String,
    value:       String,
    accentColor: Color,
    hint:        String?  = null,
    onClick:     (() -> Unit)? = null,   // ← новый опциональный параметр
) {
    val rowModifier = if (onClick != null)
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    else
        Modifier.fillMaxWidth()

    Column(modifier = rowModifier) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(accentColor, RoundedCornerShape(4.dp))
                )
                Text(
                    text  = label,
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text  = value,
                color = accentColor,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        if (hint != null) {
            Text(
                text     = hint,
                color    = if (onClick != null)
                    accentColor.copy(alpha = 0.6f)  // подсказка кликабельной строки
                else
                    Color.White.copy(alpha = 0.4f),
                style    = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp),
            )
        }
    }
}

//  хелпер

@Composable
fun rememberMoneyFormatter(): NumberFormat =
    androidx.compose.runtime.remember {
        NumberFormat.getNumberInstance(Locale("ru", "RU")).apply {
            maximumFractionDigits = 0
        }
    }
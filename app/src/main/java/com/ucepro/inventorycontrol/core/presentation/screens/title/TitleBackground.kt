package com.ucepro.inventorycontrol.core.presentation.screens.title

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush

import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors

@Composable
fun TitleBackground(
    modifier: Modifier = Modifier,
    content:  @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to  AppColors.NavyDark,
                        0.4f to AppColors.NavyPurple,
                        1.0f to  AppColors.NavyDark
                    )
                )
            ),
        content = content,
    )
}
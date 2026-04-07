package com.ucepro.inventorycontrol.core.presentation.ui.theme


import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@Composable
fun AppBackground(
    content: @Composable () -> Unit,
) {
    val bg = Brush.linearGradient(
        colors = listOf(
            AppColors.Splash.VortexDark,
            AppColors.Splash.RingDark,
            AppColors.SkyBlue.copy(alpha = 0.38f),
            AppColors.GrassGreen.copy(alpha = 0.30f),
        ),
        start = Offset(0f, 0f),
        end   = Offset.Infinite,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Theme.Dark.background)
            .background(bg)
            .drawBehind {
                val w = size.width
                val h = size.height

                drawCircle(
                    color  = AppColors.SkyBlue.copy(alpha = 0.20f),
                    radius = w * 0.70f,
                    center = Offset(w * 0.15f, h * 0.10f),
                )
                drawCircle(
                    color  = AppColors.GrassGreen.copy(alpha = 0.16f),
                    radius = w * 0.75f,
                    center = Offset(w * 0.90f, h * 0.20f),
                )
                drawCircle(
                    color  = AppColors.SkyBlue.copy(alpha = 0.12f),
                    radius = w * 0.95f,
                    center = Offset(w * 0.55f, h * 1.05f),
                )
            }
    ) {
        content()
    }
}

@Composable
fun AppRoot(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIndication provides ripple(),
    ) {
        content()
    }
}
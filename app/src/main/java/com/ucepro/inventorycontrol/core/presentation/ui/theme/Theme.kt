package com.ucepro.inventorycontrol.core.presentation.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun glassSurface(alpha: Float = 0.72f): Color =
    MaterialTheme.colorScheme.surface.copy(alpha = alpha)

@Composable
fun glassSurfaceStrong(alpha: Float = 0.85f): Color =
    MaterialTheme.colorScheme.surface.copy(alpha = alpha)

private val DarkColorScheme = darkColorScheme(
    primary   = AppColors.SkyBlue,
    secondary = AppColors.GrassGreen,
    tertiary  = AppColors.Cyan,

    background     = AppColors.Theme.Dark.background,
    surface        = AppColors.Theme.Dark.surface,
    surfaceVariant = AppColors.Theme.Dark.surfaceVariant,

    onBackground     = AppColors.Theme.Dark.onBackground,
    onSurface        = AppColors.Theme.Dark.onSurface,
    onSurfaceVariant = AppColors.Theme.Dark.onSurfaceVariant,

    onPrimary   = AppColors.Theme.Dark.onPrimary,
    onSecondary = AppColors.Theme.Dark.onPrimary,
    onTertiary  = AppColors.Theme.Dark.onPrimary,

    error   = AppColors.Theme.Dark.error,
    onError = Color.Black
)

private val LightColorScheme = lightColorScheme(
    primary   = AppColors.SkyBlue,
    secondary = AppColors.GrassGreen,
    tertiary  = AppColors.Cyan,

    background     = AppColors.Theme.Light.background,
    surface        = AppColors.Theme.Light.surface,
    surfaceVariant = AppColors.Theme.Light.surfaceVariant,

    onBackground     = AppColors.Theme.Light.onBackground,
    onSurface        = AppColors.Theme.Light.onSurface,
    onSurfaceVariant = AppColors.Theme.Light.onSurfaceVariant,

    onPrimary   = AppColors.Theme.Light.onPrimary,
    onSecondary = AppColors.Theme.Light.onPrimary,
    onTertiary  = AppColors.Theme.Light.onPrimary,

    error   = AppColors.Theme.Light.error,
    onError = Color.White
)

@Composable
fun InventoryControlTheme(
    darkTheme:    Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content,
    )
}
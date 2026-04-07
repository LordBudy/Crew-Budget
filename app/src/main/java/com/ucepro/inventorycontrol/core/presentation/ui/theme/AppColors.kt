package com.ucepro.inventorycontrol.core.presentation.ui.theme

import androidx.compose.ui.graphics.Color

object AppColors {

    // -------------------------------------------------------------------------
    // Бренд / акценты — главные цвета интерфейса
    // -------------------------------------------------------------------------

    /** Индиго — основной акцент UI: кнопки, BottomBar-индикатор, прогресс-бар */
    val Indigo     = Color(0xFF6366F1)

    /** Оранжевый — выбранный пункт BottomBar, акцент ReportScreen */
    val Orange     = Color(0xFFFC754B)

    /** Голубой — SkyBlue, акцент PDF-экрана, аналитики, KPI-карточки */
    val SkyBlue    = Color(0xFF0EA5E9)

    /** Циан — вторичный акцент, использован в AppBackground и Splash */
    val Cyan       = Color(0xFF38BDF8)

    /** Зелёный — прибыль сегодня, индикатор "Сегодня", активный статус */
    val Green      = Color(0xFF10B981)

    /** Трава-зелёный — тема secondary, акцент аналитики */
    val GrassGreen = Color(0xFF22C55E)

    /** Янтарный — низкий остаток, прибыль за период */
    val Amber      = Color(0xFFF59E0B)

    /** Красный — расходы З/П, ошибки */
    val Red        = Color(0xFFF52004)

    // -------------------------------------------------------------------------
    // Поверхности дашборда (тёмная тема дашборда — не зависит от MaterialTheme)
    // -------------------------------------------------------------------------

    /** Тёмный фон дашборда — крайние точки вертикального градиента */
    val NavyDark   = Color(0xFF0F172A)

    /** Тёмно-синий с фиолетовым — середина градиента дашборда */
    val NavyPurple = Color(0xFF1E1B4B)

    /** Поверхность карточек на дашборде (Card containerColor) */
    val Surface    = Color(0xFF1E293B)

    // -------------------------------------------------------------------------
    // Тема приложения (используется в Theme.kt вместо хардкода)
    // -------------------------------------------------------------------------

    object Theme {
        // --- Тёмная схема ---
        object Dark {
            val background       = Color(0xFF050A10)
            val surface          = Color(0xFF0B1220)
            val surfaceVariant   = Color(0xFF0F1B2D)
            val onBackground     = Color(0xFFEAF2FF)
            val onSurface        = Color(0xFFEAF2FF)
            val onSurfaceVariant = Color(0xFFB8C7E3)
            val onPrimary        = Color(0xFF041016)
            val error            = Color(0xFFFF5A5F)
        }

        // --- Светлая схема ---
        object Light {
            val background       = Color(0xFFF6FBFF)
            val surface          = Color(0xFFFFFFFF)
            val surfaceVariant   = Color(0xFFEAF2FF)
            val onBackground     = Color(0xFF0B1220)
            val onSurface        = Color(0xFF0B1220)
            val onSurfaceVariant = Color(0xFF2A3A52)
            val onPrimary        = Color(0xFF041016)
            val error            = Color(0xFFB00020)
        }
    }

    // -------------------------------------------------------------------------
    // Графики / аналитика
    // -------------------------------------------------------------------------

    object Chart {
        /** Зелёный — столбец "Прибыль" на барчарте */
        val Green = Color(0xFF4CAF50)

        /** Синий — столбец "Материал" */
        val Blue  = Color(0xFF2196F3)

        /** Жёлтый — столбец "Прогресс" */
        val Amber = Color(0xFFFFC107)
    }

    // -------------------------------------------------------------------------
    // Сплеш-экран (специфичные тёмные цвета фона — только для SplashScreen)
    // -------------------------------------------------------------------------

    object Splash {
        val BackgroundBase  = Color(0xFF050D18)
        val BackgroundDeep  = Color(0xFF0D1B2A)
        val RingDark        = Color(0xFF0B2A3B)
        val VortexDark      = Color(0xFF071018)
    }

    // -------------------------------------------------------------------------
    // AppBackground (анимированный фон приложения)
    // -------------------------------------------------------------------------

    object Background {
        val Base         = Color(0xFF050A10)
        val GlowCyan     = Cyan
        val GlowGreen    = GrassGreen
        val GlowSkyBlue  = SkyBlue
    }
}
package com.ucepro.inventorycontrol.core.presentation.screens.analytics

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ucepro.inventorycontrol.core.navigation.Route
import com.ucepro.inventorycontrol.core.presentation.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    vm: AnalyticsViewModel,
    onNavigate: (String) -> Unit
) {
    val state by vm.state.collectAsState()

    var showStartDateDialog by remember { mutableStateOf(false) }
    var yearInput  by remember(state.startYear)  { mutableStateOf(state.startYear) }
    var monthInput by remember(state.startMonth) { mutableStateOf(state.startMonth) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Аналитика") },
                actions = {
                    if (state.mode == AnalyticsPeriodMode.YEARS) {
                        TextButton(onClick = { showStartDateDialog = true }) {
                            Text("Дата начала аналитики")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                state.error != null -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.error ?: "Ошибка", color = MaterialTheme.colorScheme.error)
                }
                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ModeSelector(
                        mode     = state.mode,
                        year     = state.selectedYear,
                        month    = state.selectedMonth,
                        onSelect = { route -> onNavigate(route) }
                    )

                    when (state.mode) {
                        AnalyticsPeriodMode.DAYS   -> DailyBars(state)
                        AnalyticsPeriodMode.MONTHS -> MonthlyBars(state, onNavigate)
                        AnalyticsPeriodMode.YEARS  -> YearlyBars(state, onNavigate)
                    }
                }
            }

            if (showStartDateDialog) {
                AlertDialog(
                    onDismissRequest = { showStartDateDialog = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                vm.setStartDate(yearInput.trim(), monthInput.trim())
                                showStartDateDialog = false
                            }
                        ) { Text("Сохранить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showStartDateDialog = false }) { Text("Отмена") }
                    },
                    title = { Text("Дата начала истории") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value         = yearInput,
                                onValueChange = { yearInput = it },
                                label         = { Text("Год (>= 2025)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine    = true
                            )
                            OutlinedTextField(
                                value         = monthInput,
                                onValueChange = { monthInput = it },
                                label         = { Text("Месяц (1-12)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine    = true
                            )
                            Text(
                                "Влияет на годовой график (история считается с выбранного месяца).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ModeSelector(
    mode: AnalyticsPeriodMode,
    year: Int,
    month: Int,
    onSelect: (String) -> Unit
) {
    val safeYear  = if (year > 0) year else Calendar.getInstance().get(Calendar.YEAR)
    val safeMonth = month.coerceIn(1, 12)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = mode == AnalyticsPeriodMode.DAYS,
            onClick  = { onSelect(Route.Analytics.daily(safeYear, safeMonth)) },
            label    = { Text("Дни") }
        )
        FilterChip(
            selected = mode == AnalyticsPeriodMode.MONTHS,
            onClick  = { onSelect(Route.Analytics.monthly(safeYear)) },
            label    = { Text("Месяцы") }
        )
        FilterChip(
            selected = mode == AnalyticsPeriodMode.YEARS,
            onClick  = { onSelect(Route.Analytics.yearly()) },
            label    = { Text("Годы") }
        )
    }
}

/* ----------------------------- SCALE / FORMAT ----------------------------- */

private data class YScale(
    val ticks: List<Float>,
    val min: Float,
    val max: Float
) {
    val span: Float get() = (max - min).coerceAtLeast(1e-6f)
}

private fun buildYScale(minValue: Float, maxValue: Float): YScale {
    var mn = minValue
    var mx = maxValue

    if (mn >= 0f) mn = 0f
    if (mx <= 0f) mx = 0f

    if (mn == mx) {
        // оба нуля (нет данных) или одинаковые значения
        val pad = abs(mn) * 0.1f
        mn = if (pad == 0f) 0f else mn - pad
        mx = if (pad == 0f) 1f else mx + pad
    }

    val targetTicks = 8
    val rawStep  = (mx - mn) / (targetTicks - 1)
    val safeRaw  = rawStep.coerceAtLeast(0.0001f)
    val pow10    = 10f.pow(floor(log10(safeRaw)))
    val step     = (listOf(1f, 2f, 2.5f, 5f, 10f).firstOrNull { it * pow10 >= safeRaw } ?: 10f) * pow10

    val niceMin = floor(mn / step) * step
    val niceMax = ceil(mx  / step) * step

    val ticks = buildList {
        var cur = niceMin; var guard = 0
        while (cur <= niceMax + 0.0001f && guard < 200) { add(cur); cur += step; guard++ }
    }
    return YScale(ticks = ticks, min = niceMin, max = niceMax)
}

private fun formatMoney(v: Float): String {
    val a = abs(v)
    return when {
        a >= 1_000_000f -> {
            val m = v / 1_000_000f
            if (m % 1f == 0f) "${m.toInt()}M" else String.format(Locale.getDefault(), "%.1fM", m)
        }
        a >= 10_000f -> {
            val k = v / 1_000f
            if (k % 1f == 0f) "${k.toInt()}k" else String.format(Locale.getDefault(), "%.1fk", k)
        }
        a >= 1_000f -> String.format(Locale.getDefault(), "%.1fk", v / 1_000f)
        else        -> v.toInt().toString()
    }
}

/* ----------------------------- Y AXIS ----------------------------- */

@Composable
private fun FixedYAxis(
    scale: YScale,
    height: Dp,
    bottomReserve: Dp
) {
    val axisColor = Color.White.copy(alpha = 0.92f)
    val density   = LocalDensity.current

    val textPaint = remember(density) {
        Paint().apply {
            color       = axisColor.toArgb()
            textSize    = with(density) { 12.sp.toPx() }
            textAlign   = Paint.Align.RIGHT
            isAntiAlias = true
        }
    }

    Canvas(
        modifier = Modifier
            .width(56.dp)        // было 76.dp — убираем лишнее пространство
            .height(height)
            .padding(end = 8.dp) // было 10.dp
    ) {
        val reserved = bottomReserve.toPx()
        val plotH    = size.height - reserved

        fun yOf(v: Float): Float = plotH - ((v - scale.min) / scale.span) * plotH

        drawLine(
            color = axisColor,
            start = Offset(size.width, 0f),
            end   = Offset(size.width, plotH),
            strokeWidth = 2.2f
        )

        scale.ticks.forEach { tick ->
            val y = yOf(tick)
            drawLine(
                color = axisColor.copy(alpha = 0.55f),
                start = Offset(size.width - 6.dp.toPx(), y),
                end   = Offset(size.width, y),
                strokeWidth = 1.6f
            )
            drawIntoCanvas {
                it.nativeCanvas.drawText(
                    formatMoney(tick),
                    size.width - 8.dp.toPx(),
                    y + textPaint.textSize / 3,
                    textPaint
                )
            }
        }
    }
}

/* ----------------------------- CHART ENGINE ----------------------------- */

private data class BarSeries(val name: String, val color: Color, val values: List<Float>)

@Composable
private fun GroupedBarsChart(
    xLabels: List<String>,
    series: List<BarSeries>,
    height: Dp,
    groupWidth: Dp,
    onTap: (index: Int) -> Unit,
    barWidthFraction: Float  = 0.55f,
    showValueLabels: Boolean = true,
    // новый параметр: рисовать ли кликабельные пилюли на оси X
    isClickable: Boolean     = false,
) {
    val allValues = remember(series) { series.flatMap { it.values } }
    val minValue  = remember(allValues) { allValues.minOrNull() ?: 0f }
    val maxValue  = remember(allValues) { allValues.maxOrNull() ?: 0f }
    val scale     = remember(minValue, maxValue) { buildYScale(minValue, maxValue) }

    val scrollState = rememberScrollState()
    val density     = LocalDensity.current

    val axisColor     = Color.White.copy(alpha = 0.92f)
    val gridColor     = Color.White.copy(alpha = 0.16f)
    val gridBoldColor = Color.White.copy(alpha = 0.26f)
    val surfaceBg     = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f)

    // цвета кликабельных меток
    val clickColor  = AppColors.Cyan
    val clickPillBg = AppColors.Cyan.copy(alpha = 0.18f)

    val xAxisHeight = 44.dp
    val safeCount   = xLabels.size.coerceAtLeast(1)
    val totalWidth  = remember(safeCount, groupWidth) { groupWidth * safeCount }

    val barValuePaint = remember(axisColor, density) {
        Paint().apply {
            color       = axisColor.toArgb()
            textSize    = with(density) { 11.sp.toPx() }
            textAlign   = Paint.Align.CENTER
            isAntiAlias = true
            typeface    = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val xTextPaint = remember(density) {
        Paint().apply {
            color       = Color.White.copy(alpha = 0.92f).toArgb()
            textSize    = with(density) { 12.sp.toPx() }
            textAlign   = Paint.Align.CENTER
            isAntiAlias = true
        }
    }

    val xClickPaint = remember(density, clickColor) {
        Paint().apply {
            color       = clickColor.toArgb()
            textSize    = with(density) { 12.sp.toPx() }
            textAlign   = Paint.Align.CENTER
            isAntiAlias = true
            typeface    = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
    ) {
        FixedYAxis(scale = scale, height = height, bottomReserve = xAxisHeight)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .horizontalScroll(scrollState)
        ) {
            Canvas(
                modifier = Modifier
                    .width(totalWidth)
                    .fillMaxHeight()
                    .background(surfaceBg)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val up   = waitForUpOrCancellation() ?: return@awaitEachGesture

                            val dx = abs(up.position.x - down.position.x)
                            val dy = abs(up.position.y - down.position.y)
                            if (dx > 12f || dy > 12f) return@awaitEachGesture

                            // ФИКС: Canvas имеет полную ширину totalWidth и не сдвигается —
                            // position.x уже в координатах Canvas (0..totalWidth).
                            // Добавлять scrollState.value не нужно — это двойной счёт.
                            val x     = up.position.x
                            val index = (x / groupWidth.toPx()).toInt()
                            if (index in xLabels.indices) onTap(index)
                        }
                    }
            ) {
                val plotH  = size.height - xAxisHeight.toPx()
                val groupW = groupWidth.toPx()

                fun yOf(v: Float): Float = plotH - ((v - scale.min) / scale.span) * plotH

                val zeroY = yOf(0f)

                // горизонтальная сетка
                scale.ticks.forEachIndexed { idx, tick ->
                    val y          = yOf(tick)
                    val isZeroLine = abs(tick) < 0.0001f
                    drawLine(
                        color = when {
                            isZeroLine -> axisColor.copy(alpha = 0.75f)
                            idx == 0   -> gridBoldColor
                            else       -> gridColor
                        },
                        start       = Offset(0f, y),
                        end         = Offset(size.width, y),
                        strokeWidth = if (isZeroLine) 2.2f else if (idx == 0) 1.6f else 1.2f
                    )
                }

                // вертикальная сетка
                for (i in 0..safeCount) {
                    drawLine(
                        color       = gridColor,
                        start       = Offset(i * groupW, 0f),
                        end         = Offset(i * groupW, plotH),
                        strokeWidth = 1.0f
                    )
                }

                // бары
                val barsInGroup = series.size.coerceAtLeast(1)
                val innerW      = groupW * 0.78f
                val innerLeft   = (groupW - innerW) / 2f
                val barW        = (innerW / barsInGroup * barWidthFraction).coerceAtLeast(4f)
                val totalBarsW  = barW * barsInGroup
                val gapsCount   = (barsInGroup - 1).coerceAtLeast(0)
                val gap         = if (gapsCount == 0) 0f
                else ((innerW - totalBarsW) / gapsCount).coerceAtLeast(4f)

                xLabels.forEachIndexed { gi, _ ->
                    val groupStart = gi * groupW + innerLeft

                    series.forEachIndexed { bi, s ->
                        val v    = s.values.getOrNull(gi) ?: 0f
                        val left = groupStart + bi * (barW + gap)
                        val yV   = yOf(v)

                        if (v >= 0f) {
                            val top = yV.coerceAtMost(zeroY)
                            val h   = (zeroY - top).coerceAtLeast(0f)
                            if (h > 0.5f) {
                                drawRoundRect(
                                    color        = s.color,
                                    topLeft      = Offset(left, top),
                                    size         = Size(barW, h),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                if (showValueLabels) {
                                    val textX = left + barW / 2f
                                    val textY = (top - 6.dp.toPx()).coerceAtLeast(barValuePaint.textSize)
                                    drawIntoCanvas {
                                        it.nativeCanvas.drawText("${formatMoney(v)} ₽", textX, textY, barValuePaint)
                                    }
                                }
                            }
                        } else {
                            val top = zeroY
                            val h   = (yV - zeroY).coerceAtLeast(0f)
                            if (h > 0.5f) {
                                drawRoundRect(
                                    color        = s.color,
                                    topLeft      = Offset(left, top),
                                    size         = Size(barW, h),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                if (showValueLabels) {
                                    val textX = left + barW / 2f
                                    val textY = (top + h + 14.dp.toPx()).coerceAtMost(plotH - 4.dp.toPx())
                                    drawIntoCanvas {
                                        it.nativeCanvas.drawText("${formatMoney(v)} ₽", textX, textY, barValuePaint)
                                    }
                                }
                            }
                        }
                    }
                }

                // нулевая линия
                drawLine(
                    color       = axisColor,
                    start       = Offset(0f, zeroY),
                    end         = Offset(size.width, zeroY),
                    strokeWidth = 2.8f
                )

                // подписи оси X
                val tickH       = 10.dp.toPx()
                val pillH       = 20.dp.toPx()
                val pillRadius  = 6.dp.toPx()
                val pillPadX    = 8.dp.toPx()

                xLabels.forEachIndexed { gi, label ->
                    val center = gi * groupW + groupW / 2f

                    // тик
                    drawLine(
                        color       = axisColor.copy(alpha = 0.85f),
                        start       = Offset(center, plotH),
                        end         = Offset(center, plotH + tickH),
                        strokeWidth = 2.2f
                    )

                    if (isClickable) {
                        // кликабельная метка: пилюля с рамкой + голубой жирный текст
                        val textW   = xClickPaint.measureText(label)
                        val pillW   = (textW + pillPadX * 2).coerceAtLeast(groupW * 0.7f)
                        val pillTop = plotH + tickH + 2.dp.toPx()
                        val pillL   = center - pillW / 2f

                        // фон
                        drawRoundRect(
                            color        = clickPillBg,
                            topLeft      = Offset(pillL, pillTop),
                            size         = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillRadius)
                        )
                        // рамка
                        drawRoundRect(
                            color        = clickColor.copy(alpha = 0.5f),
                            topLeft      = Offset(pillL, pillTop),
                            size         = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillRadius),
                            style        = Stroke(width = 1.dp.toPx())
                        )
                        // текст
                        drawIntoCanvas {
                            it.nativeCanvas.drawText(
                                label,
                                center,
                                pillTop + pillH / 2f + xClickPaint.textSize / 3f,
                                xClickPaint
                            )
                        }
                    } else {
                        // обычная метка
                        drawIntoCanvas {
                            it.nativeCanvas.drawText(
                                label,
                                center,
                                size.height - 10.dp.toPx(),
                                xTextPaint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(items: List<Pair<String, Color>>) {
    Row(
        modifier              = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment     = Alignment.CenterVertically
    ) {
        items.forEach { (name, color) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}

/* ----------------------------- DAYS ----------------------------- */

@Composable
private fun DailyBars(state: AnalyticsUiState) {
    val targetYear  = state.selectedYear.takeIf { it > 0 } ?: Calendar.getInstance().get(Calendar.YEAR)
    val targetMonth = state.selectedMonth.coerceIn(1, 12)

    val tempCal     = Calendar.getInstance().apply { set(targetYear, targetMonth - 1, 1) }
    val daysInMonth = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val xLabels     = (1..daysInMonth).map { it.toString() }

    val profitByDay = remember(state.daily, daysInMonth) {
        val map = state.daily.associate { it.dayOfMonth to it.profit.toFloat() }
        (1..daysInMonth).map { day -> map[day] ?: 0f }
    }

    val series = listOf(BarSeries("Прибыль", AppColors.Chart.Green, profitByDay))

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Прибыль по дням", style = MaterialTheme.typography.titleMedium, color = Color.White)
        LegendRow(series.map { it.name to it.color })
        Spacer(Modifier.height(8.dp))

        GroupedBarsChart(
            xLabels          = xLabels,
            series           = series,
            height           = 420.dp,
            groupWidth       = 46.dp,
            onTap            = {},          // дни не кликабельны
            barWidthFraction = 0.52f,
            showValueLabels  = true,
            isClickable      = false,
        )

        PeriodText(state)
    }
}

/* ----------------------------- MONTHS ----------------------------- */

@Composable
private fun MonthlyBars(state: AnalyticsUiState, onNavigate: (String) -> Unit) {
    if (state.months.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Нет данных за выбранный год.")
        }
        return
    }

    val now        = remember { Calendar.getInstance() }
    val yearTitle  = state.months.first().year
    val curYear    = now.get(Calendar.YEAR)
    val curMonth   = now.get(Calendar.MONTH) + 1
    val metrics    = state.monthlyMetrics

    val xLabels = remember(state.months) {
        state.months.map { it.month.toString().padStart(2, '0') }
    }

    fun isFutureMonth(m: Int) = when {
        yearTitle > curYear -> true
        yearTitle < curYear -> false
        else                -> m > curMonth
    }

    val profitValues = remember(metrics, state.months, yearTitle) {
        state.months.mapIndexed { idx, m ->
            if (isFutureMonth(m.month)) 0f else (metrics.getOrNull(idx)?.profit?.toFloat() ?: 0f)
        }
    }
    val materialValues = remember(metrics, state.months, yearTitle) {
        state.months.mapIndexed { idx, m ->
            if (isFutureMonth(m.month)) 0f else (metrics.getOrNull(idx)?.materialValue?.toFloat() ?: 0f)
        }
    }
    val progressValues = remember(metrics, state.months, yearTitle) {
        state.months.mapIndexed { idx, m ->
            if (isFutureMonth(m.month)) 0f else (metrics.getOrNull(idx)?.developmentProgress?.toFloat() ?: 0f)
        }
    }

    val series = listOf(
        BarSeries("Прибыль",  AppColors.Chart.Green, profitValues),
        BarSeries("Материал", AppColors.Chart.Blue,  materialValues),
        BarSeries("Прогресс", AppColors.Chart.Amber, progressValues),
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Динамика по месяцам • $yearTitle",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        LegendRow(series.map { it.name to it.color })
        Spacer(Modifier.height(8.dp))

        GroupedBarsChart(
            xLabels          = xLabels,
            series           = series,
            height           = 420.dp,
            groupWidth       = 120.dp,
            isClickable      = true,        // месяцы кликабельны → дни
            onTap            = { index ->
                state.months.getOrNull(index)?.let {
                    onNavigate(Route.Analytics.daily(it.year, it.month))
                }
            },
            barWidthFraction = 0.52f,
            showValueLabels  = true,
        )

        PeriodText(state)
    }
}

/* ----------------------------- YEARS ----------------------------- */

@Composable
private fun YearlyBars(state: AnalyticsUiState, onNavigate: (String) -> Unit) {
    if (state.years.isEmpty() || state.yearlyMetrics.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет данных.") }
        return
    }

    val pairs        = state.years.zip(state.yearlyMetrics).sortedBy { it.first.year }
    val yearsAll     = pairs.map { it.first.year }
    val profitCum    = pairs.map { it.second.profit.toFloat() }
    val materialSnap = pairs.map { it.second.materialValue.toFloat() }
    val progressSnap = pairs.map { it.second.developmentProgress.toFloat() }

    val profitYear = buildList {
        profitCum.forEachIndexed { i, v ->
            add(v - if (i == 0) 0f else profitCum[i - 1])
        }
    }

    val xLabels = yearsAll.map { it.toString() }
    val series  = listOf(
        BarSeries("Прибыль",  AppColors.Chart.Green, profitYear),
        BarSeries("Материал", AppColors.Chart.Blue,  materialSnap),
        BarSeries("Прогресс", AppColors.Chart.Amber, progressSnap),
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Годы • по состоянию на дату",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        LegendRow(series.map { it.name to it.color })
        Spacer(Modifier.height(8.dp))

        GroupedBarsChart(
            xLabels          = xLabels,
            series           = series,
            height           = 520.dp,
            groupWidth       = 170.dp,
            isClickable      = true,        // годы кликабельны → месяцы
            onTap            = { index ->
                val y = yearsAll.getOrNull(index) ?: return@GroupedBarsChart
                onNavigate(Route.Analytics.monthly(y))
            },
            barWidthFraction = 0.50f,
            showValueLabels  = true,
        )

        PeriodText(state)
    }
}

/* ----------------------------- PERIOD TEXT ----------------------------- */

@Composable
private fun PeriodText(state: AnalyticsUiState) {
    val text = remember(
        state.mode, state.startYear, state.startMonth,
        state.selectedYear, state.selectedMonth, state.months, state.years
    ) {
        val cal = Calendar.getInstance()
        when (state.mode) {
            AnalyticsPeriodMode.DAYS -> {
                val targetYear  = state.selectedYear.takeIf { it > 0 } ?: cal.get(Calendar.YEAR)
                val targetMonth = state.selectedMonth.coerceIn(1, 12)
                val formatCal   = Calendar.getInstance().apply { set(targetYear, targetMonth - 1, 1) }
                "Отчет за " + SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(formatCal.time)
            }
            AnalyticsPeriodMode.MONTHS -> {
                val targetYear = state.months.firstOrNull()?.year ?: cal.get(Calendar.YEAR)
                "Отчет за $targetYear год"
            }
            AnalyticsPeriodMode.YEARS -> {
                val startYear   = (state.startYear.toIntOrNull() ?: 2025).coerceAtLeast(2025)
                val currentYear = cal.get(Calendar.YEAR)
                if (startYear >= currentYear) "Отчет за $currentYear год"
                else "Отчет за $startYear - $currentYear гг."
            }
        }
    }

    Text(
        text      = text,
        style     = MaterialTheme.typography.bodySmall,
        color     = Color.White.copy(alpha = 0.75f),
        modifier  = Modifier.fillMaxWidth().padding(top = 8.dp),
        textAlign = TextAlign.Center
    )
}
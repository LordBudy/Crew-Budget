package com.ucepro.inventorycontrol.core.presentation.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ucepro.inventorycontrol.core.data.db.interfaces.SalesDao
import com.ucepro.inventorycontrol.core.data.preferences.AnalyticsPrefs
import com.ucepro.inventorycontrol.core.domain.models.DailyAnalytics
import com.ucepro.inventorycontrol.core.domain.models.HistoricalMetrics
import com.ucepro.inventorycontrol.core.domain.models.MonthAnalytics
import com.ucepro.inventorycontrol.core.domain.models.YearAnalytics
import com.ucepro.inventorycontrol.core.domain.usecases.GetDailyAnalyticsUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GetHistoricalMetricsUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GetMonthlyAnalyticsUseCase
import com.ucepro.inventorycontrol.core.domain.usecases.GetYearAnalyticsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.min

// ---- State ------------------------------------------------------------------

enum class AnalyticsPeriodMode { DAYS, MONTHS, YEARS }

data class AnalyticsUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val mode: AnalyticsPeriodMode = AnalyticsPeriodMode.DAYS,

    val startYear: String = "2025",
    val startMonth: String = "1",

    val daily: List<DailyAnalytics> = emptyList(),
    val months: List<MonthAnalytics> = emptyList(),
    val years: List<YearAnalytics> = emptyList(),

    val monthlyMetrics: List<HistoricalMetrics> = emptyList(),
    val yearlyMetrics: List<HistoricalMetrics> = emptyList(),

    val selectedYear: Int = 0,
    val selectedMonth: Int = 0,
)

// ---- ViewModel --------------------------------------------------------------

class AnalyticsViewModel(
    year: Int?,
    month: Int?,
    private val getMonthlyAnalytics: GetMonthlyAnalyticsUseCase,
    private val getYearAnalytics: GetYearAnalyticsUseCase,
    private val getDailyAnalytics: GetDailyAnalyticsUseCase,
    private val getHistoricalMetrics: GetHistoricalMetricsUseCase,
    private val salesDao: SalesDao,
    private val prefs: AnalyticsPrefs
) : ViewModel() {

    private val _state = MutableStateFlow(
        AnalyticsUiState(startYear = "2025", startMonth = "1")
    )
    val state: StateFlow<AnalyticsUiState> = _state

    private var watchJob: Job? = null
    private var loadJob: Job? = null

    init {
        val now = Calendar.getInstance()

        val mode = when {
            year != null && year > 0 && month != null && month > 0 -> AnalyticsPeriodMode.DAYS
            year != null && year > 0                               -> AnalyticsPeriodMode.MONTHS
            else                                                   -> AnalyticsPeriodMode.YEARS
        }

        val selectedYear  = (year  ?: now.get(Calendar.YEAR)).coerceAtLeast(1)
        val selectedMonth = (month ?: (now.get(Calendar.MONTH) + 1)).coerceIn(1, 12)

        _state.value = _state.value.copy(
            mode          = mode,
            selectedYear  = selectedYear,
            selectedMonth = selectedMonth
        )

        viewModelScope.launch {
            combine(prefs.startYearFlow, prefs.startMonthFlow) { y, m -> y to m }
                .distinctUntilChanged()
                .collect { (y, m) ->
                    val nowYear   = Calendar.getInstance().get(Calendar.YEAR)
                    val safeYear  = y.coerceAtLeast(2025).coerceAtMost(nowYear)
                    val safeMonth = m.coerceIn(1, 12)

                    val newYear  = safeYear.toString()
                    val newMonth = safeMonth.toString()

                    val changed = (_state.value.startYear != newYear) || (_state.value.startMonth != newMonth)
                    if (changed) {
                        _state.value = _state.value.copy(startYear = newYear, startMonth = newMonth)
                        if (_state.value.mode == AnalyticsPeriodMode.YEARS) loadData()
                    }
                }
        }

        watchSalesChanges()
        loadData()
    }

    private fun watchSalesChanges() {
        watchJob?.cancel()
        watchJob = viewModelScope.launch {
            salesDao.observeSalesVersion()
                .distinctUntilChanged()
                .collect { loadData() }
        }
    }

    private fun getStartOfMonthMs(year: Int, month: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun getEndOfMonthMs(year: Int, month: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

    private fun getStartOfYearMs(year: Int): Long = getStartOfMonthMs(year, 1)
    private fun getEndOfYearMs(year: Int): Long   = getEndOfMonthMs(year, 12)

    private fun zeroMetric() = HistoricalMetrics(
        profit              = 0.0,
        materialValue       = 0.0,
        developmentProgress = 0.0,
    )

    private fun loadData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)

            try {
                val now    = Calendar.getInstance()
                val nowYear = now.get(Calendar.YEAR)

                val aggFrom: Long; val aggTo: Long
                val dailyFrom: Long; val dailyTo: Long

                when (_state.value.mode) {
                    AnalyticsPeriodMode.MONTHS -> {
                        val targetYear = _state.value.selectedYear
                        aggFrom = getStartOfYearMs(targetYear)
                        aggTo   = if (targetYear == nowYear) now.timeInMillis else getEndOfYearMs(targetYear)

                        if (targetYear == nowYear) {
                            val curMonth = now.get(Calendar.MONTH) + 1
                            dailyFrom = getStartOfMonthMs(targetYear, curMonth)
                            dailyTo   = min(now.timeInMillis, getEndOfMonthMs(targetYear, curMonth))
                        } else {
                            dailyFrom = aggFrom; dailyTo = aggFrom
                        }
                    }

                    AnalyticsPeriodMode.DAYS -> {
                        val targetYear  = _state.value.selectedYear
                        val targetMonth = _state.value.selectedMonth.coerceIn(1, 12)
                        aggFrom   = getStartOfMonthMs(targetYear, targetMonth)
                        aggTo     = getEndOfMonthMs(targetYear, targetMonth)
                        dailyFrom = aggFrom; dailyTo = aggTo
                    }

                    AnalyticsPeriodMode.YEARS -> {
                        val startYearRaw = (_state.value.startYear.toIntOrNull() ?: 2025).coerceAtLeast(2025)
                        val startYear    = startYearRaw.coerceAtMost(nowYear)
                        val startMonth   = (_state.value.startMonth.toIntOrNull() ?: 1).coerceIn(1, 12)
                        aggFrom   = getStartOfMonthMs(startYear, startMonth)
                        aggTo     = now.timeInMillis
                        dailyFrom = aggFrom; dailyTo = aggTo
                    }
                }

                val daily    = if (dailyTo > dailyFrom) getDailyAnalytics(dailyFrom, dailyTo) else emptyList()
                val rawMonths = getMonthlyAnalytics(aggFrom, aggTo)
                val rawYears  = getYearAnalytics(aggFrom, aggTo)

                val months: List<MonthAnalytics> =
                    if (_state.value.mode == AnalyticsPeriodMode.MONTHS) {
                        val targetYear = _state.value.selectedYear
                        val map = rawMonths.associateBy { it.year to it.month }
                        (1..12).map { m -> map[targetYear to m] ?: MonthAnalytics(targetYear, m, 0.0, 0.0, 0.0) }
                    } else rawMonths

                val years: List<YearAnalytics> =
                    if (_state.value.mode == AnalyticsPeriodMode.YEARS) {
                        val startYearRaw = (_state.value.startYear.toIntOrNull() ?: 2025).coerceAtLeast(2025)
                        val startYear    = startYearRaw.coerceAtMost(nowYear)
                        val map = rawYears.associateBy { it.year }
                        (startYear..nowYear).map { y -> map[y] ?: YearAnalytics(y, 0.0, 0.0, 0) }
                    } else rawYears

                val monthlyTimestampsNullable: List<Long?> = when (_state.value.mode) {
                    AnalyticsPeriodMode.MONTHS -> {
                        val targetYear = _state.value.selectedYear
                        val curMonth   = now.get(Calendar.MONTH) + 1
                        (1..12).map { m ->
                            when {
                                targetYear < nowYear -> getEndOfMonthMs(targetYear, m)
                                targetYear > nowYear -> null
                                m < curMonth         -> getEndOfMonthMs(targetYear, m)
                                m > curMonth         -> null
                                else                 -> now.timeInMillis
                            }
                        }
                    }
                    else -> months.map { getEndOfMonthMs(it.year, it.month) }.map { it as Long? }
                }

                val idxNotNull = ArrayList<Int>(monthlyTimestampsNullable.size)
                val tsNotNull  = ArrayList<Long>(monthlyTimestampsNullable.size)
                monthlyTimestampsNullable.forEachIndexed { i, ts ->
                    if (ts != null && ts > 0L) { idxNotNull.add(i); tsNotNull.add(ts) }
                }

                val computedMonthlyNotNull =
                    if (tsNotNull.isEmpty()) emptyList()
                    else getHistoricalMetrics(
                        timestamps  = tsNotNull,
                        profitMode  = GetHistoricalMetricsUseCase.ProfitMode.PERIOD_DELTA
                    )

                val monthlyMetricsAligned = MutableList(monthlyTimestampsNullable.size) { zeroMetric() }
                for (k in idxNotNull.indices) {
                    monthlyMetricsAligned[idxNotNull[k]] = computedMonthlyNotNull.getOrNull(k) ?: zeroMetric()
                }

                val yearlyTimestamps = years.map { y -> min(getEndOfYearMs(y.year), now.timeInMillis) }

                val yearlyMetrics =
                    if (yearlyTimestamps.isEmpty()) emptyList()
                    else getHistoricalMetrics(
                        timestamps = yearlyTimestamps,
                        profitMode = GetHistoricalMetricsUseCase.ProfitMode.CUMULATIVE
                    )

                _state.value = _state.value.copy(
                    loading         = false,
                    daily           = daily,
                    months          = months,
                    years           = years,
                    monthlyMetrics  = monthlyMetricsAligned,
                    yearlyMetrics   = yearlyMetrics
                )

            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                t.printStackTrace()
                _state.value = _state.value.copy(
                    loading = false,
                    error   = t.message ?: "Ошибка при загрузке аналитики"
                )
            }
        }
    }

    fun setStartDate(year: String, month: String) {
        val yearInt  = year.toIntOrNull()
        val monthInt = month.toIntOrNull()

        if (yearInt == null || yearInt < 2025) {
            _state.value = _state.value.copy(error = "Год начала истории должен быть не меньше 2025")
            return
        }
        if (monthInt == null || monthInt !in 1..12) {
            _state.value = _state.value.copy(error = "Введите корректный месяц (1-12)")
            return
        }

        viewModelScope.launch { prefs.setStartDate(yearInt, monthInt) }
    }
}
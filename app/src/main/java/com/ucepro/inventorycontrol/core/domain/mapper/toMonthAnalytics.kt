package com.ucepro.inventorycontrol.core.domain.mapper

import com.ucepro.inventorycontrol.core.data.db.model.MonthlySalesAgg
import com.ucepro.inventorycontrol.core.data.db.model.YearSalesAgg
import com.ucepro.inventorycontrol.core.domain.models.MonthAnalytics
import com.ucepro.inventorycontrol.core.domain.models.YearAnalytics
import java.util.Calendar

fun MonthlySalesAgg.toMonthAnalytics(): MonthAnalytics {
    val cal = Calendar.getInstance().apply { timeInMillis = monthStartMs }
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    return MonthAnalytics(
        year = y,
        month = m,
        revenue = revenue,
        cogs = cogs,
        progress = progress
    )
}

fun YearSalesAgg.toYearAnalytics(): YearAnalytics =
    YearAnalytics(
        year = year,
        revenue = revenue,
        cogs = cogs,
        soldQty = soldQty
    )

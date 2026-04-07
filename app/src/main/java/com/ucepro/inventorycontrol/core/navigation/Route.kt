package com.ucepro.inventorycontrol.core.navigation

import android.net.Uri

sealed class Route(val value: String) {
    data object Dashboard : Route("dashboard")
    data object Main : Route("main")
    data object Archive : Route("archive")
    data object Report : Route("report")
    data object Settings : Route("settings")

    data object Salary : Route("salary")

    data object Analytics : Route("analytics?year={year}&month={month}") {
        fun yearly() = "analytics?year=0&month=0"
        fun monthly(year: Int) = "analytics?year=$year&month=0"
        fun daily(year: Int, month: Int) = "analytics?year=$year&month=$month"
    }

    data object Pdf : Route("pdf")

    data object Detail : Route("detail/{id}") {
        fun create(id: Long) = "detail/$id"
    }

    data object PdfPreview : Route("pdf_preview?mode={mode}&from={from}&to={to}&title={title}") {
        fun create(mode: String, from: Long = 0L, to: Long = 0L, title: String = ""): String {
            return "pdf_preview?mode=$mode&from=$from&to=$to&title=${Uri.encode(title)}"
        }
    }
}

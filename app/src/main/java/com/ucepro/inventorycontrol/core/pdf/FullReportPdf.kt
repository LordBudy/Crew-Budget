package com.ucepro.inventorycontrol.core.pdf

import android.content.Context
import android.graphics.pdf.PdfDocument
import com.ucepro.inventorycontrol.core.data.db.model.SalaryPdfLine
import com.ucepro.inventorycontrol.core.data.db.model.SalePdfLine
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FullReportPdf {

    private val moneyFmt = DecimalFormat("#,##0.00")
    private val dayFmt   = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFmt  = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dtFmt    = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    fun generate(
        context: Context,
        title: String,
        periodTitle: String,
        from: Long,
        to: Long,
        finance: ReportUiState,
        stock: List<StockPdfLine>,
        sales: List<SalePdfLine>,
        salaryLines: List<SalaryPdfLine> = emptyList(),
        includeFinance: Boolean = true,
        includeStock: Boolean = true,
        includeSales: Boolean = true
    ): File {
        val now = Date()
        val doc = PdfDocument()
        val t   = PdfTableHelper(doc)

        // ── Заголовок ─────────────────────────────────────────────────────
        t.drawText(title, t.pH1)
        t.drawText("Сформировано: ${dtFmt.format(now)}")
        t.drawText(periodTitle)
        if (from > 0 && to > 0)
            t.drawText("Даты: ${dayFmt.format(Date(from))} — ${dayFmt.format(Date(to))}")
        t.gap(10f)

        // ── Финансы ───────────────────────────────────────────────────────
        if (includeFinance) {
            t.drawText("Финансовый итог", t.pH2)
            t.gap(4f)

            val finCols = listOf(370f, 153f)
            t.tableHeader(listOf("Показатель", "Сумма"), finCols)

            val finRows = buildList<Triple<String, String, Boolean>> {
                add(Triple("Выделено средств",            moneyFmt.format(finance.allocatedTotal),      false))
//                add(Triple("Выручка",                      moneyFmt.format(finance.revenue),             false))
//                add(Triple("Прибыль (факт)",               moneyFmt.format(finance.profit),              false))
                add(Triple("Неучтённые деньги",            moneyFmt.format(finance.unaccountedCogs),     false))
                add(Triple("Прибыль (скорр.)",             moneyFmt.format(finance.profitAdjusted),      true))
                add(Triple("Свободные средства в кассе",  moneyFmt.format(finance.cashOnHand),           true))
                if (finance.totalSalaryPaid > 0)
                    add(Triple("Выплачено З/П (итого)",    moneyFmt.format(finance.totalSalaryPaid),      true))
                if (finance.debt > 0)
                    add(Triple("Долг(если закупка или выплаты З/П превышают свободные средства)",                     moneyFmt.format(finance.debt),                 true))
            }
            finRows.forEachIndexed { i, (l, v, bold) ->
                t.tableRow(listOf(l, v), finCols, if (bold) t.pBold else t.pText, i % 2 == 0)
            }

            // Детализация З/П в полном отчёте
            if (salaryLines.isNotEmpty()) {
                t.gap(10f)
                t.drawText("Выплаты зарплаты", t.pH2)
                t.gap(4f)
                val salCols = listOf(120f, 140f, 263f)
                t.tableHeader(listOf("Дата", "Сумма", "Примечание"), salCols)
                salaryLines.forEachIndexed { i, s ->
                    t.tableRow(
                        listOf(dayFmt.format(Date(s.paidAt)), moneyFmt.format(s.amount), s.note),
                        salCols, even = i % 2 == 0
                    )
                }
                t.tableRow(
                    listOf("Итого", moneyFmt.format(salaryLines.sumOf { it.amount }), ""),
                    salCols, t.pBold
                )
            }

            t.gap(14f)
        }

        // ── Склад / Архив ─────────────────────────────────────────────────
        if (includeStock) {
            t.drawText("Список товаров в Архиве", t.pH2)
            t.gap(4f)

            if (stock.isEmpty()) {
                t.drawText("Список пуст.", indent = 12f)
            } else {
                // name=200, qty=60, markup=80, salePrice=93, soldQty=90 → 523
                val stockCols = listOf(200f, 60f, 80f, 93f, 90f)
                t.tableHeader(listOf("Товар", "Остаток", "Наценка", "Цена прод.", "Продано"), stockCols)
                stock.forEachIndexed { i, item ->
                    t.tableRow(
                        cells = listOf(
                            item.name,
                            "${item.qty} шт.",
                            item.markupPercent?.let { "$it%" } ?: "—",
                            item.salePrice?.let { moneyFmt.format(it) } ?: "—",
                            item.soldQty?.toString() ?: "—"
                        ),
                        colWidths = stockCols,
                        even = i % 2 == 0
                    )
                }
            }
            t.gap(14f)
        }

        // ── Продажи ───────────────────────────────────────────────────────
        if (includeSales) {
            t.drawText("История продаж", t.pH2)
            t.gap(4f)

            if (sales.isEmpty()) {
                t.drawText("За выбранный период продаж нет.", indent = 12f)
            } else {
                // date=95, time=60, qty=65, price=120, stock=120, итого=63 → 523
                val salCols = listOf(95f, 60f, 65f, 120f, 120f, 63f)
                val salHeaders = listOf("Дата", "Время", "Кол-во", "Цена/шт.", "Остаток", "№")

                val byProduct = sales.groupBy { it.productName.trim() }

                byProduct.forEach { (productName, productSales) ->
                    t.gap(8f)
                    t.ensureSpace(PdfTableHelper.ROW_H * 3)  // имя + заголовок + хотя бы 1 строка
                    t.drawText(productName, t.pH2)
                    t.gap(4f)
                    t.tableHeader(salHeaders, salCols)

                    var rowIdx = 0
                    val byDay = productSales.groupBy { dayFmt.format(Date(it.createdAt)) }

                    byDay.forEach { (day, daySales) ->
                        daySales.forEach { s ->
                            t.tableRow(
                                cells = listOf(
                                    day,
                                    timeFmt.format(Date(s.createdAt)),
                                    "${s.qty} шт.",
                                    moneyFmt.format(s.salePricePerUnit),
                                    if (s.stockBefore >= 0 && s.stockAfter >= 0)
                                        "${s.stockBefore}→${s.stockAfter}" else "—",
                                    "#${s.seqInProduct}"
                                ),
                                colWidths = salCols,
                                even = rowIdx % 2 == 0
                            )
                            rowIdx++
                        }

                        // Итого за день
                        val daySold = daySales.sumOf { it.qty }
                        val dayRev  = daySales.sumOf { it.qty * it.salePricePerUnit }
                        t.tableRow(
                            cells = listOf("Итого $day", "", "${daySold} шт.", moneyFmt.format(dayRev), "", ""),
                            colWidths = salCols,
                            paint = t.pBold
                        )
                        rowIdx++
                    }

                    // Итого по товару
                    val totalSold = productSales.sumOf { it.qty }
                    val totalRev  = productSales.sumOf { it.qty * it.salePricePerUnit }
                    t.tableRow(
                        cells = listOf("Итого по товару", "", "${totalSold} шт.", moneyFmt.format(totalRev), "", ""),
                        colWidths = salCols,
                        paint = t.pBold
                    )
                }
            }
        }

        t.finish()

        val dir  = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
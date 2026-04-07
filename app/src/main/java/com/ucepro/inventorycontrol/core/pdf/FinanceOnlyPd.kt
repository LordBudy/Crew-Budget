package com.ucepro.inventorycontrol.core.pdf

import android.content.Context
import android.graphics.pdf.PdfDocument
import com.ucepro.inventorycontrol.core.data.db.model.SalaryPdfLine
import com.ucepro.inventorycontrol.core.domain.models.ReportUiState
import java.io.File
import java.io.FileOutputStream
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FinanceOnlyPdf {

    private val moneyFmt = DecimalFormat("#,##0.00")
    private val dtFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    private val fileFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun generate(
        context: Context,
        title: String,
        state: ReportUiState,
        salaryLines: List<SalaryPdfLine> = emptyList()
    ): File {
        val now = Date()
        val doc = PdfDocument()
        val t = PdfTableHelper(doc)

        t.drawText(title, t.pH1)
        t.drawText("Сформировано: ${dtFmt.format(now)}")
        t.gap(10f)

        // ── Финансовая таблица (label | value) ───────────────────────────
        val finCols = listOf(370f, 153f)
        t.tableHeader(listOf("Показатель", "Сумма"), finCols)

        // Triple<label, formattedValue, bold>
        val rows = buildList<Triple<String, String, Boolean>> {
            add(Triple("Выделено средств", moneyFmt.format(state.allocatedTotal), false))
            add(
                Triple(
                    "Внереализационный доход 'неучтенка' (проданный товар без вложения средств)",
                    moneyFmt.format(state.unaccountedCogs),
                    false
                )
            )
            add(
                Triple(
                    "Валовый оборт(вложено + заработано (чист.прибыль))",
                    moneyFmt.format(state.capitalAdjusted),
                    true
                )
            )
            add(Triple("Материал на складе (себест.)", moneyFmt.format(state.materialNow), false))
            add(Triple("Свободные средства в кассе", moneyFmt.format(state.cashOnHand), true))
            if (state.debt > 0)
                add(
                    Triple(
                        "Долг(если закупка или выплаты З/П превышают свободные средства)",
                        moneyFmt.format(state.debt),
                        true
                    )
                )
            if (state.totalSalaryPaid > 0)
                add(Triple("Выплачено З/П (итого)", moneyFmt.format(state.totalSalaryPaid), true))
        }

        rows.forEachIndexed { i, (label, value, bold) ->
            t.tableRow(listOf(label, value), finCols, if (bold) t.pBold else t.pText, i % 2 == 0)
        }

        // ── Детализация З/П ───────────────────────────────────────────────
        if (salaryLines.isNotEmpty()) {
            t.gap(14f)
            t.drawText("Выплаты зарплаты", t.pH2)
            t.gap(4f)

            val salCols = listOf(120f, 140f, 263f)   // date | amount | note → 523
            t.tableHeader(listOf("Дата", "Сумма", "Примечание"), salCols)
            salaryLines.forEachIndexed { i, s ->
                t.tableRow(
                    listOf(dateFmt.format(Date(s.paidAt)), moneyFmt.format(s.amount), s.note),
                    salCols, even = i % 2 == 0
                )
            }
            val total = salaryLines.sumOf { it.amount }
            t.tableRow(listOf("Итого", moneyFmt.format(total), ""), salCols, t.pBold)
        }

        t.finish()

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "finance_${fileFmt.format(now)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}

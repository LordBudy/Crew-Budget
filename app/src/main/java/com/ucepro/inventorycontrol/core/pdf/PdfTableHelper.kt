package com.ucepro.inventorycontrol.core.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument

internal class PdfTableHelper(private val doc: PdfDocument) {

    companion object {
        const val PAGE_W       = 595
        const val PAGE_H       = 842
        const val MARGIN       = 36f
        const val CONTENT_W    = PAGE_W - MARGIN * 2   // 523
        const val BODY_BOTTOM  = PAGE_H - MARGIN - 20f // 786
        const val TEXT_H       = 11f
        const val ROW_H        = 17f
        // y — top of row; baseline at TEXT_H * 0.85 down from top of row + top padding
        const val BASE_OFF     = 4f + TEXT_H * 0.85f   // ≈ 13.4f
    }

    private var pageNum = 1
    private lateinit var curPage: PdfDocument.Page

    var canvas: Canvas = Canvas()
        private set
    var y: Float = MARGIN
        private set
    // ── Paints ──────────────────────────────────────────────────────────────
    val pText = Paint().apply { isAntiAlias = true; textSize = TEXT_H }
    val pBold = Paint(pText).apply { isFakeBoldText = true }
    val pH1   = Paint(pText).apply { textSize = 17f; isFakeBoldText = true }
    val pH2   = Paint(pText).apply { textSize = 12f; isFakeBoldText = true }

    private val pBorder = Paint().apply {
        color = Color.GRAY; strokeWidth = 0.5f; style = Paint.Style.STROKE
    }
    private val pHeaderBg = Paint().apply {
        color = Color.parseColor("#CCCCCC"); style = Paint.Style.FILL
    }
    private val pEvenBg = Paint().apply {
        color = Color.parseColor("#F0F0F0"); style = Paint.Style.FILL
    }

    init { startPage() }

    // ── Page management ──────────────────────────────────────────────────────
    private fun startPage() {
        if (::curPage.isInitialized) doc.finishPage(curPage)
        curPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum++).create())
        canvas = curPage.canvas
        y = MARGIN + 4f
    }

    fun finish() { doc.finishPage(curPage) }

    fun ensureSpace(h: Float) { if (y + h > BODY_BOTTOM) startPage() }

    // ── Text helpers ─────────────────────────────────────────────────────────
    fun drawText(text: String, paint: Paint = pText, indent: Float = 0f) {
        ensureSpace(ROW_H)
        canvas.drawText(text, MARGIN + indent, y + BASE_OFF, paint)
        y += ROW_H
    }

    fun gap(h: Float = 8f) { y += h }


    // ── Table ─────────────────────────────────────────────────────────────────
    /** colWidths: абсолютные px, сумма должна равняться CONTENT_W */
    fun tableHeader(headers: List<String>, colWidths: List<Float>) {
        ensureSpace(ROW_H)
        canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + ROW_H, pHeaderBg)
        drawCells(headers, colWidths, pBold)
    }

    fun tableRow(
        cells: List<String>,
        colWidths: List<Float>,
        paint: Paint = pText,
        even: Boolean = false
    ) {
        ensureSpace(ROW_H)
        if (even) canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W, y + ROW_H, pEvenBg)
        drawCells(cells, colWidths, paint)
    }

    private fun drawCells(cells: List<String>, colWidths: List<Float>, paint: Paint) {
        val colCount = cells.size
        val defaultW = CONTENT_W / colCount

        // top border + left/right borders
        canvas.drawLine(MARGIN, y, MARGIN + CONTENT_W, y, pBorder)
        canvas.drawLine(MARGIN, y, MARGIN, y + ROW_H, pBorder)
        canvas.drawLine(MARGIN + CONTENT_W, y, MARGIN + CONTENT_W, y + ROW_H, pBorder)

        var x = MARGIN
        cells.forEachIndexed { i, cell ->
            val w = colWidths.getOrElse(i) { defaultW }
            if (i > 0) canvas.drawLine(x, y, x, y + ROW_H, pBorder)
            canvas.drawText(fitText(cell, w - 5f, paint), x + 3f, y + BASE_OFF, paint)
            x += w
        }

        // bottom border
        canvas.drawLine(MARGIN, y + ROW_H, MARGIN + CONTENT_W, y + ROW_H, pBorder)
        y += ROW_H
    }

    private fun fitText(text: String, maxW: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxW) return text
        var t = text
        while (t.isNotEmpty() && paint.measureText("$t…") > maxW) t = t.dropLast(1)
        return if (t.isEmpty()) "…" else "$t…"
    }
}
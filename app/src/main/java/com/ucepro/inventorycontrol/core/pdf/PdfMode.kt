package com.ucepro.inventorycontrol.core.pdf

enum class PdfMode(val id: String) {
    SALES("sales"),
    STOCK("stock_now"),
    ARCHIVE("archive");

    companion object {
        fun from(raw: String?): PdfMode {
            return values().firstOrNull { it.id == raw } ?: SALES
        }
    }
}
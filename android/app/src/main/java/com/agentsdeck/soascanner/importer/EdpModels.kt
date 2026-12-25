package com.agentsdeck.soascanner.importer

class EdpParseException(message: String) : Exception(message)

data class EdpSheet(
    val headers: List<String>,
    val dataRows: List<List<String>>,
    val headerRowIndex: Int,
    val headerDetected: Boolean,
    val emptyRowsSkipped: Int
)

data class EdpMapping(
    val noUrutCol: Int? = null,
    val idCol: Int? = null,
    val namaCol: Int? = null,
    val qtyCol: Int? = null,
    val detected: Boolean = false
)

data class PreviewRow(
    val no: String,
    val sku: String,
    val nama: String,
    val qty: String
)

data class ImportedItem(
    val noUrut: Int,
    val skuId: String,
    val namaProduk: String,
    val targetQty: Int
)

data class ImportBuildResult(
    val items: List<ImportedItem>,
    val skipped: Int
)

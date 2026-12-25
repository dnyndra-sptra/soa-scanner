package com.agentsdeck.soascanner.ui.importflow

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentsdeck.soascanner.SoaApp
import com.agentsdeck.soascanner.data.NewItem
import com.agentsdeck.soascanner.importer.EdpAnalyzer
import com.agentsdeck.soascanner.importer.EdpMapping
import com.agentsdeck.soascanner.importer.EdpParseException
import com.agentsdeck.soascanner.importer.EdpParser
import com.agentsdeck.soascanner.importer.EdpSheet
import com.agentsdeck.soascanner.importer.PreviewRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ImportUiState(
    val fileName: String? = null,
    val loading: Boolean = false,
    val importing: Boolean = false,
    val error: String? = null,
    val headers: List<String> = emptyList(),
    val headerDetected: Boolean = true,
    val sheet: EdpSheet? = null,
    val mapping: EdpMapping = EdpMapping(),
    val preview: List<PreviewRow> = emptyList(),
    val rowCount: Int = 0,
    val emptySkipped: Int = 0,
    val readyCount: Int? = null,
    val skippedCount: Int = 0
)

class ImportViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SoaApp).container.repository
    private val _state = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    fun pickFile(uri: Uri) {
        viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            val name = queryDisplayName(resolver, uri) ?: "EDP"
            _state.update {
                it.copy(
                    fileName = name, loading = true, error = null, sheet = null,
                    headers = emptyList(), mapping = EdpMapping(), preview = emptyList(),
                    readyCount = null, skippedCount = 0, rowCount = 0
                )
            }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val stream = resolver.openInputStream(uri) ?: throw EdpParseException("File tidak bisa dibuka.")
                    EdpAnalyzer.buildSheet(EdpParser.parse(name, stream))
                }
            }
            result.onSuccess { sheet ->
                val mapping = if (sheet.headerDetected) EdpAnalyzer.detect(sheet.headers) else EdpMapping()
                _state.update {
                    it.copy(
                        loading = false,
                        sheet = sheet,
                        headers = sheet.headers,
                        headerDetected = sheet.headerDetected,
                        mapping = mapping,
                        preview = EdpAnalyzer.preview(sheet, mapping),
                        rowCount = sheet.dataRows.count { row -> row.any { c -> c.isNotBlank() } }
                    )
                }
                recalcCounts()
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Gagal membaca file. Pastikan format file benar.",
                        sheet = null, headers = emptyList(), mapping = EdpMapping(), preview = emptyList(), readyCount = null
                    )
                }
            }
        }
    }

    private fun recalcCounts() {
        val st = _state.value
        val sheet = st.sheet ?: return
        if (EdpAnalyzer.mappingError(st.mapping) != null) {
            _state.update { it.copy(readyCount = null, skippedCount = 0) }
            return
        }
        val res = runCatching { EdpAnalyzer.buildItems(sheet, st.mapping) }.getOrNull()
        _state.update { it.copy(readyCount = res?.items?.size, skippedCount = res?.skipped ?: 0) }
    }

    fun setMapping(mapping: EdpMapping) {
        _state.update { st ->
            st.copy(
                mapping = mapping,
                preview = st.sheet?.let { EdpAnalyzer.preview(it, mapping) } ?: emptyList(),
                error = null
            )
        }
        recalcCounts()
    }

    fun confirm(onImported: (Long) -> Unit) {
        val st = _state.value
        val sheet = st.sheet ?: return
        val err = EdpAnalyzer.mappingError(st.mapping)
        if (err != null) {
            _state.update { it.copy(error = err) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(importing = true, error = null) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val build = EdpAnalyzer.buildItems(sheet, st.mapping)
                    if (build.items.isEmpty()) throw EdpParseException("Tidak ada item valid untuk diimpor. Cek kembali pemetaan kolom.")
                    val name = repo.suggestOrderName(st.fileName ?: "EDP")
                    repo.createSession(
                        name = name,
                        fileName = st.fileName ?: "EDP",
                        items = build.items.map { NewItem(it.noUrut, it.skuId, it.namaProduk, it.targetQty) }
                    )
                }
            }
            result.onSuccess { id ->
                _state.value = ImportUiState()
                onImported(id)
            }.onFailure { e ->
                _state.update { it.copy(importing = false, error = e.message ?: "Gagal mengimpor file.") }
            }
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) c.getString(idx) else null
                } else null
            } ?: uri.lastPathSegment?.substringAfterLast('/')
        } catch (_: Exception) {
            uri.lastPathSegment?.substringAfterLast('/')
        }
    }
}

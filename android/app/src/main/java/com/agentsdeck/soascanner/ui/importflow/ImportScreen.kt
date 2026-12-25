package com.agentsdeck.soascanner.ui.importflow

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.importer.EdpAnalyzer
import com.agentsdeck.soascanner.importer.EdpMapping
import com.agentsdeck.soascanner.ui.components.AppCard
import com.agentsdeck.soascanner.ui.components.BottomDock
import com.agentsdeck.soascanner.ui.components.ChromeTop
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SoaButton
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.Soa

@Composable
fun ImportScreen(
    onBack: () -> Unit,
    onImported: (Long) -> Unit
) {
    val vm: ImportViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.pickFile(uri)
    }
    val openPicker = { picker.launch(arrayOf("*/*")) }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        ChromeTop(title = "Import File EDP", onBack = onBack)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))

            FileCard(
                fileName = state.fileName,
                loading = state.loading,
                onPick = openPicker
            )

            if (state.fileName == null) {
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = "Pilih File EDP",
                    onClick = openPicker,
                    modifier = Modifier.fillMaxWidth(),
                    iconRes = R.drawable.ic_file,
                    height = 54.dp
                )
                Spacer(Modifier.height(16.dp))
                Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoLine("Format yang didukung: Excel (.xlsx), CSV, dan Word (.docx — tabel pertama).")
                    InfoLine("Kolom ID, Nama Produk, dan QTY dideteksi otomatis dari baris header. Kamu bisa mengoreksi pemetaannya sebelum menyimpan.")
                    InfoLine("ID selalu dibaca sebagai teks — nol di depan seperti 0012345 tetap utuh.")
                }
            }

            if (state.loading) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 22.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Soa.Accent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Membaca file…", color = Soa.Muted, fontSize = 12.sp)
                }
            }

            val error = state.error
            if (error != null && !state.loading) {
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soa.RedSoft)
                        .border(1.dp, Color(0xFFF6C9C9), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(painterResource(R.drawable.ic_info), null, Modifier.padding(top = 1.dp).size(14.dp), tint = Soa.Red)
                    Spacer(Modifier.width(7.dp))
                    Text(error, color = Color(0xFF7F1D1D), fontSize = 11.sp, lineHeight = 16.sp)
                }
            }

            val sheet = state.sheet
            if (sheet != null && !state.loading) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(
                    "Pemetaan Kolom",
                    right = if (state.headerDetected) "Terdeteksi otomatis dari header" else "Header tidak terdeteksi"
                )
                Spacer(Modifier.height(8.dp))
                MappingCard(state, vm)

                Spacer(Modifier.height(16.dp))
                SectionLabel("Pratinjau", right = "${state.preview.size} dari ${state.rowCount} baris")
                Spacer(Modifier.height(8.dp))
                PreviewTable(state)

                Spacer(Modifier.height(12.dp))
                ImportInfoCard(state)

                Spacer(Modifier.height(20.dp))
            } else {
                Spacer(Modifier.height(16.dp))
            }
        }

        if (state.sheet != null && !state.loading) {
            BottomDock {
                PrimaryButton(
                    text = if (state.importing) "Menyimpan…" else "Simpan & Mulai Scan",
                    onClick = { vm.confirm(onImported) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.importing && (state.readyCount ?: 0) > 0,
                    iconRes = R.drawable.ic_scan,
                    height = 54.dp
                )
            }
        }
    }
}

@Composable
private fun FileCard(fileName: String?, loading: Boolean, onPick: () -> Unit) {
    val ext = fileName?.substringAfterLast('.', "")?.uppercase().orEmpty()
    val sub = when {
        fileName == null -> "Excel (.xlsx), CSV, atau Word (.docx)"
        loading -> "Membaca file…"
        else -> {
            val lower = fileName.lowercase()
            when {
                lower.endsWith(".xlsx") -> "Excel"
                lower.endsWith(".csv") -> "CSV"
                lower.endsWith(".docx") -> "Word (tabel pertama)"
                else -> "File EDP"
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soa.White)
            .border(1.dp, Soa.Line, RoundedCornerShape(12.dp))
            .clickable(enabled = !loading, onClick = onPick)
            .padding(start = 11.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.size(40.dp, 44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFEEF2F7)),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
        ) {
            Icon(painterResource(R.drawable.ic_file), null, Modifier.size(16.dp), tint = Soa.Ink2)
            if (ext.isNotEmpty() && ext.length <= 4) {
                Text(ext, color = Soa.Ink2, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                fileName ?: "Belum ada file dipilih",
                color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(sub, color = Soa.Muted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (!loading) {
            Text(
                if (fileName == null) "Pilih" else "Ganti",
                color = Soa.Accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun MappingCard(state: ImportUiState, vm: ImportViewModel) {
    val mapping = state.mapping
    val headers = state.headers
    AppCard {
        MappingRow(
            label = "NO",
            value = mapping.noUrutCol?.let { EdpAnalyzer.columnLabel(headers, it) } ?: "Otomatis (1..N)",
            options = listOf<Pair<Int?, String>>(null to "Otomatis (1..N)") +
                headers.indices.map { it to EdpAnalyzer.columnLabel(headers, it) },
            onSelect = { vm.setMapping(mapping.copy(noUrutCol = it)) }
        )
        ThinDivider(color = Soa.LineSoft)
        MappingRow(
            label = "ID",
            value = mapping.idCol?.let { EdpAnalyzer.columnLabel(headers, it) } ?: "Pilih kolom",
            options = headers.indices.map { it to EdpAnalyzer.columnLabel(headers, it) },
            onSelect = { vm.setMapping(mapping.copy(idCol = it)) }
        )
        ThinDivider(color = Soa.LineSoft)
        MappingRow(
            label = "NAMA PRODUK",
            value = mapping.namaCol?.let { EdpAnalyzer.columnLabel(headers, it) } ?: "Pilih kolom",
            options = headers.indices.map { it to EdpAnalyzer.columnLabel(headers, it) },
            onSelect = { vm.setMapping(mapping.copy(namaCol = it)) }
        )
        ThinDivider(color = Soa.LineSoft)
        MappingRow(
            label = "QTY",
            value = mapping.qtyCol?.let { EdpAnalyzer.columnLabel(headers, it) } ?: "Pilih kolom",
            options = headers.indices.map { it to EdpAnalyzer.columnLabel(headers, it) },
            onSelect = { vm.setMapping(mapping.copy(qtyCol = it)) }
        )
    }
}

@Composable
private fun MappingRow(
    label: String,
    value: String,
    options: List<Pair<Int?, String>>,
    onSelect: (Int?) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().height(47.dp).padding(start = 12.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            modifier = Modifier.width(97.dp),
            color = Soa.Ink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.65.sp
        )
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF8FAFC)).border(1.dp, Color(0xFFDCE3EB), RoundedCornerShape(8.dp))
                    .clickable { open = true }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    value, modifier = Modifier.weight(1f), color = Soa.Ink2, fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Icon(painterResource(R.drawable.ic_chev_down), null, Modifier.size(14.dp), tint = Color(0xFF8091A5))
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                containerColor = Soa.White
            ) {
                options.forEach { (idx, text) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text,
                                color = Soa.Ink,
                                fontSize = 12.sp,
                                fontWeight = if (text == value) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            open = false
                            onSelect(idx)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewTable(state: ImportUiState) {
    AppCard {
        Row(
            Modifier.fillMaxWidth().height(29.dp).background(Color(0xFFF8FAFC)).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PreviewCell("#", 26.dp, true)
            PreviewCell("ID", 76.dp, true)
            PreviewCell("NAMA PRODUK", null, true, Modifier.weight(1f))
            PreviewCell("QTY", 34.dp, true, Modifier.width(34.dp), TextAlign.End)
        }
        if (state.preview.isEmpty()) {
            ThinDivider(color = Soa.LineSoft)
            Text(
                "Tidak ada baris data pada file ini.",
                color = Soa.Muted, fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp)
            )
        }
        state.preview.forEachIndexed { idx, row ->
            if (idx > 0) ThinDivider(color = Soa.LineSoft)
            Row(
                Modifier.fillMaxWidth().height(33.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewCell(row.no, 26.dp, false, color = Soa.Muted)
                PreviewCell(row.sku, 76.dp, false, bold = true, letterSpacing = 0.3.sp)
                PreviewCell(row.nama, null, false, Modifier.weight(1f).padding(end = 8.dp), color = Soa.Ink2)
                PreviewCell(row.qty, 34.dp, false, Modifier.width(34.dp), TextAlign.End, bold = true)
            }
        }
    }
}

@Composable
private fun PreviewCell(
    text: String,
    width: androidx.compose.ui.unit.Dp?,
    header: Boolean,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = false,
    color: Color = Soa.Ink,
    letterSpacing: androidx.compose.ui.unit.TextUnit = 0.sp
) {
    val m = if (width != null) modifier.width(width) else modifier
    Text(
        text,
        modifier = m,
        color = if (header) Soa.Muted else color,
        fontSize = if (header) 8.5.sp else 11.sp,
        fontWeight = if (header) FontWeight.ExtraBold else if (bold) FontWeight.Bold else FontWeight.Medium,
        letterSpacing = if (header) 0.75.sp else letterSpacing,
        textAlign = align,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun ImportInfoCard(state: ImportUiState) {
    AppCard(padding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        if (!state.headerDetected) {
            InfoRow(R.drawable.ic_info, Soa.Amber, "Header tidak terdeteksi. Pilih kolom ID, Nama Produk, dan QTY secara manual.")
            Spacer(Modifier.height(8.dp))
        }
        val ready = state.readyCount
        when {
            ready == null -> InfoRow(R.drawable.ic_info, Soa.Accent, "Lengkapi pemetaan kolom untuk menghitung item yang siap diimpor.")
            ready > 0 -> {
                val skippedText = if (state.skippedCount > 0) " ${state.skippedCount} baris dilewati." else ""
                InfoRow(R.drawable.ic_check, Soa.Green, "$ready item siap diimpor.$skippedText", boldPrefix = "$ready item siap diimpor.")
            }
            else -> InfoRow(R.drawable.ic_info, Soa.Red, "Belum ada item valid. Cek pemetaan kolom atau isi file EDP.")
        }
        Spacer(Modifier.height(8.dp))
        InfoRow(R.drawable.ic_info, Soa.Accent, "ID dibaca sebagai teks. Nol di depan tetap utuh — 0012345 tidak berubah jadi 12345.")
    }
}

@Composable
private fun InfoRow(iconRes: Int, tint: Color, text: String, boldPrefix: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(painterResource(iconRes), null, Modifier.padding(top = 1.dp).size(14.dp), tint = tint)
        Spacer(Modifier.width(7.dp))
        Text(
            buildAnnotated(text, boldPrefix),
            color = Soa.Ink2, fontSize = 10.5.sp, lineHeight = 15.sp
        )
    }
}

private fun buildAnnotated(text: String, boldPrefix: String?): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        if (boldPrefix != null && text.startsWith(boldPrefix)) {
            withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = Soa.Ink2)) { append(boldPrefix) }
            append(text.removePrefix(boldPrefix))
        } else {
            append(text)
        }
    }
}

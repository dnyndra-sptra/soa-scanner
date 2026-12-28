package com.agentsdeck.soascanner.ui.outbound

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.OutboundPivotRow
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.export.ExportFormat
import com.agentsdeck.soascanner.export.ExportNames
import com.agentsdeck.soascanner.export.ExportWriter
import com.agentsdeck.soascanner.ui.components.BottomDock
import com.agentsdeck.soascanner.ui.components.ChromeTop
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.OutlineButton
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.TextInputSheet
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.OutboundSummaryText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun OutboundRekapScreen(
    sessionId: Long,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    onReopened: (Long) -> Unit
) {
    val context = LocalContext.current
    val vm: OutboundRekapViewModel = viewModel()
    LaunchedEffect(sessionId) { vm.bind(sessionId) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val session = state.session
    val readOnly = session?.status == OutboundSessionEntity.SELESAI
    val scope = rememberCoroutineScope()

    var editTarget by remember { mutableStateOf<OutboundPivotRow?>(null) }
    var showFinish by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var pendingFormat by remember { mutableStateOf<ExportFormat?>(null) }
    var query by remember { mutableStateOf("") }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val fmt = pendingFormat
        val uri = result.data?.data
        pendingFormat = null
        if (result.resultCode == Activity.RESULT_OK && uri != null && fmt != null) {
            scope.launch {
                val data = vm.buildExportData()
                if (data == null) {
                    Toast.makeText(context, "Data sesi tidak ditemukan", Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val stream = context.contentResolver.openOutputStream(uri)
                        if (stream == null) false else stream.use { ExportWriter.write(fmt, data, it); true }
                    } catch (e: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) "Tersimpan (${fmt.shortLabel})" else "Gagal menyimpan file ${fmt.shortLabel}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        ChromeTop(
            title = "Rekap Transfer Order",
            subtitle = session?.let { "${it.judul} · ${state.totalQty} pcs" } ?: "Memuat…",
            onBack = onBack,
            actions = {
                if (session != null) {
                    IconBtn(
                        icon = if (readOnly) R.drawable.ic_play else R.drawable.ic_flag,
                        contentDescription = if (readOnly) "Buka kembali sesi" else "Tandai selesai",
                        onClick = {
                            if (readOnly) vm.reopen(onReopened) else showFinish = true
                        },
                        size = 44.dp, iconSize = 19.dp,
                        tint = if (readOnly) Soa.Accent else Soa.Ink2
                    )
                }
            }
        )

        if (session == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Memuat sesi…", color = Soa.Muted, fontSize = 12.sp)
            }
        } else if (state.rows.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Belum ada data scan", color = Soa.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Belum ada scan di sesi ini.",
                    color = Soa.Muted, fontSize = 11.5.sp, lineHeight = 16.5.sp
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = "Kembali ke Scan",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    iconRes = R.drawable.ic_back,
                    height = 52.dp
                )
            }
        } else {
            val filtered = remember(state.rows, query) {
                val q = query.trim()
                if (q.isEmpty()) state.rows
                else state.rows.filter {
                    it.skuId.contains(q, ignoreCase = true) || it.namaProduk.contains(q, ignoreCase = true)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutboundLookupToggle(
                        enabled = session.autoLookupEnabled,
                        editable = !readOnly,
                        onChange = { vm.setAutoLookup(it) }
                    )
                }
                item {
                    OutboundStatsStrip(
                        rows = state.rows.size,
                        totalQty = state.totalQty,
                        missingNames = state.missingNames
                    )
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("Cari SKU atau nama produk", color = Soa.Faint, fontSize = 12.5.sp) },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.ic_search), contentDescription = "Cari",
                                modifier = Modifier.size(18.dp), tint = Soa.Muted
                            )
                        },
                        textStyle = TextStyle(color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        shape = RoundedCornerShape(11.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Soa.Accent,
                            unfocusedBorderColor = Soa.Line,
                            focusedContainerColor = Soa.White,
                            unfocusedContainerColor = Soa.White,
                            cursorColor = Soa.Accent
                        )
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val countLabel = if (query.isBlank()) "${state.rows.size} SKU" else "${filtered.size} / ${state.rows.size} SKU"
                        SectionLabel("Rekap per SKU", right = countLabel)
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            Text("Produk tidak ditemukan.", color = Soa.Muted, fontSize = 12.sp)
                        }
                    }
                } else {
                    itemsIndexedCompat(filtered) { index, row ->
                        OutboundPivotCard(
                            index = index + 1,
                            row = row,
                            readOnly = readOnly,
                            onClick = { if (!readOnly) editTarget = row }
                        )
                    }
                }
            }

            BottomDock {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    OutlineButton(
                        text = "Bagikan Teks",
                        onClick = {
                            val text = OutboundSummaryText.build(session, state.rows)
                            try {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Rekap Transfer Order — ${session.judul}")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(send, "Bagikan ringkasan transfer order"))
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.weight(1.06f),
                        iconRes = R.drawable.ic_share,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                    PrimaryButton(
                        text = "Export",
                        onClick = { showExport = true },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_file,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }

    val target = editTarget
    if (target != null && session != null) {
        TextInputSheet(
            title = "Nama Produk",
            subtitle = "SKU ${target.skuId} · ${target.totalQty} pcs",
            label = "Nama Produk",
            initial = target.namaProduk.takeIf { it != "-" } ?: "",
            placeholder = "Contoh: LAUT BERCERITA CET. KE-100",
            helper = null,
            maxChars = 120,
            saveLabel = "Simpan Nama",
            infoText = null,
            onDismiss = { editTarget = null },
            onSave = { name ->
                vm.updateSkuName(target.skuId, name)
                editTarget = null
                Toast.makeText(context, "Nama produk disimpan", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showFinish && session != null && !readOnly) {
        OutboundFinishDialog(
            state = state,
            onDismiss = { showFinish = false },
            onConfirm = {
                vm.finish {
                    showFinish = false
                    onFinished()
                }
            }
        )
    }

    if (showExport && session != null) {
        OutboundExportSheet(
            rows = state.rows.size,
            totalQty = state.totalQty,
            initialName = session.judul,
            onDismiss = { showExport = false },
            onSave = { format, name ->
                showExport = false
                pendingFormat = format
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = format.mime
                    putExtra(Intent.EXTRA_TITLE, ExportNames.fileNameFor(name, format))
                }
                try {
                    saveLauncher.launch(intent)
                } catch (e: Exception) {
                    pendingFormat = null
                    Toast.makeText(context, "Tidak ada aplikasi untuk menyimpan file", Toast.LENGTH_SHORT).show()
                }
            },
            onShare = { format, name ->
                showExport = false
                scope.launch {
                    val data = vm.buildExportData()
                    if (data == null) {
                        Toast.makeText(context, "Data sesi tidak ditemukan", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val file = withContext(Dispatchers.IO) {
                        try {
                            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val out = File(dir, ExportNames.fileNameFor(name, format))
                            out.outputStream().use { ExportWriter.write(format, data, it) }
                            out
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (file == null) {
                        Toast.makeText(context, "Gagal membuat file ${format.shortLabel}", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = format.mime
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Rekap Transfer Order — ${data.judul}")
                            clipData = ClipData.newRawUri("rekap", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, "Bagikan rekap ${format.shortLabel}"))
                    } catch (e: Exception) {
                        Toast.makeText(context, "Gagal membagikan file", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
    }
}

/** Helper itemsIndexed dengan key skuId tanpa import tambahan. */
private inline fun <T> androidx.compose.foundation.lazy.LazyListScope.itemsIndexedCompat(
    items: List<T>,
    crossinline content: @Composable (Int, T) -> Unit
) {
    items(items.size) { index -> content(index, items[index]) }
}

@Composable
private fun OutboundStatsStrip(rows: Int, totalQty: Int, missingNames: Int) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StripStat("SKU UNIK", rows, Soa.Ink, Modifier.weight(1f))
        StripDivider()
        StripStat("TOTAL PCS", totalQty, Soa.Green, Modifier.weight(1f))
        StripDivider()
        StripStat("BELUM BERNAMA", missingNames, if (missingNames > 0) Soa.Amber else Soa.Muted, Modifier.weight(1.25f))
    }
}

@Composable
private fun StripDivider() {
    Box(Modifier.width(1.dp).height(30.dp).background(Soa.LineSoft))
}

@Composable
private fun StripStat(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = color, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = Soa.Muted, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, maxLines = 1)
    }
}

@Composable
private fun OutboundPivotCard(
    index: Int,
    row: OutboundPivotRow,
    readOnly: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    val missing = row.namaProduk.isBlank() || row.namaProduk == "-"
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(enabled = !readOnly, onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            index.toString().padStart(2, '0'),
            modifier = Modifier.width(22.dp),
            color = Soa.Faint, fontSize = 10.5.sp, fontWeight = FontWeight.Bold
        )
        Column(Modifier.weight(1f).padding(end = 6.dp)) {
            Text(
                row.skuId, color = Soa.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            if (missing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Nama belum ada", color = Soa.Amber, fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold, fontStyle = FontStyle.Italic
                    )
                    if (!readOnly) {
                        Spacer(Modifier.width(5.dp))
                        Text("· ketuk untuk isi", color = Soa.Muted, fontSize = 10.sp)
                    }
                }
            } else {
                Text(
                    row.namaProduk, color = Soa.Ink2, fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
                    lineHeight = 16.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${row.totalQty}", color = Soa.Ink, fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp
            )
            Text("pcs", color = Soa.Muted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
        }
        if (!readOnly) {
            Icon(
                painterResource(R.drawable.ic_pencil), contentDescription = "Ubah nama",
                modifier = Modifier.padding(start = 4.dp).size(15.dp), tint = Soa.Faint
            )
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

@Composable
private fun OutboundFinishDialog(
    state: OutboundRekapUiState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp)).background(Soa.White)
                .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 16.dp)
        ) {
            Text(
                "Tandai sesi selesai?", color = Soa.Ink, fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.35).sp
            )
            Spacer(Modifier.height(3.dp))
            Text(state.session?.judul ?: "", color = Soa.Muted, fontSize = 10.5.sp)
            Spacer(Modifier.height(11.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Soa.Bg)
                    .border(1.dp, Soa.LineSoft, RoundedCornerShape(11.dp))
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                DialogStat("SKU", state.rows.size, Soa.Ink, Modifier.weight(1f))
                DialogStat("TOTAL PCS", state.totalQty, Soa.Green, Modifier.weight(1f))
                DialogStat("BELUM BERNAMA", state.missingNames, if (state.missingNames > 0) Soa.Amber else Soa.Muted, Modifier.weight(1.2f))
            }
            Spacer(Modifier.height(11.dp))
            if (state.missingNames > 0) {
                Spacer(Modifier.height(6.dp))
                InfoLine(
                    "Masih ada ${state.missingNames} SKU tanpa nama produk. Isi dulu atau export tetap menampilkan \"-\".",
                    iconTint = Soa.Amber
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Batal", onDismiss, Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp)
                PrimaryButton(
                    text = "Tandai Selesai", onClick = onConfirm, modifier = Modifier.weight(1f),
                    iconRes = R.drawable.ic_flag, height = 48.dp, fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
private fun DialogStat(label: String, value: Int, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), color = color, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = Soa.Muted, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OutboundExportSheet(
    rows: Int,
    totalQty: Int,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (ExportFormat, String) -> Unit,
    onShare: (ExportFormat, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var format by remember { mutableStateOf(ExportFormat.XLSX) }
    var fileName by remember(initialName) { mutableStateOf(initialName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            SheetTop("Export Rekap", "$rows SKU · $totalQty pcs", onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                FieldLabel("Format")
                Spacer(Modifier.height(7.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormatCard(ExportFormat.XLSX, format == ExportFormat.XLSX, { format = ExportFormat.XLSX }, Modifier.weight(1f))
                    FormatCard(ExportFormat.DOCX, format == ExportFormat.DOCX, { format = ExportFormat.DOCX }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormatCard(ExportFormat.PPTX, format == ExportFormat.PPTX, { format = ExportFormat.PPTX }, Modifier.weight(1f))
                    FormatCard(ExportFormat.PDF, format == ExportFormat.PDF, { format = ExportFormat.PDF }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(11.dp))
                FieldLabel("Nama File")
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Transfer Order", color = Soa.Faint, fontSize = 12.5.sp) },
                    trailingIcon = {
                        Text(
                            ".${format.ext}", color = Soa.Muted, fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    textStyle = TextStyle(color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    shape = RoundedCornerShape(11.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Soa.Accent,
                        unfocusedBorderColor = Soa.Line,
                        focusedContainerColor = Soa.White,
                        unfocusedContainerColor = Soa.White,
                        cursorColor = Soa.Accent
                    )
                )
                Spacer(Modifier.height(11.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Soa.Bg)
                        .border(1.dp, Soa.LineSoft, RoundedCornerShape(11.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("${format.label} (.${format.ext})", color = Soa.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(3.dp))
                    Text(format.note, color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.sp)
                }
                Spacer(Modifier.height(13.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(
                        text = "Simpan ke File",
                        onClick = { onSave(format, fileName) },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_file,
                        height = 52.dp,
                        fontSize = 12.5.sp
                    )
                    PrimaryButton(
                        text = "Bagikan",
                        onClick = { onShare(format, fileName) },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_share,
                        height = 52.dp,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatCard(
    format: ExportFormat,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier.clip(shape)
            .background(if (selected) Soa.AccentSoft else Soa.White)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Soa.Accent else Soa.Line, shape)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                    .background(if (selected) Soa.Accent else Soa.SlateSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    format.shortLabel, color = if (selected) Soa.White else Soa.Ink2,
                    fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.2.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(format.label, color = Soa.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                Text(".${format.ext}", color = Soa.Muted, fontSize = 9.5.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(format.note, color = Soa.Muted, fontSize = 9.5.sp, lineHeight = 13.sp)
    }
}

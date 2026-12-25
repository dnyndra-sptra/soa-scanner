package com.agentsdeck.soascanner.ui.rekap

import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import com.agentsdeck.soascanner.model.ItemStatus
import com.agentsdeck.soascanner.ui.components.AppCard
import com.agentsdeck.soascanner.ui.components.BottomDock
import com.agentsdeck.soascanner.ui.components.ChromeTop
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.OutlineButton
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.QtySheet
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.StatusBadge
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats
import com.agentsdeck.soascanner.util.SummaryBuilder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RekapScreen(
    sessionId: Long,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    onReopened: (Long) -> Unit
) {
    val context = LocalContext.current
    val vm: RekapViewModel = viewModel()
    LaunchedEffect(sessionId) { vm.bind(sessionId) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    val session = state.session
    val readOnly = session?.status == SessionEntity.SELESAI

    var selectedItemId by remember { mutableStateOf<Long?>(null) }
    var qtyTarget by remember { mutableStateOf<TransferItemEntity?>(null) }
    var showFinish by remember { mutableStateOf(false) }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        val subtitle = buildString {
            append(session?.nama ?: "")
            append(" · ${state.total} item")
            append(if (readOnly) " · selesai" else " · urut kertas EDP")
        }
        ChromeTop(title = "Rekap", subtitle = subtitle, onBack = onBack)

        val filters = listOf(
            RekapFilter.SEMUA to state.total,
            RekapFilter.BELUM to state.belum,
            RekapFilter.KURANG to state.kurang,
            RekapFilter.LEBIH to state.lebih,
            RekapFilter.PAS to state.pas,
            RekapFilter.TDK to state.unknownCount
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 9.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filters, key = { it.first.name }) { (filter, count) ->
                FilterChip(
                    label = filter.label,
                    count = count,
                    selected = state.filter == filter,
                    onClick = { vm.setFilter(filter) }
                )
            }
        }

        if (state.filter != RekapFilter.TDK) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 4.dp)
            ) {
                Text(
                    "CEKLIS KERTAS", modifier = Modifier.weight(1f),
                    color = Soa.Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp
                )
                Text(
                    "SCAN / TARGET",
                    color = Soa.Muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp
                )
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (state.filter == RekapFilter.TDK) {
                UnknownLogsList(state = state, readOnly = readOnly, onDelete = { vm.deleteLog(it) })
            } else if (state.filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Tidak ada item untuk filter ini.", color = Soa.Muted, fontSize = 12.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(state.filtered, key = { it.id }) { item ->
                        RekapRow(
                            item = item,
                            readOnly = readOnly,
                            onOpen = { selectedItemId = item.id },
                            onToggleCheck = { vm.setChecked(item.id, !item.checkedOnPaper) }
                        )
                    }
                }
            }
        }

        BottomDock {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlineButton(
                    text = "Bagikan Ringkasan",
                    onClick = { shareSummary(context, state) },
                    modifier = Modifier.weight(1.06f),
                    iconRes = R.drawable.ic_share,
                    height = 50.dp,
                    fontSize = 12.5.sp
                )
                if (readOnly) {
                    PrimaryButton(
                        text = "Buka Kembali",
                        onClick = { vm.reopen(onReopened) },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_play,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                } else {
                    PrimaryButton(
                        text = "Tandai Selesai",
                        onClick = { showFinish = true },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_flag,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }

    val selected = selectedItemId?.let { id -> state.items.firstOrNull { it.id == id } }
    if (selected != null && !readOnly) {
        ItemDetailSheet(
            item = selected,
            onDismiss = { selectedItemId = null },
            onSave = { note, checked ->
                vm.updateItem(selected.id, note, checked)
                selectedItemId = null
                Toast.makeText(context, "Catatan disimpan", Toast.LENGTH_SHORT).show()
            },
            onOpenQty = {
                selectedItemId = null
                qtyTarget = selected
            }
        )
    }

    val target = qtyTarget
    if (target != null) {
        QtySheet(
            item = target,
            onDismiss = { qtyTarget = null },
            onSave = { delta, mode, detail ->
                vm.addManual(target.id, delta, mode, detail)
                qtyTarget = null
                Toast.makeText(context, "Ditambahkan +$delta pcs", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showFinish && !readOnly) {
        FinishDialog(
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
}

private fun shareSummary(context: Context, state: RekapUiState) {
    val session = state.session ?: return
    val text = SummaryBuilder.build(session, state.items, state.logs)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Rekap ${session.nama}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(send, "Bagikan ringkasan selisih"))
    } catch (_: Exception) {
    }
}

@Composable
private fun FilterChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).clip(RoundedCornerShape(9.dp))
            .background(if (selected) Soa.Ink else Soa.White)
            .border(1.dp, if (selected) Soa.Ink else Color(0xFFDCE3EB), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = if (selected) Soa.White else Soa.Ink2,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(Modifier.width(5.dp))
        Text(
            count.toString(),
            color = if (selected) Color(0xA6FFFFFF) else Color(0xFF8091A5),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CheckBoxSquare(checked: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(20.dp).clip(RoundedCornerShape(5.dp))
            .background(if (checked) Soa.Accent else Soa.White)
            .border(1.5.dp, if (checked) Soa.Accent else Color(0xFFC3CDD9), RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(13.dp), tint = Soa.White)
        }
    }
}

@Composable
private fun RekapRow(
    item: TransferItemEntity,
    readOnly: Boolean,
    onOpen: () -> Unit,
    onToggleCheck: () -> Unit
) {
    val status = ItemStatus.of(item.scannedQty, item.targetQty)
    val shape = RoundedCornerShape(11.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(enabled = !readOnly, onClick = onOpen)
            .padding(start = 4.dp, end = 9.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier.size(42.dp, 36.dp).clickable(enabled = !readOnly, onClick = onToggleCheck),
            contentAlignment = Alignment.Center
        ) {
            CheckBoxSquare(item.checkedOnPaper)
        }
        Text(
            "#${item.noUrut}", modifier = Modifier.width(26.dp).padding(top = 2.dp),
            color = Soa.Ink2, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
        )
        Column(Modifier.weight(1f).padding(end = 5.dp)) {
            Text(
                item.namaProduk, color = Soa.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.15).sp, lineHeight = 16.5.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(item.skuId, color = Soa.Muted, fontSize = 10.5.sp, letterSpacing = 0.2.sp)
            if (!item.note.isNullOrBlank()) {
                Spacer(Modifier.height(5.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFFF3F5F8))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(R.drawable.ic_pencil), null, Modifier.size(11.dp), tint = Color(0xFF7C8A9E))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        item.note, color = Color(0xFF526074), fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Column(Modifier.width(72.dp), horizontalAlignment = Alignment.End) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Soa.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)) {
                        append(item.scannedQty.toString())
                    }
                    withStyle(SpanStyle(color = Soa.Muted, fontSize = 10.5.sp)) { append(" / ${item.targetQty}") }
                },
                fontSize = 10.5.sp, color = Soa.Muted
            )
            Spacer(Modifier.height(4.dp))
            StatusBadge(status, text = Formats.badgeText(item))
        }
    }
}

@Composable
private fun UnknownLogsList(state: RekapUiState, readOnly: Boolean, onDelete: (Long) -> Unit) {
    if (state.unknownLogs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Tidak ada scan di luar list EDP.", color = Soa.Muted, fontSize = 12.sp)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        item {
            Text(
                "Scan yang tidak ada di list EDP. Qty-nya tidak masuk ke target.",
                color = Soa.Muted, fontSize = 10.5.sp, lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
            )
        }
        items(state.unknownLogs, key = { it.id }) { log ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Soa.White)
                    .border(1.dp, Soa.Line, RoundedCornerShape(11.dp))
                    .padding(start = 12.dp, end = 6.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(log.rawBarcode, color = Soa.Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${log.namaProdukSnapshot} · ${Formats.timeHms(log.timestamp)}",
                        color = Soa.Muted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Text("+${log.deltaQty}", color = Soa.Purple, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                if (!readOnly) {
                    IconBtn(
                        icon = R.drawable.ic_trash,
                        contentDescription = "Hapus scan",
                        onClick = { onDelete(log.id) },
                        size = 40.dp, iconSize = 16.dp, tint = Color(0xFF8091A5)
                    )
                } else {
                    Spacer(Modifier.width(4.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailSheet(
    item: TransferItemEntity,
    onDismiss: () -> Unit,
    onSave: (note: String, checked: Boolean) -> Unit,
    onOpenQty: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember(item.id) { mutableStateOf(item.note.orEmpty()) }
    var checked by remember(item.id) { mutableStateOf(item.checkedOnPaper) }
    val status = ItemStatus.of(item.scannedQty, item.targetQty)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            SheetTop("Catatan Item", "#${item.noUrut} · ${item.skuId}", onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.namaProduk, modifier = Modifier.weight(1f),
                        color = Soa.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(status, text = Formats.badgeText(item))
                }
                Spacer(Modifier.height(4.dp))
                Text("${item.scannedQty} / ${item.targetQty} pcs ter-scan", color = Soa.Muted, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                FieldLabel("Catatan")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 200) note = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Contoh: dus penyok, kurang 1 rim", color = Soa.Faint, fontSize = 12.5.sp) },
                    textStyle = TextStyle(fontSize = 13.sp, color = Soa.Ink, fontFamily = InterFamily),
                    shape = RoundedCornerShape(11.dp),
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Soa.Accent,
                        unfocusedBorderColor = Soa.Line,
                        cursorColor = Soa.Accent,
                        focusedContainerColor = Soa.White,
                        unfocusedContainerColor = Soa.White
                    )
                )
                Spacer(Modifier.height(4.dp))
                Text("${note.length} / 200 karakter", color = Soa.Muted, fontSize = 9.5.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clickable { checked = !checked }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CheckBoxSquare(checked)
                    Spacer(Modifier.width(9.dp))
                    Text("Sudah diceklis di kertas EDP", color = Soa.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(
                        text = "Input Qty / Dus",
                        onClick = onOpenQty,
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_plus,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                    PrimaryButton(
                        text = "Simpan",
                        onClick = { onSave(note, checked) },
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ic_check,
                        height = 50.dp,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun FinishDialog(state: RekapUiState, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    var checked by remember { mutableStateOf(false) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp)).background(Soa.White)
                .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 16.dp)
        ) {
            Text(
                "Tandai transfer order selesai?", color = Soa.Ink, fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.35).sp
            )
            Spacer(Modifier.height(3.dp))
            Text("${state.session?.nama ?: ""} · ${state.total} item", color = Soa.Muted, fontSize = 10.5.sp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Soa.Bg)
                    .border(1.dp, Soa.LineSoft, RoundedCornerShape(11.dp))
                    .padding(vertical = 10.dp, horizontal = 4.dp)
            ) {
                DialogStat("PAS", state.pas, Soa.Green, Modifier.weight(1f))
                DialogStat("KURANG", state.kurang, Soa.Amber, Modifier.weight(1f))
                DialogStat("LEBIH", state.lebih, Soa.Red, Modifier.weight(1f))
                DialogStat("BELUM", state.belum, Soa.BadgeGrey, Modifier.weight(1f))
            }
            Spacer(Modifier.height(11.dp))
            val selisih = state.kurang + state.lebih
            val message = if (selisih > 0 || state.belum > 0) {
                "Masih ada $selisih item berselisih dan ${state.belum} item belum di-scan. Order yang selesai tetap bisa dibuka kembali dari arsip."
            } else {
                "Semua item sudah PAS. Order akan diarsipkan dan tetap bisa dibuka kembali dari Beranda."
            }
            InfoLine(message)
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(Soa.LineSoft))
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).clickable { checked = !checked },
                verticalAlignment = Alignment.Top
            ) {
                CheckBoxSquare(checked, Modifier.padding(top = 1.dp))
                Spacer(Modifier.width(9.dp))
                Column {
                    Text("Kertas EDP sudah diceklis manual", color = Soa.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Saya sudah mencocokkan hasil scan dengan kertas continuous form.",
                        color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Batal", onDismiss, Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp)
                PrimaryButton(
                    text = "Tandai Selesai",
                    onClick = { if (checked) onConfirm() },
                    modifier = Modifier.weight(1f),
                    enabled = checked,
                    iconRes = R.drawable.ic_flag,
                    height = 48.dp,
                    fontSize = 12.5.sp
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

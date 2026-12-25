package com.agentsdeck.soascanner.ui.scan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.ScanLogEntity
import com.agentsdeck.soascanner.data.TransferItemEntity
import com.agentsdeck.soascanner.model.ItemStatus
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.StatusBadge
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchSheet(
    items: List<TransferItemEntity>,
    onDismiss: () -> Unit,
    onPick: (TransferItemEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, items) {
        val q = query.trim()
        if (q.isEmpty()) items
        else items.filter { it.skuId.contains(q, ignoreCase = true) || it.namaProduk.contains(q, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            SheetTop("Cari Item", "Ketik ID atau sebagian nama produk", onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    placeholder = { Text("Contoh: 0012345 atau PAPER", color = Soa.Faint, fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_search), null, Modifier.size(18.dp), tint = Soa.Muted)
                    },
                    textStyle = TextStyle(fontSize = 13.sp, color = Soa.Ink, fontFamily = InterFamily),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Soa.Accent,
                        unfocusedBorderColor = Soa.Line,
                        cursorColor = Soa.Accent,
                        focusedContainerColor = Soa.White,
                        unfocusedContainerColor = Soa.White
                    )
                )
                Spacer(Modifier.height(10.dp))
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        Text("Item tidak ditemukan.", color = Soa.Muted, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 390.dp)) {
                        items(filtered, key = { it.id }) { item ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onPick(item) }.padding(vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        item.namaProduk, color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text("#${item.noUrut} · ${item.skuId}", color = Soa.Muted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Soa.Ink)) { append("${item.scannedQty}") }
                                            withStyle(SpanStyle(color = Soa.Muted)) { append(" / ${item.targetQty}") }
                                        },
                                        fontSize = 11.5.sp, color = Soa.Muted
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    val status = ItemStatus.of(item.scannedQty, item.targetQty)
                                    StatusBadge(status, text = Formats.badgeText(item))
                                }
                            }
                            ThinDivider(color = Soa.LineSoft)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
    sessionName: String,
    logs: List<ScanLogEntity>,
    items: List<TransferItemEntity>,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            SheetTop(
                "Riwayat Scan",
                "$sessionName · ${logs.size} log · terbaru di atas",
                onDismiss
            )
            Spacer(Modifier.height(8.dp))
            if (logs.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    Text("Belum ada riwayat scan.", color = Soa.Muted, fontSize = 12.sp)
                }
            } else {
                LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 480.dp)) {
                    items(logs, key = { it.id }) { log ->
                        val item = log.transferItemId?.let { id -> items.firstOrNull { it.id == id } }
                        HistoryRow(log = log, item = item, onDelete = { onDelete(log.id) })
                        ThinDivider(color = Soa.LineSoft)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Hapus satu log = kurangi qty item terkait. Tidak bisa dibatalkan.",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                color = Soa.Muted, fontSize = 9.5.sp, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HistoryRow(log: ScanLogEntity, item: TransferItemEntity?, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(61.dp)) {
            Text(Formats.timeHms(log.timestamp), color = Soa.Ink2, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            val modeColor = when (log.inputMode) {
                ScanLogEntity.MODE_MULTIPLIER -> Soa.Accent
                ScanLogEntity.MODE_MANUAL -> Soa.Muted
                else -> Color(0xFF8091A5)
            }
            Text(log.inputMode, color = modeColor, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
        }
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (item == null) log.namaProdukSnapshot else item.namaProduk,
                color = if (item == null) Soa.Purple else Soa.Ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            if (item == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("TIDAK DI LIST", color = Soa.Purple, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp)
                    Text(" · ${log.rawBarcode}", color = Soa.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text("#${item.noUrut} · ${item.skuId}", color = Soa.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("+${log.deltaQty}", color = Soa.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
            if (!log.multiplierDetail.isNullOrBlank()) {
                Text(log.multiplierDetail, color = Soa.Muted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        IconBtn(
            icon = R.drawable.ic_trash,
            contentDescription = "Hapus log",
            onClick = onDelete,
            size = 40.dp,
            iconSize = 17.dp,
            tint = Color(0xFF8091A5)
        )
    }
}

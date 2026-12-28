package com.agentsdeck.soascanner.ui.outbound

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.InputMode
import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.StepperBox
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats
import com.agentsdeck.soascanner.util.SkuNormalizer

/** Bottom sheet qty untuk modul Transfer Order: qty langsung atau mode dus (dus x isi). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutboundQtySheet(
    targetSku: String?,
    targetName: String?,
    onDismiss: () -> Unit,
    onSave: (sku: String, delta: Int, mode: InputMode, detail: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) }
    var sku by remember(targetSku) { mutableStateOf(targetSku.orEmpty()) }
    var direct by remember(targetSku) { mutableStateOf("") }
    var dus by remember(targetSku) { mutableStateOf("") }
    var isi by remember(targetSku) { mutableStateOf("") }

    val skuClean = SkuNormalizer.normalize(sku)
    val directQty = direct.toIntOrNull() ?: 0
    val dusQty = dus.toIntOrNull() ?: 0
    val isiQty = isi.toIntOrNull() ?: 0
    val delta = if (tab == 0) directQty else dusQty * isiQty
    val mode = if (tab == 0) InputMode.MANUAL else InputMode.MULTIPLIER
    val detail = if (tab == 1 && delta > 0) "${dusQty}x${isiQty}" else null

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
                "Input Qty",
                if (targetSku != null) "Tambah qty untuk SKU ${targetSku}" else "Input SKU manual + qty",
                onDismiss
            )
            Spacer(Modifier.height(10.dp))

            if (targetSku != null) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(10.dp)).background(Soa.Bg)
                        .border(1.dp, Soa.LineSoft, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        targetName?.takeIf { it.isNotBlank() && it != "-" } ?: "Nama produk belum ada",
                        color = if (targetName != null && targetName != "-") Soa.Ink else Soa.Muted,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text("SKU ${targetSku}", color = Soa.Muted, fontSize = 10.5.sp)
                }
                Spacer(Modifier.height(8.dp))
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    FieldLabel("SKU / ID Barang")
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it.replace("\n", " ").trim().take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(11.dp),
                        placeholder = { Text("Contoh: 208405222", color = Soa.Faint, fontSize = 13.sp) },
                        textStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Soa.Ink, fontFamily = InterFamily),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Soa.Accent,
                            unfocusedBorderColor = Soa.InputBorder,
                            cursorColor = Soa.Accent,
                            focusedContainerColor = Soa.White,
                            unfocusedContainerColor = Soa.White,
                            focusedTextColor = Soa.Ink,
                            unfocusedTextColor = Soa.Ink
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            OutboundQtyTabs(selected = tab, onSelect = { tab = it })
            Spacer(Modifier.height(13.dp))

            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (tab == 0) {
                    FieldLabel("TAMBAH LANGSUNG")
                    Spacer(Modifier.height(6.dp))
                    StepperBox(value = direct, onValueChange = { direct = it }, modifier = Modifier.fillMaxWidth())
                } else {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1.05f)) {
                            FieldLabel("JUMLAH DUS")
                            Spacer(Modifier.height(6.dp))
                            StepperBox(value = dus, onValueChange = { dus = it }, modifier = Modifier.fillMaxWidth())
                        }
                        Text("×", modifier = Modifier.padding(bottom = 17.dp), color = Soa.Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Column(Modifier.weight(1f)) {
                            FieldLabel("ISI PER DUS · PCS")
                            Spacer(Modifier.height(6.dp))
                            StepperBox(value = isi, onValueChange = { isi = it }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                Spacer(Modifier.height(13.dp))

                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Soa.AccentSoft)
                        .border(1.dp, Soa.AccentBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 13.dp, vertical = 11.dp)
                ) {
                    Text("HASIL TAMBAHAN", color = Color(0xFF3F67BF), fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        val expr = when {
                            tab == 0 -> if (directQty > 0) "+$directQty" else "—"
                            dusQty > 0 && isiQty > 0 -> "$dusQty × $isiQty"
                            else -> "—"
                        }
                        Text(expr, color = Color(0xFF1E3A8A), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text(delta.toString(), color = Soa.Accent, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp)
                        Spacer(Modifier.width(3.dp))
                        Text("pcs", color = Soa.Accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 3.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = if (delta > 0) "Simpan +$delta pcs" else "Simpan",
                    onClick = { onSave(skuClean, delta, mode, detail) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = delta > 0 && skuClean.isNotEmpty(),
                    iconRes = R.drawable.ic_plus,
                    height = 54.dp
                )
            }
        }
    }
}

@Composable
private fun OutboundQtyTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(Soa.LineSoft))
        Row(Modifier.align(Alignment.BottomStart), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            OutboundQtyTab("Tambah Langsung", selected == 0) { onSelect(0) }
            OutboundQtyTab("Mode Dus / Kali", selected == 1) { onSelect(1) }
        }
    }
}

@Composable
private fun OutboundQtyTab(label: String, active: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Text(
            label,
            modifier = Modifier.padding(top = 8.dp, bottom = 9.dp),
            color = if (active) Soa.Accent else Soa.Muted,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
        )
        Box(
            Modifier.fillMaxWidth().height(2.5.dp)
                .background(if (active) Soa.Accent else Color.Transparent, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutboundHistorySheet(
    sessionName: String,
    logs: List<OutboundLogEntity>,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(logs, query) {
        val q = query.trim()
        if (q.isEmpty()) logs
        else logs.filter {
            it.skuId.contains(q, ignoreCase = true) || (it.namaProduk ?: "").contains(q, ignoreCase = true)
        }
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
            SheetTop("Riwayat Scan", "$sessionName · ${logs.size} log", onDismiss)
            if (logs.isNotEmpty()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
            Spacer(Modifier.height(8.dp))
            when {
                logs.isEmpty() -> Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    Text("Belum ada riwayat scan.", color = Soa.Muted, fontSize = 12.sp)
                }
                filtered.isEmpty() -> Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                    Text("Produk tidak ditemukan.", color = Soa.Muted, fontSize = 12.sp)
                }
                else -> LazyColumn(Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(max = 480.dp)) {
                    items(filtered, key = { it.id }) { log ->
                        OutboundHistoryRow(log = log, onDelete = { onDelete(log.id) })
                        ThinDivider(color = Soa.LineSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun OutboundHistoryRow(log: OutboundLogEntity, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(58.dp)) {
            Text(Formats.timeHms(log.timestamp), color = Soa.Ink2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            val hasName = !log.namaProduk.isNullOrBlank() && log.namaProduk != "-"
            Text(
                if (hasName) log.namaProduk!! else "Nama belum ada",
                color = if (hasName) Soa.Ink else Soa.Muted,
                fontSize = 12.5.sp,
                fontWeight = if (hasName) FontWeight.SemiBold else FontWeight.Medium,
                fontStyle = if (hasName) FontStyle.Normal else FontStyle.Italic,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(log.skuId, color = Soa.Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(6.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("+${log.qty}", color = Soa.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
            val modeLabel = when (log.inputMode) {
                OutboundLogEntity.MODE_MULTIPLIER -> "DUS" + (if (!log.multiplierDetail.isNullOrBlank()) " ${log.multiplierDetail}" else "")
                OutboundLogEntity.MODE_MANUAL -> "MANUAL"
                else -> "SCAN"
            }
            Text(modeLabel, color = Soa.Muted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
        IconBtn(
            icon = R.drawable.ic_trash, contentDescription = "Hapus log", onClick = onDelete,
            size = 40.dp, iconSize = 17.dp, tint = Color(0xFF8091A5)
        )
    }
}

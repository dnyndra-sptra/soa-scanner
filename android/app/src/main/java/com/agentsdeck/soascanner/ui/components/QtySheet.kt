package com.agentsdeck.soascanner.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.InputMode
import com.agentsdeck.soascanner.data.TransferItemEntity
import com.agentsdeck.soascanner.model.ItemStatus
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa

/**
 * Bottom sheet untuk menambah qty secara manual (tab 1) atau mode dus / kali (tab 2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QtySheet(
    item: TransferItemEntity,
    onDismiss: () -> Unit,
    onSave: (delta: Int, mode: InputMode, detail: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(0) }
    var direct by remember(item.id) { mutableStateOf("") }
    var dus by remember(item.id) { mutableStateOf("") }
    var isi by remember(item.id) { mutableStateOf("") }

    val directQty = direct.toIntOrNull() ?: 0
    val dusQty = dus.toIntOrNull() ?: 0
    val isiQty = isi.toIntOrNull() ?: 0
    val delta = if (tab == 0) directQty else dusQty * isiQty
    val mode = if (tab == 0) InputMode.MANUAL else InputMode.MULTIPLIER
    val detail = if (tab == 1 && delta > 0) "${dusQty}x${isiQty}" else null
    val after = item.scannedQty + delta
    val forecast = if (delta > 0) ItemStatus.of(after, item.targetQty) else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            SheetTop("Input Qty", "Tambah qty tanpa scan barcode", onDismiss)
            Spacer(Modifier.height(10.dp))

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Soa.Bg)
                    .border(1.dp, Soa.LineSoft, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(item.namaProduk, color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.1).sp, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                Text(
                    "#${item.noUrut} · ${item.skuId} · Target ${item.targetQty} · Ter-scan ${item.scannedQty}",
                    color = Soa.Muted, fontSize = 10.5.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            QtyTabs(selected = tab, onSelect = { tab = it })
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
                        Text(
                            "×",
                            modifier = Modifier.padding(bottom = 17.dp),
                            color = Soa.Muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                        )
                        Column(Modifier.weight(1f)) {
                            FieldLabel("ISI PER DUS · PCS")
                            Spacer(Modifier.height(6.dp))
                            StepperBox(value = isi, onValueChange = { isi = it }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                Spacer(Modifier.height(13.dp))

                // Kotak pratinjau hasil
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
                        Text(
                            delta.toString(),
                            color = Soa.Accent, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.8).sp
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("pcs", color = Soa.Accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    if (forecast != null) {
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x24204ED8)))
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val c = statusColor(forecast)
                            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(12.dp), tint = c)
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "Setelah simpan: $after / ${item.targetQty} · ${forecast.label}",
                                color = c, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                InfoLine(
                    if (delta <= 0) "Isi qty terlebih dahulu untuk melihat pratinjau."
                    else if (tab == 0) "Dicatat di Riwayat Scan sebagai +$directQty."
                    else "Dicatat di Riwayat Scan sebagai +$delta ($detail)."
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = if (delta > 0) "Simpan +$delta pcs" else "Simpan",
                    onClick = { onSave(delta, mode, detail) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = delta > 0,
                    iconRes = R.drawable.ic_plus,
                    height = 54.dp
                )
            }
        }
    }
}

@Composable
private fun QtyTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(Soa.LineSoft))
        Row(Modifier.align(Alignment.BottomStart), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            QtyTab("Tambah Langsung", selected == 0) { onSelect(0) }
            QtyTab("Mode Dus / Kali", selected == 1) { onSelect(1) }
        }
    }
}

@Composable
private fun QtyTab(label: String, active: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Text(
            label,
            modifier = Modifier.padding(top = 8.dp, bottom = 9.dp),
            color = if (active) Soa.Accent else Soa.Muted,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (active) Soa.Accent else Color.Transparent, RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
        )
    }
}

@Composable
fun StepperBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxDigits: Int = 4
) {
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Soa.White)
            .border(1.dp, Soa.InputBorder, RoundedCornerShape(11.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clickable {
                val n = value.toIntOrNull() ?: 0
                onValueChange(if (n <= 1) "0" else (n - 1).toString())
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_minus), null, Modifier.size(18.dp), tint = Soa.Ink2)
        }
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                onValueChange(raw.filter { it.isDigit() }.take(maxDigits))
            },
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = TextStyle(
                color = Soa.Ink, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp, textAlign = TextAlign.Center,
                fontFamily = InterFamily, fontFeatureSettings = "tnum"
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            cursorBrush = SolidColor(Soa.Accent),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text("0", color = Soa.Faint, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    inner()
                }
            }
        )
        Box(
            Modifier.size(44.dp).clickable {
                val n = value.toIntOrNull() ?: 0
                onValueChange((n + 1).coerceAtMost(9999).toString())
            },
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(18.dp), tint = Soa.Ink2)
        }
    }
}

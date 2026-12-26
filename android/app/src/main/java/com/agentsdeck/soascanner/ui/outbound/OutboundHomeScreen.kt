package com.agentsdeck.soascanner.ui.outbound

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.OutboundSessionEntity
import com.agentsdeck.soascanner.data.OutboundSummary
import com.agentsdeck.soascanner.ui.components.BottomDock
import com.agentsdeck.soascanner.ui.components.ChromeTop
import com.agentsdeck.soascanner.ui.components.ConfirmActionDialog
import com.agentsdeck.soascanner.ui.components.Dot
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.GroupHeader
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.PillTag
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.TextInputSheet
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats

@Composable
fun OutboundHomeScreen(
    onBack: () -> Unit,
    onOpenSession: (OutboundSummary) -> Unit,
    onCreatedSession: (Long) -> Unit
) {
    val context = LocalContext.current
    val vm: OutboundHomeViewModel = viewModel()
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    var showNew by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<OutboundSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<OutboundSummary?>(null) }
    var deleteAllOpen by remember { mutableStateOf(false) }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        ChromeTop(
            title = "Transfer Order",
            onBack = onBack
        )

        val active = summaries.filter { it.session.status == OutboundSessionEntity.AKTIF }
        val done = summaries.filter { it.session.status == OutboundSessionEntity.SELESAI }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
        ) {
            item {
                SectionLabel("Sesi", right = "${summaries.size} sesi · ${active.size} aktif")
                Spacer(Modifier.height(2.dp))
            }
            if (summaries.isEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    EmptyOutboundCard()
                }
            }
            if (active.isNotEmpty()) {
                item { GroupHeader("Aktif", active.size, Soa.Green) }
                items(active, key = { it.session.id }) { summary ->
                    OutboundSessionCard(
                        summary = summary,
                        onClick = { onOpenSession(summary) },
                        onRename = { renameTarget = summary },
                        onDelete = { deleteTarget = summary },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
            if (done.isNotEmpty()) {
                item { GroupHeader("Selesai", done.size, Soa.Faint) }
                items(done, key = { it.session.id }) { summary ->
                    OutboundSessionCard(
                        summary = summary,
                        onClick = { onOpenSession(summary) },
                        onRename = { renameTarget = summary },
                        onDelete = { deleteTarget = summary },
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
            if (summaries.isNotEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Hapus semua sesi",
                            color = Soa.Red, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { deleteAllOpen = true }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        BottomDock {
            PrimaryButton(
                text = "Buat Sesi Baru",
                onClick = { showNew = true },
                modifier = Modifier.fillMaxWidth(),
                iconRes = R.drawable.ic_plus,
                height = 54.dp
            )
        }
    }

    if (showNew) {
        NewOutboundSessionSheet(
            defaultTitle = remember { vm.suggestTitle() },
            onDismiss = { showNew = false },
            onCreate = { title, autoLookup ->
                showNew = false
                vm.create(title, autoLookup) { id ->
                    Toast.makeText(context, "Sesi dibuat — mulai scan", Toast.LENGTH_SHORT).show()
                    onCreatedSession(id)
                }
            }
        )
    }

    val target = renameTarget
    if (target != null) {
        TextInputSheet(
            title = "Ganti Nama Sesi",
            subtitle = "${target.uniqueItems} SKU · ${target.totalQty} pcs",
            label = "Judul Sesi",
            initial = target.session.judul,
            helper = null,
            maxChars = 60,
            saveLabel = "Simpan Nama",
            infoText = null,
            onDismiss = { renameTarget = null },
            onSave = { newName ->
                vm.rename(target.session.id, newName)
                renameTarget = null
                Toast.makeText(context, "Nama sesi diperbarui", Toast.LENGTH_SHORT).show()
            }
        )
    }

    val del = deleteTarget
    if (del != null) {
        ConfirmActionDialog(
            title = "Hapus sesi?",
            message = "\"${del.session.judul}\" beserta ${del.logCount} transaksi dan ${del.uniqueItems} SKU akan dihapus permanen.",
            confirmText = "Hapus",
            danger = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.delete(del.session.id)
                deleteTarget = null
                Toast.makeText(context, "Sesi dihapus", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (deleteAllOpen) {
        ConfirmActionDialog(
            title = "Hapus semua sesi?",
            message = "Semua ${summaries.size} sesi Transfer Order beserta log scan-nya akan dihapus permanen. Cache nama produk tetap disimpan.",
            confirmText = "Hapus Semua",
            danger = true,
            onDismiss = { deleteAllOpen = false },
            onConfirm = {
                deleteAllOpen = false
                vm.deleteAll()
                Toast.makeText(context, "Semua sesi dihapus", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun EmptyOutboundCard() {
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp)
            .clip(RoundedCornerShape(13.dp)).background(Soa.White)
            .border(1.dp, Soa.Line, RoundedCornerShape(13.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Text("Belum ada sesi", color = Soa.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Tap Buat Sesi Baru untuk mulai scan.",
            color = Soa.Muted, fontSize = 12.sp, lineHeight = 17.sp
        )
    }
}

@Composable
private fun OutboundSessionCard(
    summary: OutboundSummary,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = summary.session
    val active = s.status == OutboundSessionEntity.AKTIF
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.judul, modifier = Modifier.weight(1f),
                color = if (active) Soa.Ink else Soa.Ink2,
                fontSize = if (active) 15.5.sp else 14.sp,
                fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp,
                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            PillTag(
                text = if (active) "AKTIF" else "SELESAI",
                bg = if (active) Soa.GreenSoft else Color(0xFFEEF2F6),
                fg = if (active) Soa.Green else Soa.Muted
            )
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onRename),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_pencil), "Ganti nama sesi",
                    modifier = Modifier.size(16.dp), tint = Soa.Muted
                )
            }
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_trash), "Hapus sesi",
                    modifier = Modifier.size(16.dp), tint = Soa.Muted
                )
            }
        }
        Spacer(Modifier.height(1.dp))
        Text(
            "${Formats.dateTime(s.tanggalBuat)} · ${summary.uniqueItems} SKU · ${summary.totalQty} pcs",
            color = Soa.Muted, fontSize = 11.sp, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 6.dp)
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Soa.Ink2)) { append("${summary.totalQty}") }
                    withStyle(SpanStyle(color = Soa.Muted)) { append(" pcs · ") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Soa.Ink2)) { append("${summary.logCount}") }
                    withStyle(SpanStyle(color = Soa.Muted)) { append(" transaksi") }
                },
                fontSize = 10.5.sp, color = Soa.Muted
            )
            Spacer(Modifier.weight(1f))
            if (summary.missingName > 0) {
                Text("${summary.missingName} tanpa nama", color = Soa.Amber, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewOutboundSessionSheet(
    defaultTitle: String,
    onDismiss: () -> Unit,
    onCreate: (title: String, autoLookup: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(defaultTitle) }
    var autoLookup by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            SheetTop("Sesi Baru", "Transfer Order", onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                FieldLabel("Nama Sesi (opsional)")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.replace("\n", " ").take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    placeholder = { Text("Otomatis: tanggal & jam", color = Soa.Faint, fontSize = 12.5.sp) },
                    textStyle = TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Soa.Ink, fontFamily = InterFamily),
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

                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(Soa.Bg)
                        .border(1.dp, Soa.LineSoft, RoundedCornerShape(11.dp))
                        .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Nama Produk Otomatis", color = Soa.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (autoLookup) "Nama diambil dari API saat SKU masuk."
                            else "Nama diisi manual di Rekap.",
                            color = Soa.Muted, fontSize = 9.5.sp, lineHeight = 13.sp
                        )
                    }
                    Switch(
                        checked = autoLookup,
                        onCheckedChange = { autoLookup = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Soa.White,
                            checkedTrackColor = Soa.Accent,
                            uncheckedThumbColor = Soa.White,
                            uncheckedTrackColor = Color(0xFFCBD5E1),
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = "Mulai Scan",
                    onClick = { onCreate(title.trim(), autoLookup) },
                    modifier = Modifier.fillMaxWidth(),
                    iconRes = R.drawable.ic_scan,
                    height = 54.dp
                )
            }
        }
    }
}

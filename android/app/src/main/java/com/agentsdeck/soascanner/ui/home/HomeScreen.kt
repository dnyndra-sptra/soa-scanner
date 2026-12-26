package com.agentsdeck.soascanner.ui.home

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.SessionEntity
import com.agentsdeck.soascanner.data.SessionSummary
import com.agentsdeck.soascanner.ui.components.BottomDock
import com.agentsdeck.soascanner.ui.components.ConfirmActionDialog
import com.agentsdeck.soascanner.ui.components.Dot
import com.agentsdeck.soascanner.ui.components.FieldLabel
import com.agentsdeck.soascanner.ui.components.GroupHeader
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.PillTag
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.ProgressBar
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SheetTop
import com.agentsdeck.soascanner.ui.components.SoaSheetHandle
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa
import com.agentsdeck.soascanner.util.Formats

@Composable
fun HomeScreen(
    onBack: () -> Unit,
    onImport: () -> Unit,
    onOpenSession: (SessionSummary) -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val vm: HomeViewModel = viewModel()
    val summaries by vm.summaries.collectAsStateWithLifecycle()
    var renameTarget by remember { mutableStateOf<SessionSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<SessionSummary?>(null) }
    var deleteAllOpen by remember { mutableStateOf(false) }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        Column(Modifier.fillMaxWidth().background(Soa.White)) {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).padding(start = 4.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBtn(R.drawable.ic_back, "Kembali ke pilih modul", onBack, size = 46.dp, tint = Soa.Ink)
                    Image(
                        painter = painterResource(R.drawable.logo_gramedia),
                        contentDescription = "Gramedia",
                        modifier = Modifier.height(18.dp).aspectRatio(264.6f / 45.46f),
                        colorFilter = ColorFilter.tint(Soa.Ink)
                    )
                    Box(Modifier.padding(horizontal = 10.dp).size(1.dp, 22.dp).background(Soa.Line))
                    Text("Recek EDP", color = Soa.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                    Spacer(Modifier.weight(1f))
                    IconBtn(R.drawable.ic_sliders, "Pengaturan", onSettings, size = 48.dp, tint = Soa.Ink2)
                }
            }
            ThinDivider()
        }

        val actives = summaries.filter { it.session.status == SessionEntity.AKTIF }
        val done = summaries.filter { it.session.status == SessionEntity.SELESAI }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
        ) {
            item {
                SectionLabel("Daftar Transfer Order", right = "${summaries.size} order · ${actives.size} aktif")
                Spacer(Modifier.height(2.dp))
            }
            if (summaries.isEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    EmptyHomeCard()
                }
            }
            if (actives.isNotEmpty()) {
                item { GroupHeader("Aktif", actives.size, Soa.Accent) }
                items(actives, key = { it.session.id }) { summary ->
                    SessionCard(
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
                    SessionCard(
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
                            "Hapus semua order",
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
                text = "Import File EDP",
                onClick = onImport,
                modifier = Modifier.fillMaxWidth(),
                iconRes = R.drawable.ic_plus,
                height = 54.dp
            )
        }
    }

    val target = renameTarget
    if (target != null) {
        RenameSheet(
            summary = target,
            onDismiss = { renameTarget = null },
            onSave = { newName ->
                vm.rename(target.session.id, newName)
                renameTarget = null
                Toast.makeText(context, "Nama transfer order diperbarui", Toast.LENGTH_SHORT).show()
            }
        )
    }

    val del = deleteTarget
    if (del != null) {
        ConfirmActionDialog(
            title = "Hapus transfer order?",
            message = "\"${del.session.nama}\" beserta ${del.total} item dan riwayat scan-nya akan dihapus permanen.",
            confirmText = "Hapus",
            danger = true,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                vm.delete(del.session.id)
                deleteTarget = null
                Toast.makeText(context, "Transfer order dihapus", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (deleteAllOpen) {
        ConfirmActionDialog(
            title = "Hapus semua order?",
            message = "Semua ${summaries.size} order Recek EDP beserta item dan riwayat scan-nya akan dihapus permanen.",
            confirmText = "Hapus Semua",
            danger = true,
            onDismiss = { deleteAllOpen = false },
            onConfirm = {
                deleteAllOpen = false
                vm.deleteAll()
                Toast.makeText(context, "Semua order dihapus", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun EmptyHomeCard() {
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp)
            .clip(RoundedCornerShape(13.dp)).background(Soa.White)
            .border(1.dp, Soa.Line, RoundedCornerShape(13.dp))
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Text("Belum ada order", color = Soa.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Import file EDP (.xlsx, .csv, .docx) untuk mulai.",
            color = Soa.Muted, fontSize = 12.sp, lineHeight = 17.sp
        )
    }
}

@Composable
private fun SessionCard(
    summary: SessionSummary,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = summary.session
    val active = s.status == SessionEntity.AKTIF
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(onClick = onClick)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.nama,
                modifier = Modifier.weight(1f),
                color = if (active) Soa.Ink else Soa.Ink2,
                fontSize = if (active) 15.5.sp else 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            PillTag(
                text = if (active) "AKTIF" else "SELESAI",
                bg = if (active) Soa.AccentSoft else Color(0xFFEEF2F6),
                fg = if (active) Soa.Accent else Soa.Muted
            )
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onRename),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_pencil),
                    contentDescription = "Ganti nama transfer order",
                    modifier = Modifier.size(16.dp),
                    tint = Soa.Muted
                )
            }
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_trash), "Hapus transfer order",
                    modifier = Modifier.size(16.dp), tint = Soa.Muted
                )
            }
        }

        if (active) {
            Spacer(Modifier.height(1.dp))
            Text(
                "${s.namaFile} · ${Formats.dateTime(s.tanggalImport)}",
                color = Soa.Muted, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().padding(end = 6.dp), verticalAlignment = Alignment.Bottom) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = Soa.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)) { append(summary.pas.toString()) }
                        withStyle(SpanStyle(color = Soa.Muted, fontSize = 11.5.sp)) { append(" / ${summary.total} ") }
                        withStyle(SpanStyle(color = Soa.Green, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)) { append("PAS") }
                    },
                    modifier = Modifier.weight(1f),
                    fontSize = 11.5.sp,
                    color = Soa.Muted
                )
                val pct = if (summary.total > 0) ((summary.pas * 100f) / summary.total + 0.5f).toInt() else 0
                Text("$pct%", color = Soa.Muted, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(5.dp))
            ProgressBar(
                fraction = if (summary.total > 0) summary.pas.toFloat() / summary.total else 0f,
                modifier = Modifier.padding(end = 6.dp),
                height = 6.dp
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(end = 6.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(13.dp)
            ) {
                StatWithDot(Soa.Amber, summary.kurang, "kurang")
                StatWithDot(Soa.Red, summary.lebih, "lebih")
                StatWithDot(Soa.Faint, summary.belum, "belum")
            }
        } else {
            Spacer(Modifier.height(1.dp))
            Text(
                buildAnnotatedString {
                    append("${s.namaFile} · ${Formats.dateShort(s.tanggalImport)} · ")
                    withStyle(SpanStyle(color = Soa.Green, fontWeight = FontWeight.Bold)) {
                        append("${summary.pas}/${summary.total} PAS")
                    }
                },
                color = Soa.Muted, fontSize = 11.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun StatWithDot(color: Color, count: Int, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Spacer(Modifier.width(5.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Soa.Ink2, fontWeight = FontWeight.Bold)) { append(count.toString()) }
                withStyle(SpanStyle(color = Soa.Muted)) { append(" $label") }
            },
            fontSize = 11.sp,
            color = Soa.Muted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenameSheet(
    summary: SessionSummary,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val session = summary.session
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(session.id) { mutableStateOf(session.nama) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            SheetTop("Ganti Nama", "${summary.total} item", onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                FieldLabel("Nama Transfer Order")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.replace("\n", "").take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Soa.Ink,
                        fontFamily = InterFamily,
                        letterSpacing = (-0.1).sp
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Soa.Accent,
                        unfocusedBorderColor = Soa.InputBorder,
                        cursorColor = Soa.Accent,
                        focusedContainerColor = Soa.White,
                        unfocusedContainerColor = Soa.White,
                        focusedTextColor = Soa.Ink,
                        unfocusedTextColor = Soa.Ink
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (name.isNotBlank()) onSave(name.trim()) })
                )
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = "Simpan Nama",
                    onClick = { onSave(name.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank(),
                    iconRes = R.drawable.ic_check,
                    height = 54.dp
                )
            }
        }
    }
}

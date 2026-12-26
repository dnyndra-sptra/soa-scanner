package com.agentsdeck.soascanner.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.ui.components.AppCard
import com.agentsdeck.soascanner.ui.components.ChromeTop
import com.agentsdeck.soascanner.ui.components.OutlineButton
import com.agentsdeck.soascanner.ui.components.PrimaryButton
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.Soa

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vm: SettingsViewModel = viewModel()
    val debounce by vm.debounceMs.collectAsStateWithLifecycle()
    val sound by vm.soundEnabled.collectAsStateWithLifecycle()
    val keepOn by vm.keepScreenOn.collectAsStateWithLifecycle()
    val lookupStore by vm.lookupStoreNumber.collectAsStateWithLifecycle()
    val lookupEntity by vm.lookupEntity.collectAsStateWithLifecycle()
    val lookupBaseUrl by vm.lookupBaseUrl.collectAsStateWithLifecycle()

    var confirmReset by remember { mutableStateOf(false) }
    var deleteStep by remember { mutableIntStateOf(0) }
    var editLookup by remember { mutableStateOf<LookupField?>(null) }

    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        ChromeTop(title = "Pengaturan", onBack = onBack)

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).navigationBarsPadding()
        ) {
            Spacer(Modifier.height(14.dp))
            SectionLabel("Scanner", right = "Berlaku untuk semua order")
            Spacer(Modifier.height(8.dp))
            AppCard {
                Column(Modifier.padding(12.dp)) {
                    Text("Debounce barcode", color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Jeda minimum sebelum barcode yang sama dihitung lagi. Barcode harus keluar dulu dari kamera (± 0,6 dtk) agar tidak terhitung ganda.",
                        color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.5.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    DebounceSegmented(selected = debounce, onSelect = { vm.setDebounce(it) })
                }
                ThinDivider(color = Soa.LineSoft)
                ToggleRow(
                    title = "Bunyi & getar",
                    desc = "Nada berbeda untuk Kurang, PAS, Lebih, dan Tidak di List.",
                    checked = sound,
                    onCheckedChange = { vm.setSoundEnabled(it) }
                )
                ThinDivider(color = Soa.LineSoft)
                ToggleRow(
                    title = "Layar tetap menyala",
                    desc = "Berlaku hanya saat berada di layar Scan.",
                    checked = keepOn,
                    onCheckedChange = { vm.setKeepScreenOn(it) }
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Lookup Produk", right = "Transfer Order")
            Spacer(Modifier.height(8.dp))
            AppCard {
                SettingValueRow(
                    iconRes = R.drawable.ic_search,
                    title = "Store Number",
                    value = lookupStore,
                    onClick = { editLookup = LookupField.STORE }
                )
                ThinDivider(color = Soa.LineSoft)
                SettingValueRow(
                    iconRes = R.drawable.ic_file,
                    title = "Entity",
                    value = lookupEntity,
                    onClick = { editLookup = LookupField.ENTITY }
                )
                ThinDivider(color = Soa.LineSoft)
                SettingValueRow(
                    iconRes = R.drawable.ic_info,
                    title = "Endpoint API",
                    value = lookupBaseUrl,
                    onClick = { editLookup = LookupField.BASE_URL }
                )
                ThinDivider(color = Soa.LineSoft)
                Column(Modifier.padding(12.dp)) {
                    Text("Tanpa login & captcha", color = Soa.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Nama produk diambil dari API SOA Mobile berdasarkan SKU yang di-scan, lalu disimpan di cache lokal. Kalau offline / API gagal, scan tetap jalan memakai cache atau nama manual.",
                        color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.5.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Order & Data")
            Spacer(Modifier.height(8.dp))
            AppCard {
                LinkRow(
                    iconRes = R.drawable.ic_history,
                    title = "Reset order aktif",
                    desc = "Kembalikan semua qty ter-scan ke 0.",
                    onClick = { confirmReset = true }
                )
                ThinDivider(color = Soa.LineSoft)
                LinkRow(
                    iconRes = R.drawable.ic_trash,
                    title = "Hapus semua data order",
                    desc = "Perlu konfirmasi 2 langkah.",
                    onClick = { deleteStep = 1 },
                    titleColor = Soa.Red
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Tentang")
            Spacer(Modifier.height(8.dp))
            AppCard {
                Column(Modifier.padding(12.dp)) {
                    Text("Format file", color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Recek Transfer Order: Excel (.xlsx), CSV, Word (.docx — tabel pertama).\nTransfer Order: export .xlsx, .docx, .pptx, .pdf.",
                        color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.5.sp
                    )
                }
                ThinDivider(color = Soa.LineSoft)
                Column(Modifier.padding(12.dp)) {
                    Text("SOA Scanner 1.1.2", color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(3.dp))
                    Text("Offline-first · data tersimpan di perangkat ini.", color = Soa.Muted, fontSize = 10.sp)
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "Identitas visual: Gramedia\nDibuat untuk operator mutasi & packing",
                modifier = Modifier.fillMaxWidth(),
                color = Soa.Muted, fontSize = 10.sp, lineHeight = 16.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
        }
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset order aktif?",
            message = "Semua qty ter-scan dan riwayat scan pada order AKTIF terakhir akan dihapus. Item dan target tetap utuh.",
            confirmText = "Reset",
            onDismiss = { confirmReset = false },
            onConfirm = {
                confirmReset = false
                vm.resetActiveSession { ok ->
                    Toast.makeText(
                        context,
                        if (ok) "Order aktif berhasil direset" else "Tidak ada order aktif untuk direset",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    when (deleteStep) {
        1 -> ConfirmDialog(
            title = "Hapus semua data order?",
            message = "Semua transfer order (Recek Transfer Order), sesi & log Transfer Order, dan cache nama produk akan dihapus dari perangkat ini.",
            confirmText = "Lanjutkan",
            onDismiss = { deleteStep = 0 },
            onConfirm = { deleteStep = 2 }
        )
        2 -> ConfirmDialog(
            title = "Yakin hapus permanen?",
            message = "Tindakan ini tidak bisa dibatalkan. Semua data order akan hilang dari perangkat.",
            confirmText = "Hapus Permanen",
            danger = true,
            onDismiss = { deleteStep = 0 },
            onConfirm = {
                deleteStep = 0
                vm.deleteAllSessions {
                    Toast.makeText(context, "Semua data order dihapus", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val editing = editLookup
    if (editing != null) {
        SettingEditDialog(
            title = when (editing) {
                LookupField.STORE -> "Store Number"
                LookupField.ENTITY -> "Entity"
                LookupField.BASE_URL -> "Endpoint API"
            },
            label = when (editing) {
                LookupField.STORE -> "Store Number"
                LookupField.ENTITY -> "Entity (DATAAREAID)"
                LookupField.BASE_URL -> "Endpoint API"
            },
            initial = when (editing) {
                LookupField.STORE -> lookupStore
                LookupField.ENTITY -> lookupEntity
                LookupField.BASE_URL -> lookupBaseUrl
            },
            helper = when (editing) {
                LookupField.STORE -> "Sama dengan kode toko / NIK login web"
                LookupField.ENTITY -> "Default: gam"
                LookupField.BASE_URL -> "Harus diakhiri /"
            },
            onDismiss = { editLookup = null },
            onSave = { value ->
                when (editing) {
                    LookupField.STORE -> vm.setLookupStoreNumber(value)
                    LookupField.ENTITY -> vm.setLookupEntity(value)
                    LookupField.BASE_URL -> vm.setLookupBaseUrl(value)
                }
                editLookup = null
                Toast.makeText(context, "Pengaturan lookup disimpan", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

private enum class LookupField { STORE, ENTITY, BASE_URL }

@Composable
private fun SettingValueRow(
    iconRes: Int,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, Modifier.size(17.dp), tint = Soa.Ink2)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(value, color = Soa.Muted, fontSize = 10.5.sp, maxLines = 2)
        }
        Spacer(Modifier.width(8.dp))
        Icon(painterResource(R.drawable.ic_pencil), null, Modifier.size(14.dp), tint = Color(0xFF8091A5))
    }
}

@Composable
private fun SettingEditDialog(
    title: String,
    label: String,
    initial: String,
    helper: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var value by remember(initial) { mutableStateOf(initial) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp)).background(Soa.White)
                .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 16.dp)
        ) {
            Text(title, color = Soa.Ink, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.35).sp)
            Spacer(Modifier.height(10.dp))
            Text(label.uppercase(), color = Soa.Muted, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.75.sp)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = value,
                onValueChange = { value = it.replace("\n", " ").trim().take(160) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(11.dp),
                textStyle = TextStyle(fontSize = 13.5.sp, color = Soa.Ink, fontWeight = FontWeight.SemiBold),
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
            Spacer(Modifier.height(5.dp))
            Text(helper, color = Soa.Muted, fontSize = 9.5.sp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Batal", onDismiss, Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp)
                PrimaryButton(
                    text = "Simpan",
                    onClick = { onSave(value) },
                    modifier = Modifier.weight(1f),
                    enabled = value.isNotBlank(),
                    height = 48.dp,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
private fun DebounceSegmented(selected: Int, onSelect: (Int) -> Unit) {
    val options = listOf(800 to "Cepat · 800 ms", 1200 to "Normal · 1200 ms", 2000 to "Aman · 2000 ms")
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(Color(0xFFEDF1F5)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (ms, label) ->
            val active = selected == ms
            Box(
                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (active) Soa.White else Color.Transparent)
                    .border(1.dp, if (active) Soa.Line else Color.Transparent, RoundedCornerShape(7.dp))
                    .clickable { onSelect(ms) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label, color = if (active) Soa.Ink else Soa.Muted,
                    fontSize = 10.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1, softWrap = false
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, desc: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Soa.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(desc, color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.5.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Soa.White,
                checkedTrackColor = Soa.Accent,
                uncheckedThumbColor = Soa.White,
                uncheckedTrackColor = Color(0xFFCBD5E1),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun LinkRow(
    iconRes: Int,
    title: String,
    desc: String,
    onClick: () -> Unit,
    titleColor: Color = Soa.Ink
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), null, Modifier.size(17.dp), tint = Soa.Ink2)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(desc, color = Soa.Muted, fontSize = 10.sp, lineHeight = 14.5.sp)
        }
        Spacer(Modifier.width(8.dp))
        Icon(painterResource(R.drawable.ic_arrow_right), null, Modifier.size(15.dp), tint = Color(0xFF8091A5))
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    danger: Boolean = false
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp)).background(Soa.White)
                .padding(start = 16.dp, end = 16.dp, top = 17.dp, bottom = 16.dp)
        ) {
            Text(title, color = Soa.Ink, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.35).sp)
            Spacer(Modifier.height(6.dp))
            Text(message, color = Soa.Ink2, fontSize = 11.sp, lineHeight = 16.sp)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Batal", onDismiss, Modifier.weight(1f), height = 48.dp, fontSize = 12.5.sp)
                PrimaryButton(
                    text = confirmText,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                    fontSize = 12.5.sp,
                    bg = if (danger) Soa.Red else Soa.Accent
                )
            }
        }
    }
}

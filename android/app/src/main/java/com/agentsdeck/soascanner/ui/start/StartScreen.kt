package com.agentsdeck.soascanner.ui.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.ui.components.Dot
import com.agentsdeck.soascanner.ui.components.InfoLine
import com.agentsdeck.soascanner.ui.components.IconBtn
import com.agentsdeck.soascanner.ui.components.SectionLabel
import com.agentsdeck.soascanner.ui.components.SystemBars
import com.agentsdeck.soascanner.ui.components.ThinDivider
import com.agentsdeck.soascanner.ui.theme.Soa

@Composable
fun StartScreen(
    onRecek: () -> Unit,
    onOutbound: () -> Unit,
    onSettings: () -> Unit
) {
    SystemBars(darkStatusIcons = true)

    Column(Modifier.fillMaxSize().background(Soa.Bg)) {
        Column(Modifier.fillMaxWidth().background(Soa.White)) {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().height(58.dp).padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_gramedia),
                        contentDescription = "Gramedia",
                        modifier = Modifier.height(19.dp).aspectRatio(264.6f / 45.46f),
                        colorFilter = ColorFilter.tint(Soa.Ink)
                    )
                    Box(Modifier.padding(horizontal = 12.dp).size(1.dp, 22.dp).background(Soa.Line))
                    Text("SOA Scanner", color = Soa.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
                    Spacer(Modifier.weight(1f))
                    IconBtn(R.drawable.ic_sliders, "Pengaturan", onSettings, size = 48.dp, tint = Soa.Ink2)
                }
            }
            ThinDivider()
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            SectionLabel("Pilih Modul", right = "2 modul")
            Spacer(Modifier.height(10.dp))

            ModuleCard(
                iconRes = R.drawable.ic_scan,
                title = "Recek Transfer Order",
                tag = "IMPORT EDP",
                desc = "Cocokkan hasil scan dengan file EDP (Excel, CSV, Word) dan ceklis kertas continuous form.",
                bullets = listOf(
                    "Import file EDP + deteksi kolom otomatis",
                    "Quick +1, mode dus, undo & riwayat scan",
                    "Rekap urut kertas EDP, catatan, bagikan ringkasan"
                ),
                accent = Soa.Accent,
                accentSoft = Soa.AccentSoft,
                onClick = onRecek,
                testTag = "module_recek"
            )
            Spacer(Modifier.height(12.dp))
            ModuleCard(
                iconRes = R.drawable.ic_file,
                title = "Transfer Order",
                tag = "SCAN → REKAP → EXPORT",
                desc = "Catat barang yang dikirim ke EDP tanpa file EDP. Qty otomatis digabung per SKU dan nama produk diambil dari API.",
                bullets = listOf(
                    "Auto-pivot SUM(qty) per SKU + jumlah transaksi",
                    "Lookup nama produk otomatis + cache lokal",
                    "Export Excel, Word, PowerPoint, PDF"
                ),
                accent = Soa.Green,
                accentSoft = Soa.GreenSoft,
                onClick = onOutbound,
                testTag = "module_outbound"
            )

            Spacer(Modifier.height(16.dp))
            InfoLine("Data kedua modul tersimpan terpisah di perangkat. Modul lama (Recek Transfer Order) tetap berjalan seperti sebelumnya.")
        }

        Box(Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
            Text("Berjalan offline · data tersimpan di perangkat", color = Soa.Muted, fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun ModuleCard(
    iconRes: Int,
    title: String,
    tag: String,
    desc: String,
    bullets: List<String>,
    accent: androidx.compose.ui.graphics.Color,
    accentSoft: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(onClick = onClick)
            .padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), null, Modifier.size(22.dp), tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tag, color = accent, fontSize = 8.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(2.dp))
                Text(title, color = Soa.Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
            }
            Icon(painterResource(R.drawable.ic_arrow_right), null, Modifier.size(18.dp), tint = Soa.Faint)
        }
        Spacer(Modifier.height(9.dp))
        Text(desc, color = Soa.Ink2, fontSize = 11.5.sp, lineHeight = 16.5.sp)
        Spacer(Modifier.height(10.dp))
        bullets.forEach { b ->
            Row(Modifier.padding(bottom = 5.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 5.dp)) { Dot(accent, 5.dp) }
                Spacer(Modifier.width(7.dp))
                Text(b, color = Soa.Muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Soa.LineSoft))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Buka modul", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(5.dp))
            Icon(painterResource(R.drawable.ic_arrow_right), null, Modifier.size(14.dp), tint = accent)
        }
    }
}

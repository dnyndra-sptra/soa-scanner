package com.agentsdeck.soascanner.ui.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.ui.components.IconBtn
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
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModuleCard(
                iconRes = R.drawable.ic_scan,
                title = "Recek EDP",
                desc = "Cocokkan hasil scan dengan file EDP.",
                accent = Soa.Accent,
                accentSoft = Soa.AccentSoft,
                onClick = onRecek,
                testTag = "module_recek"
            )
            ModuleCard(
                iconRes = R.drawable.ic_file,
                title = "Transfer Order",
                desc = "Scan kirim & rekap per SKU.",
                accent = Soa.Green,
                accentSoft = Soa.GreenSoft,
                onClick = onOutbound,
                testTag = "module_outbound"
            )
        }
    }
}

@Composable
private fun ModuleCard(
    iconRes: Int,
    title: String,
    desc: String,
    accent: Color,
    accentSoft: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(iconRes), null, Modifier.size(22.dp), tint = accent)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Soa.Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
            Spacer(Modifier.height(2.dp))
            Text(desc, color = Soa.Muted, fontSize = 11.5.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        Icon(painterResource(R.drawable.ic_arrow_right), null, Modifier.size(18.dp), tint = Soa.Faint)
    }
}

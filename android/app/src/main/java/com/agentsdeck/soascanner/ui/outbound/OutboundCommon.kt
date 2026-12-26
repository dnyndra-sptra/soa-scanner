package com.agentsdeck.soascanner.ui.outbound

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.data.OutboundLogEntity
import com.agentsdeck.soascanner.ui.components.PillTag
import com.agentsdeck.soascanner.ui.theme.Soa

@Composable
fun OutboundLookupToggle(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    editable: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(Soa.White)
            .border(1.dp, Soa.Line, shape)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Tambahkan Nama Produk Otomatis",
                color = if (editable) Soa.Ink else Soa.Muted,
                fontSize = 12.5.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                if (enabled) "Aktif · nama diambil dari API SOA Mobile, cache disimpan lokal"
                else "Nonaktif · nama produk diisi manual di layar Rekap",
                color = Soa.Muted, fontSize = 9.5.sp, lineHeight = 13.sp
            )
        }
        Spacer(Modifier.width(6.dp))
        Switch(
            checked = enabled,
            onCheckedChange = onChange,
            enabled = editable,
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
fun OutboundLookupBanner(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(Soa.AmberSoft)
            .border(1.dp, Color(0xFFF2DDB6), shape)
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(painterResource(R.drawable.ic_info), null, Modifier.padding(top = 1.dp).size(14.dp), tint = Soa.Amber)
        Spacer(Modifier.width(7.dp))
        Text(
            "Lookup otomatis nonaktif sementara (pakai cache/manual)." + if (message.isNotBlank()) " $message" else "",
            color = Soa.AmberDeep, fontSize = 10.sp, lineHeight = 14.sp, modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            "Coba lagi",
            color = Soa.Accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onRetry).padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

fun lookupStatusLabel(status: String): String = when (status) {
    OutboundLogEntity.LOOKUP_CACHED -> "CACHE"
    OutboundLogEntity.LOOKUP_API_OK -> "API"
    OutboundLogEntity.LOOKUP_OFF -> "OFF"
    else -> "FALLBACK"
}

@Composable
fun LookupStatusPill(status: String, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OutboundLogEntity.LOOKUP_CACHED -> Soa.GreenSoft to Soa.Green
        OutboundLogEntity.LOOKUP_API_OK -> Soa.AccentSoft to Soa.Accent
        OutboundLogEntity.LOOKUP_FALLBACK -> Soa.AmberSoft to Soa.Amber
        else -> Soa.SlateSoft to Soa.Muted
    }
    PillTag(text = lookupStatusLabel(status), bg = bg, fg = fg, modifier = modifier)
}

/** Warna badge kecil untuk status "nama belum ada". */
@Composable
fun MissingNameHint(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Text(
        "$count nama belum ada",
        color = Soa.Amber, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = modifier
    )
}

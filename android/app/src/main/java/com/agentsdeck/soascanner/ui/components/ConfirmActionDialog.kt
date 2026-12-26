package com.agentsdeck.soascanner.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agentsdeck.soascanner.ui.theme.Soa

/** Dialog konfirmasi aksi (hapus / reset). Tombol utama bisa merah untuk aksi berbahaya. */
@Composable
fun ConfirmActionDialog(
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
            Text(message, color = Soa.Ink2, fontSize = 11.5.sp, lineHeight = 16.5.sp)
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

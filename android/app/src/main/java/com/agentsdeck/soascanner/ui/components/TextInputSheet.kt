package com.agentsdeck.soascanner.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.ui.theme.InterFamily
import com.agentsdeck.soascanner.ui.theme.Soa

/** Bottom sheet generik untuk satu input teks (ganti nama sesi, edit nama produk). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextInputSheet(
    title: String,
    subtitle: String? = null,
    label: String,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    placeholder: String = "",
    helper: String? = null,
    infoText: String? = null,
    maxChars: Int = 60,
    saveLabel: String = "Simpan",
    allowEmpty: Boolean = false
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var value by remember(initial) { mutableStateOf(initial) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Soa.White,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = { SoaSheetHandle() },
        scrimColor = Soa.Scrim
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
            SheetTop(title, subtitle, onDismiss)
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                FieldLabel(label)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.replace("\n", " ").take(maxChars) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(11.dp),
                    placeholder = { Text(placeholder, color = Soa.Faint, fontSize = 13.sp) },
                    textStyle = TextStyle(
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Soa.Ink,
                        fontFamily = InterFamily, letterSpacing = (-0.1).sp
                    ),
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
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text("${value.length} / $maxChars karakter", color = Soa.Muted, fontSize = 9.5.sp, modifier = Modifier.weight(1f))
                    if (helper != null) Text(helper, color = Soa.Muted, fontSize = 9.5.sp)
                }
                if (infoText != null) {
                    Spacer(Modifier.height(10.dp))
                    InfoLine(infoText)
                }
                Spacer(Modifier.height(14.dp))
                PrimaryButton(
                    text = saveLabel,
                    onClick = { onSave(value.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = allowEmpty || value.isNotBlank(),
                    iconRes = R.drawable.ic_check,
                    height = 54.dp
                )
            }
        }
    }
}

@Composable
internal fun OutlineTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Soa.Accent,
    unfocusedBorderColor = Soa.Line,
    cursorColor = Soa.Accent,
    focusedContainerColor = Soa.White,
    unfocusedContainerColor = Soa.White,
    focusedTextColor = Soa.Ink,
    unfocusedTextColor = Soa.Ink
)

internal val MutedSmall = Color(0xFF64748B)

package com.agentsdeck.soascanner.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R
import com.agentsdeck.soascanner.model.ItemStatus
import com.agentsdeck.soascanner.ui.theme.Soa

@Composable
fun AppIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, tint: Color = Soa.Ink2, size: Dp = 21.dp) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = modifier.size(size),
        tint = tint
    )
}

@Composable
fun IconBtn(
    @DrawableRes icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Soa.Ink2,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    container: Color? = null,
    borderColor: Color? = null,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(if (container != null) Modifier.background(container) else Modifier)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = if (enabled) tint else tint.copy(alpha = 0.35f)
        )
    }
}

@Composable
fun SoaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    @DrawableRes trailingIconRes: Int? = null,
    height: Dp = 54.dp,
    fontSize: TextUnit = 15.sp,
    bg: Color = Soa.Accent,
    fg: Color = Soa.White,
    borderColor: Color? = null,
    fontWeight: FontWeight = FontWeight.Bold,
    shape: Shape = RoundedCornerShape(11.dp),
    iconSize: Dp = 18.dp
) {
    val dim = if (enabled) 1f else 0.36f
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (bg == Color.Transparent) bg else bg.copy(alpha = bg.alpha * (if (enabled) 1f else 0.4f)))
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor.copy(alpha = borderColor.alpha * dim), shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Icon(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(iconSize), tint = fg.copy(alpha = dim))
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            color = fg.copy(alpha = dim),
            fontSize = fontSize,
            fontWeight = fontWeight,
            letterSpacing = (-0.1).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingIconRes != null) {
            Spacer(Modifier.width(5.dp))
            Icon(painterResource(trailingIconRes), contentDescription = null, modifier = Modifier.size(iconSize - 2.dp), tint = fg.copy(alpha = dim))
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    height: Dp = 54.dp,
    fontSize: TextUnit = 15.sp,
    bg: Color = Soa.Accent
) {
    SoaButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled, iconRes = iconRes, height = height, fontSize = fontSize, bg = bg)
}

@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    height: Dp = 52.dp,
    fontSize: TextUnit = 14.sp,
    fg: Color = Soa.Ink
) {
    SoaButton(
        text = text, onClick = onClick, modifier = modifier, enabled = enabled, iconRes = iconRes,
        height = height, fontSize = fontSize, bg = Soa.White, fg = fg,
        borderColor = Color(0xFFC7D1DD), fontWeight = FontWeight.SemiBold
    )
}

fun statusColor(status: ItemStatus): Color = when (status) {
    ItemStatus.BELUM -> Soa.BadgeGrey
    ItemStatus.KURANG -> Soa.Amber
    ItemStatus.PAS -> Soa.Green
    ItemStatus.LEBIH -> Soa.Red
    ItemStatus.TIDAK_DI_LIST -> Soa.Purple
}

@Composable
fun StatusBadge(status: ItemStatus, modifier: Modifier = Modifier, text: String = status.label) {
    Row(
        modifier = modifier
            .height(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(statusColor(status))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (status == ItemStatus.PAS) {
            Icon(painterResource(R.drawable.ic_check), null, Modifier.size(10.dp), tint = Soa.White)
            Spacer(Modifier.width(3.dp))
        }
        Text(
            text = text,
            color = Soa.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.35.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun PillTag(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(20.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = fg, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, maxLines = 1)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 6.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(99.dp)).background(color))
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, right: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(),
            modifier = Modifier.weight(1f),
            color = Soa.Muted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.9.sp
        )
        if (right != null) {
            Text(right, color = Soa.Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun GroupHeader(label: String, count: Int, dotColor: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 15.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(dotColor)
        Spacer(Modifier.width(6.dp))
        Text(label.uppercase(), color = Soa.Muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
        Spacer(Modifier.width(5.dp))
        Text("· $count", color = Soa.Faint, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
    }
}

@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = Soa.Green,
    track: Color = Soa.Track,
    height: Dp = 7.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
    }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Soa.White)
            .border(1.dp, Soa.Line, RoundedCornerShape(12.dp))
            .padding(padding),
        content = content
    )
}

@Composable
fun ThinDivider(color: Color = Soa.Line, modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = color)
}

@Composable
fun ChromeTop(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(Modifier.fillMaxWidth().background(Soa.White)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(56.dp)
                    .padding(start = if (onBack != null) 6.dp else 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconBtn(R.drawable.ic_back, "Kembali", onBack)
                }
                Column(Modifier.weight(1f).padding(start = if (onBack != null) 2.dp else 0.dp)) {
                    Text(title, color = Soa.Ink, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.15).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle != null) {
                        Text(subtitle, color = Soa.Muted, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                actions()
            }
        }
        ThinDivider()
    }
}

@Composable
fun BottomDock(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Soa.White)) {
        ThinDivider()
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            content = content
        )
    }
}

@Composable
fun SoaSheetHandle() {
    Box(Modifier.fillMaxWidth().padding(top = 9.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(38.dp, 4.dp).clip(RoundedCornerShape(99.dp)).background(Color(0xFFCBD5E1)))
    }
}

@Composable
fun SheetTop(title: String, subtitle: String? = null, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f).padding(top = 6.dp)) {
            Text(title, color = Soa.Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = Soa.Muted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconBtn(R.drawable.ic_close, "Tutup", onClose, size = 44.dp, iconSize = 20.dp)
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = Soa.Muted,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.75.sp
    )
}

@Composable
fun InfoLine(text: String, modifier: Modifier = Modifier, iconRes: Int = R.drawable.ic_info, iconTint: Color = Soa.Accent, fontSize: TextUnit = 10.5.sp) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Icon(painterResource(iconRes), null, Modifier.padding(top = 1.dp).size(13.dp), tint = iconTint)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Soa.Ink2, fontSize = fontSize, lineHeight = (fontSize.value * 1.42f).sp)
    }
}

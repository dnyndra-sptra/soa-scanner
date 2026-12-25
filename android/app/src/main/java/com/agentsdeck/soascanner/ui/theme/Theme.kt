package com.agentsdeck.soascanner.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agentsdeck.soascanner.R

object Soa {
    val White = Color(0xFFFFFFFF)
    val Bg = Color(0xFFF7F8FA)
    val Line = Color(0xFFE2E8F0)
    val LineSoft = Color(0xFFEDF1F6)
    val Track = Color(0xFFE8EDF3)
    val Ink = Color(0xFF0F172A)
    val Ink2 = Color(0xFF334155)
    val Muted = Color(0xFF64748B)
    val Faint = Color(0xFF94A3B8)
    val Accent = Color(0xFF1D4ED8)
    val AccentSoft = Color(0xFFE9F0FE)
    val AccentBorder = Color(0xFFD5E2FB)
    val Green = Color(0xFF16A34A)
    val GreenSoft = Color(0xFFE7F6EC)
    val Amber = Color(0xFFD97706)
    val AmberSoft = Color(0xFFFDF3E2)
    val AmberDeep = Color(0xFF92400E)
    val Red = Color(0xFFDC2626)
    val RedSoft = Color(0xFFFDECEC)
    val Purple = Color(0xFF7E22CE)
    val PurpleSoft = Color(0xFFF5EEFE)
    val SlateSoft = Color(0xFFF1F5F9)
    val InputBorder = Color(0xFFC9D3DF)
    val Scrim = Color(0x94060A11)
    val Dark = Color(0xFF0B1220)
    val CamBg = Color(0xFF1B222B)
    val BadgeGrey = Color(0xFF64748B)
}

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

private fun TextStyle.soa(): TextStyle = copy(
    fontFamily = InterFamily,
    fontFeatureSettings = "tnum",
    letterSpacing = 0.sp,
    lineHeight = TextUnit.Unspecified
)

private val Base = Typography()

val AppTypography: Typography = Typography(
    displayLarge = Base.displayLarge.soa(),
    displayMedium = Base.displayMedium.soa(),
    displaySmall = Base.displaySmall.soa(),
    headlineLarge = Base.headlineLarge.soa(),
    headlineMedium = Base.headlineMedium.soa(),
    headlineSmall = Base.headlineSmall.soa(),
    titleLarge = Base.titleLarge.soa(),
    titleMedium = Base.titleMedium.soa(),
    titleSmall = Base.titleSmall.soa(),
    bodyLarge = Base.bodyLarge.soa(),
    bodyMedium = Base.bodyMedium.soa(),
    bodySmall = Base.bodySmall.soa(),
    labelLarge = Base.labelLarge.soa(),
    labelMedium = Base.labelMedium.soa(),
    labelSmall = Base.labelSmall.soa()
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp)
)

private val SoaColors = lightColorScheme(
    primary = Soa.Accent,
    onPrimary = Soa.White,
    primaryContainer = Soa.AccentSoft,
    onPrimaryContainer = Soa.Accent,
    secondary = Soa.Ink,
    onSecondary = Soa.White,
    tertiary = Soa.Purple,
    background = Soa.Bg,
    onBackground = Soa.Ink,
    surface = Soa.White,
    onSurface = Soa.Ink,
    surfaceVariant = Soa.Bg,
    onSurfaceVariant = Soa.Muted,
    outline = Soa.Line,
    outlineVariant = Soa.Line,
    error = Soa.Red,
    onError = Soa.White
)

@Composable
fun SoaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SoaColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

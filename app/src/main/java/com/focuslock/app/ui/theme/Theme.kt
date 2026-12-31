package com.focuslock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BackgroundDark = Color(0xFF0B0F17)
val SurfaceDark = Color(0xFF131926)
val SurfaceVariantDark = Color(0xFF1C2436)
val SurfaceElevated = Color(0xFF232D42)

val AccentIndigo = Color(0xFF6C8CFF)
val AccentIndigoSoft = Color(0xFF22305A)
val AccentAmber = Color(0xFFF5B041)
val AccentAmberSoft = Color(0xFF3A2B14)
val AccentEmerald = Color(0xFF34D399)
val AccentEmeraldSoft = Color(0xFF12342A)
val AccentCrimson = Color(0xFFF87171)
val AccentCrimsonSoft = Color(0xFF3D191E)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)
val OutlineSubtle = Color(0xFF263147)

private val FocusLockColorScheme = darkColorScheme(
    primary = AccentIndigo,
    onPrimary = Color(0xFF0B1020),
    primaryContainer = AccentIndigoSoft,
    onPrimaryContainer = TextPrimary,
    secondary = AccentEmerald,
    onSecondary = Color(0xFF062118),
    secondaryContainer = AccentEmeraldSoft,
    onSecondaryContainer = AccentEmerald,
    tertiary = AccentAmber,
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = AccentAmberSoft,
    onTertiaryContainer = AccentAmber,
    background = BackgroundDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = AccentCrimson,
    errorContainer = AccentCrimsonSoft,
    onErrorContainer = AccentCrimson
)

private val FocusTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = TextPrimary
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        color = TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        color = TextSecondary,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        color = TextMuted,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun FocusLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusLockColorScheme,
        typography = FocusTypography,
        content = content
    )
}

package com.sanjay.pactlock.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warm paper and deep pine in light mode, near-black ink in dark mode.
// One accent (pine) for "held", amber for "waiting", red only for real problems.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1C5D45), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9EAE1), onPrimaryContainer = Color(0xFF0E3426),
    secondary = Color(0xFF5B6168), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E5DE), onSecondaryContainer = Color(0xFF22262B),
    tertiary = Color(0xFF8A5D0B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5E6C6), onTertiaryContainer = Color(0xFF3A2804),
    background = Color(0xFFF5F3EE), onBackground = Color(0xFF15171A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF15171A),
    surfaceVariant = Color(0xFFECE9E2), onSurfaceVariant = Color(0xFF5D6066),
    outline = Color(0xFFCFCBC2), outlineVariant = Color(0xFFE5E1D9),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFF9DEDC), onErrorContainer = Color(0xFF410E0B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8CCFAF), onPrimary = Color(0xFF07291C),
    primaryContainer = Color(0xFF173E2F), onPrimaryContainer = Color(0xFFCDEBDD),
    secondary = Color(0xFFB9BEC5), onSecondary = Color(0xFF1B1F24),
    secondaryContainer = Color(0xFF2A2E34), onSecondaryContainer = Color(0xFFE1E3E6),
    tertiary = Color(0xFFE8BC66), onTertiary = Color(0xFF2A1C02),
    tertiaryContainer = Color(0xFF3D2E0F), onTertiaryContainer = Color(0xFFF6E2B8),
    background = Color(0xFF0E1012), onBackground = Color(0xFFECEDEE),
    surface = Color(0xFF16191C), onSurface = Color(0xFFECEDEE),
    surfaceVariant = Color(0xFF1F2327), onSurfaceVariant = Color(0xFFA3A8AF),
    outline = Color(0xFF3A3F45), outlineVariant = Color(0xFF262A2F),
    error = Color(0xFFF2B8B5), onError = Color(0xFF3C1615),
    errorContainer = Color(0xFF3C1615), onErrorContainer = Color(0xFFF9DEDC),
)

private val AppType = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp),
        headlineMedium = t.headlineMedium.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
        titleLarge = t.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleMedium = t.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
        bodyLarge = t.bodyLarge.copy(fontSize = 16.sp, lineHeight = 23.sp),
        bodyMedium = t.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = t.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
        labelMedium = t.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun PactTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppType,
        shapes = AppShapes,
        content = content,
    )
}

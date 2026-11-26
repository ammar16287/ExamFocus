package com.ammar.examfocus.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ammar.examfocus.data.Accent
import com.ammar.examfocus.data.AppSettings
import com.ammar.examfocus.data.ThemeMode

val StreakOrange = Color(0xFFFF8A3D)

private data class Palette(
    val lPrimary: Long, val lContainer: Long, val lOnContainer: Long,
    val dPrimary: Long, val dOnPrimary: Long, val dContainer: Long, val dOnContainer: Long,
    val lSecondary: Long, val dSecondary: Long,
    val lSecondaryContainer: Long, val dSecondaryContainer: Long,
)

private fun paletteFor(accent: Accent) = when (accent) {
    Accent.INDIGO -> Palette(
        0xFF4F46E5, 0xFFE0E7FF, 0xFF1E1B4B,
        0xFFA5B4FC, 0xFF1E1B4B, 0xFF3730A3, 0xFFE0E7FF,
        0xFF0EA5E9, 0xFF7DD3FC, 0xFFE0F2FE, 0xFF0C4A6E,
    )
    Accent.TEAL -> Palette(
        0xFF0F766E, 0xFFCCFBF1, 0xFF042F2E,
        0xFF5EEAD4, 0xFF042F2E, 0xFF115E59, 0xFFCCFBF1,
        0xFF6366F1, 0xFFA5B4FC, 0xFFE0E7FF, 0xFF312E81,
    )
    Accent.ROSE -> Palette(
        0xFFE11D48, 0xFFFFE4E6, 0xFF4C0519,
        0xFFFDA4AF, 0xFF4C0519, 0xFF9F1239, 0xFFFFE4E6,
        0xFF8B5CF6, 0xFFC4B5FD, 0xFFEDE9FE, 0xFF4C1D95,
    )
    Accent.AMBER -> Palette(
        0xFFB45309, 0xFFFEF3C7, 0xFF451A03,
        0xFFFCD34D, 0xFF451A03, 0xFF92400E, 0xFFFEF3C7,
        0xFF0D9488, 0xFF5EEAD4, 0xFFCCFBF1, 0xFF134E4A,
    )
    Accent.FOREST -> Palette(
        0xFF15803D, 0xFFDCFCE7, 0xFF052E16,
        0xFF86EFAC, 0xFF052E16, 0xFF166534, 0xFFDCFCE7,
        0xFF0369A1, 0xFF7DD3FC, 0xFFE0F2FE, 0xFF0C4A6E,
    )
}

/** Swatch shown in the accent picker. */
fun accentSwatch(accent: Accent): Color = Color(paletteFor(accent).lPrimary)

private fun schemeFor(accent: Accent, dark: Boolean): ColorScheme {
    val p = paletteFor(accent)
    return if (dark) darkColorScheme(
        primary = Color(p.dPrimary),
        onPrimary = Color(p.dOnPrimary),
        primaryContainer = Color(p.dContainer),
        onPrimaryContainer = Color(p.dOnContainer),
        secondary = Color(p.dSecondary),
        secondaryContainer = Color(p.dSecondaryContainer),
        onSecondaryContainer = Color(0xFFE6E8F0),
        background = Color(0xFF0F1117),
        onBackground = Color(0xFFE6E8F0),
        surface = Color(0xFF0F1117),
        onSurface = Color(0xFFE6E8F0),
        surfaceVariant = Color(0xFF262A36),
        onSurfaceVariant = Color(0xFFB4B9C8),
        surfaceContainerLowest = Color(0xFF0B0D12),
        surfaceContainerLow = Color(0xFF151821),
        surfaceContainer = Color(0xFF1A1D27),
        surfaceContainerHigh = Color(0xFF20242F),
        surfaceContainerHighest = Color(0xFF282C38),
        outline = Color(0xFF4A5060),
        outlineVariant = Color(0xFF2E3340),
    ) else lightColorScheme(
        primary = Color(p.lPrimary),
        onPrimary = Color.White,
        primaryContainer = Color(p.lContainer),
        onPrimaryContainer = Color(p.lOnContainer),
        secondary = Color(p.lSecondary),
        secondaryContainer = Color(p.lSecondaryContainer),
        onSecondaryContainer = Color(0xFF101828),
        background = Color(0xFFF7F8FC),
        onBackground = Color(0xFF101828),
        surface = Color(0xFFF7F8FC),
        onSurface = Color(0xFF101828),
        surfaceVariant = Color(0xFFE7EAF3),
        onSurfaceVariant = Color(0xFF555E70),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFF0F2F8),
        surfaceContainerHigh = Color(0xFFEAEDF5),
        surfaceContainerHighest = Color(0xFFE3E7F0),
        outline = Color(0xFFB3BACB),
        outlineVariant = Color(0xFFDDE1EB),
    )
}

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = t.displaySmall.copy(fontWeight = FontWeight.Bold),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.1.sp),
    )
}

@Composable
fun AppSettings.isDarkTheme(): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun ExamFocusTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = settings.isDarkTheme()
    val context = LocalContext.current
    val scheme = if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        schemeFor(settings.accent, dark)
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
}

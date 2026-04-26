package tn.enicarthage.trackora.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import tn.enicarthage.trackora.data.repository.ThemeMode

data class StatusPalette(
    val livree: Color,
    val enCours: Color,
    val nonLivree: Color,
    val enAttente: Color,
    val reportee: Color,
    val confirmee: Color,
    val annulee: Color,
    val urgent: Color,
    val warning: Color
)

val LocalStatusPalette = staticCompositionLocalOf {
    StatusPalette(
        livree = StatusLivree,
        enCours = StatusEnCours,
        nonLivree = StatusNonLivree,
        enAttente = StatusEnAttente,
        reportee = StatusReportee,
        confirmee = StatusConfirmee,
        annulee = StatusAnnulee,
        urgent = UrgentRed,
        warning = WarningAmber
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = BrandPrimaryDark,
    onPrimary = Color(0xFF002171),
    primaryContainer = Color(0xFF1A237E),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = BrandSecondaryDark,
    onSecondary = Color(0xFF00363D),
    tertiary = BrandTertiaryDark,
    onTertiary = Color(0xFF381E72),
    background = Color(0xFF0B0E12),
    onBackground = Color(0xFFE3E2E6),
    surface = SurfaceDark,
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF1B1F24),
    onSurfaceVariant = Color(0xFFC2C7CE),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = BrandSecondary,
    onSecondary = Color.White,
    tertiary = BrandTertiary,
    onTertiary = Color.White,
    background = SurfaceLight,
    onBackground = Color(0xFF1A1C1E),
    surface = Color.White,
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFEEF1F5),
    onSurfaceVariant = Color(0xFF44474F),
    error = Color(0xFFB3261E),
    onError = Color.White
)

@Composable
fun TrackoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalStatusPalette provides LocalStatusPalette.current) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

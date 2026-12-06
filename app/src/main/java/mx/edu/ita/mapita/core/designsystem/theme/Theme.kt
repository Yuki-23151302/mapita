package mx.edu.ita.mapita.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores que Material 3 no cubre: estados semánticos (presente, retardo,
 * ausente, justificado…), dorado de ruta y colores de marca.
 */
@Immutable
data class MapitaExtendedColors(
    val brandDeep: Color,
    val brandMint: Color,
    val gold: Color,
    val goldContainer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val fieldContainer: Color,
    val fieldBorder: Color,
    val textSecondary: Color,
    val route: Color,
    /** Texto e íconos sobre el verde de marca ([brandDeep]); blanco en ambos temas. */
    val onBrand: Color,
    /** Texto de las insignias de estado sobre su contenedor suave. */
    val onSuccessContainer: Color,
    val onWarningContainer: Color,
    val onDangerContainer: Color,
    val onInfoContainer: Color,
    val onGoldContainer: Color,
    val isDark: Boolean,
)

private val LightExtended = MapitaExtendedColors(
    brandDeep = MapitaPalette.BrandDeep,
    brandMint = MapitaPalette.BrandMint,
    gold = MapitaPalette.Gold,
    goldContainer = MapitaPalette.GoldSoft,
    success = MapitaPalette.Success,
    successContainer = MapitaPalette.SuccessSoft,
    warning = MapitaPalette.Warning,
    warningContainer = MapitaPalette.WarningSoft,
    info = MapitaPalette.Info,
    infoContainer = MapitaPalette.InfoSoft,
    danger = MapitaPalette.Error,
    dangerContainer = MapitaPalette.ErrorSoft,
    fieldContainer = MapitaPalette.Cream,
    fieldBorder = MapitaPalette.CreamBorder,
    textSecondary = MapitaPalette.Neutral600,
    route = MapitaPalette.Gold,
    onBrand = MapitaPalette.White,
    onSuccessContainer = Color(0xFF1E6B3D),
    onWarningContainer = Color(0xFF7A5A00),
    onDangerContainer = Color(0xFF8E2424),
    onInfoContainer = Color(0xFF1C4F99),
    onGoldContainer = Color(0xFF6B5410),
    isDark = false,
)

/** Modo oscuro: superficies verde-carbón y acentos aclarados para conservar el contraste AA. */
private val DarkExtended = MapitaExtendedColors(
    brandDeep = MapitaPalette.BrandDeep,
    brandMint = MapitaPalette.BrandMint,
    gold = MapitaPalette.DarkGold,
    goldContainer = Color(0xFF3A3218),
    success = Color(0xFF5BC98A),
    successContainer = Color(0xFF173A27),
    warning = MapitaPalette.Warning,
    warningContainer = Color(0xFF3D3214),
    info = Color(0xFF7DB1F5),
    infoContainer = Color(0xFF1B2E4A),
    danger = Color(0xFFFF8A80),
    dangerContainer = Color(0xFF4A1E1E),
    fieldContainer = Color(0xFF1F2A25),
    fieldBorder = Color(0xFF4E5E56),
    textSecondary = MapitaPalette.DarkTextSecondary,
    route = MapitaPalette.DarkGold,
    onBrand = MapitaPalette.White,
    onSuccessContainer = Color(0xFFB8EDCB),
    onWarningContainer = Color(0xFFFBE3A6),
    onDangerContainer = Color(0xFFFFCDC8),
    onInfoContainer = Color(0xFFC9DDFB),
    onGoldContainer = Color(0xFFF3E3AE),
    isDark = true,
)

private val LightScheme = lightColorScheme(
    primary = MapitaPalette.GreenPrimary,
    onPrimary = MapitaPalette.White,
    primaryContainer = MapitaPalette.GreenSoft,
    onPrimaryContainer = MapitaPalette.GreenPrimary,
    secondary = MapitaPalette.GreenSecondary,
    onSecondary = MapitaPalette.White,
    secondaryContainer = MapitaPalette.GreenSoft,
    onSecondaryContainer = MapitaPalette.GreenPrimary,
    tertiary = MapitaPalette.Gold,
    onTertiary = MapitaPalette.Neutral900,
    tertiaryContainer = MapitaPalette.GoldSoft,
    onTertiaryContainer = MapitaPalette.Neutral900,
    error = MapitaPalette.Error,
    onError = MapitaPalette.White,
    errorContainer = MapitaPalette.ErrorSoft,
    onErrorContainer = Color(0xFF7A1C1C),
    background = MapitaPalette.Background,
    onBackground = MapitaPalette.Neutral900,
    surface = MapitaPalette.White,
    onSurface = MapitaPalette.Neutral900,
    surfaceVariant = MapitaPalette.Neutral100,
    onSurfaceVariant = MapitaPalette.Neutral600,
    surfaceContainerLowest = MapitaPalette.White,
    surfaceContainerLow = MapitaPalette.GreenSurface,
    surfaceContainer = MapitaPalette.Neutral100,
    surfaceContainerHigh = MapitaPalette.Neutral100,
    surfaceContainerHighest = MapitaPalette.Neutral200,
    outline = MapitaPalette.Neutral400,
    outlineVariant = MapitaPalette.Neutral200,
)

private val DarkScheme = darkColorScheme(
    primary = MapitaPalette.DarkPrimary,
    onPrimary = MapitaPalette.DarkOnPrimary,
    primaryContainer = MapitaPalette.GreenPrimary,
    onPrimaryContainer = MapitaPalette.GreenSoft,
    secondary = Color(0xFF95D5B2),
    onSecondary = MapitaPalette.DarkOnPrimary,
    secondaryContainer = Color(0xFF24493A),
    onSecondaryContainer = MapitaPalette.GreenSoft,
    tertiary = MapitaPalette.DarkGold,
    onTertiary = MapitaPalette.Neutral900,
    tertiaryContainer = Color(0xFF3A3218),
    onTertiaryContainer = Color(0xFFF3E3AE),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF5C1010),
    errorContainer = Color(0xFF4A1E1E),
    onErrorContainer = Color(0xFFFFCDC8),
    background = MapitaPalette.DarkBackground,
    onBackground = MapitaPalette.DarkText,
    surface = MapitaPalette.DarkSurface,
    onSurface = MapitaPalette.DarkText,
    surfaceVariant = Color(0xFF22302A),
    onSurfaceVariant = MapitaPalette.DarkTextSecondary,
    surfaceContainerLowest = MapitaPalette.DarkBackground,
    surfaceContainerLow = Color(0xFF16201C),
    surfaceContainer = Color(0xFF1C2722),
    surfaceContainerHigh = Color(0xFF22302A),
    surfaceContainerHighest = Color(0xFF2A3832),
    outline = Color(0xFF6B7C74),
    outlineVariant = Color(0xFF2E3B35),
)

private val LocalMapitaColors = staticCompositionLocalOf { LightExtended }

/**
 * Tema global de mapITA: esquema claro institucional y modo oscuro (Ajustes ›
 * Tema: sistema, claro u oscuro). El color dinámico se desactiva para conservar
 * la identidad verde/dorada.
 */
@Composable
fun MapitaTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMapitaColors provides if (darkTheme) DarkExtended else LightExtended) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = MapitaTypography,
            shapes = MapitaShapes,
            content = content,
        )
    }
}

/** Acceso a tokens extendidos: `MapitaTheme.colors.success`. */
object MapitaTheme {
    val colors: MapitaExtendedColors
        @Composable @ReadOnlyComposable get() = LocalMapitaColors.current
}

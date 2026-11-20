package mx.edu.ita.mapita.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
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

private val LocalMapitaColors = staticCompositionLocalOf { LightExtended }

/**
 * Tema global de mapITA. La app usa el esquema claro institucional
 * (el prototipo no define modo oscuro) y desactiva el color dinámico para
 * conservar la identidad verde/dorada.
 */
@Composable
fun MapitaTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMapitaColors provides LightExtended) {
        MaterialTheme(
            colorScheme = LightScheme,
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

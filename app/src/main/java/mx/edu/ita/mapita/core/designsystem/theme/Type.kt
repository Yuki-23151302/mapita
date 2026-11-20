package mx.edu.ita.mapita.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tipografía sans-serif con títulos en negrita (sistema de diseño de mapITA).
 *
 * Cuando se agreguen los archivos de Inter a `res/font/`, basta con cambiar
 * [MapitaFontFamily]; todos los estilos se actualizan desde aquí.
 */
val MapitaFontFamily: FontFamily = FontFamily.SansSerif

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = MapitaFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

val MapitaTypography = Typography(
    // H1: saludo / título de pantalla principal («Hola, Alumno»)
    displaySmall = style(32, 40, FontWeight.Bold),
    headlineLarge = style(28, 36, FontWeight.Bold),
    headlineMedium = style(24, 32, FontWeight.Bold),
    // H2: títulos de pantalla en barra superior
    headlineSmall = style(22, 28, FontWeight.Bold),
    // H3: títulos de sección («Próximas Clases», «Seguimiento»)
    titleLarge = style(20, 26, FontWeight.Bold),
    titleMedium = style(16, 22, FontWeight.SemiBold, 0.1),
    titleSmall = style(14, 20, FontWeight.SemiBold, 0.1),
    bodyLarge = style(16, 24, FontWeight.Normal, 0.2),
    bodyMedium = style(14, 20, FontWeight.Normal, 0.2),
    bodySmall = style(12, 16, FontWeight.Normal, 0.3),
    labelLarge = style(15, 20, FontWeight.SemiBold, 0.1),   // Botones
    labelMedium = style(12, 16, FontWeight.SemiBold, 0.4),  // Etiquetas de barra inferior / badges
    labelSmall = style(11, 16, FontWeight.Medium, 0.4),
)

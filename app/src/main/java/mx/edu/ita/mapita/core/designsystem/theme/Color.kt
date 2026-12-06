package mx.edu.ita.mapita.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Design tokens de color de mapITA (átomos del sistema de diseño).
 *
 * Fuente: Figura 13 del Protocolo de Investigación y prototipo de Figma.
 * Ninguna pantalla debe usar colores literales: siempre estos tokens o
 * `MaterialTheme.colorScheme` / `MapitaTheme.colors`.
 */
object MapitaPalette {
    // Marca (logotipo)
    val BrandDeep = Color(0xFF0C3C2E)       // Fondo del logotipo / splash
    val BrandMint = Color(0xFF71F2E9)       // «ITA» y nodos del isotipo

    // Verdes institucionales
    val GreenPrimary = Color(0xFF1B4332)    // Verde institucional primario
    val GreenSecondary = Color(0xFF2D6A4F)  // Verde secundario
    val GreenAccent = Color(0xFF52B788)     // Verde de acento
    val GreenSoft = Color(0xFFD8F3DC)       // Fondo suave
    val GreenSurface = Color(0xFFF1F8F3)    // Superficie de tarjetas sobre fondo blanco

    // Dorado y estados
    val Gold = Color(0xFFC9A227)            // Dorado de acento (ruta trazada, pendientes)
    val GoldSoft = Color(0xFFFBF1D0)
    val Warning = Color(0xFFF2C14E)         // Retardo
    val WarningSoft = Color(0xFFFDF0CC)
    val Error = Color(0xFFD64545)           // Ausente / error
    val ErrorSoft = Color(0xFFFBE3E3)
    val Info = Color(0xFF2F80ED)            // Justificado / información
    val InfoSoft = Color(0xFFE1ECFC)
    val Success = Color(0xFF2E9E5B)         // Presente / abierto
    val SuccessSoft = Color(0xFFDDF3E6)

    // Campos de texto del prototipo (crema)
    val Cream = Color(0xFFFFF8E1)
    val CreamBorder = Color(0xFFD9C98F)

    // Neutros
    val White = Color(0xFFFFFFFF)
    val Background = Color(0xFFF7FAF8)
    val Neutral100 = Color(0xFFF0F2F1)
    val Neutral200 = Color(0xFFDDE3E0)
    val Neutral400 = Color(0xFF9AA5A0)
    val Neutral600 = Color(0xFF5C6B64)      // Texto secundario (contraste AA sobre blanco)
    val Neutral900 = Color(0xFF16201C)      // Texto principal

    // Modo oscuro
    val DarkBackground = Color(0xFF0F1714)
    val DarkSurface = Color(0xFF17211D)
    val DarkText = Color(0xFFE3ECE7)
    val DarkTextSecondary = Color(0xFFA9B8B1)
    val DarkPrimary = Color(0xFF74C69D)     // Verde aclarado: contraste AA sobre fondo oscuro
    val DarkOnPrimary = Color(0xFF08281E)
    val DarkGold = Color(0xFFE0C15A)
}

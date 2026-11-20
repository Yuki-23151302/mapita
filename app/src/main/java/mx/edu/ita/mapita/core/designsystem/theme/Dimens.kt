package mx.edu.ita.mapita.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Escala de espaciado (múltiplos de 4 dp). */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp      // Margen lateral estándar de pantalla
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tamaños de ergonomía y accesibilidad (WCAG 2.1 · 2.5.5, Material). */
object Sizing {
    val MinTouchTarget = 48.dp      // Área táctil mínima en Android
    val ButtonHeight = 52.dp
    val TextFieldHeight = 56.dp
    val IconSm = 18.dp
    val IconMd = 24.dp
    val IconLg = 32.dp
    val IllustrationSize = 96.dp
    val BottomBarHeight = 72.dp
    val ContentMaxWidth = 600.dp    // Ancho máximo del contenido en tabletas / horizontal
}

/** Radios de esquina: tarjetas redondeadas del prototipo. */
object Radius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
}

val MapitaShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.sm),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xl),
)

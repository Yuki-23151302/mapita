package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/**
 * Tonos semánticos para comunicar estados de forma consistente en toda la app:
 * - [Warning]: retardo / pendiente
 * - [Success]: presente / resuelto / abierto
 * - [Danger]: ausente / rechazado / error / cerrado
 * - [Info]: justificado / en revisión
 * - [Gold]: destacado (ruta, pendiente administrativo)
 * - [Brand]: estado neutro institucional (programada, en curso)
 * - [Neutral]: finalizado / inactivo
 */
enum class BadgeTone { Success, Warning, Danger, Info, Gold, Brand, Neutral }

private data class ToneColors(val container: Color, val content: Color, val dot: Color)

@Composable
private fun BadgeTone.colors(): ToneColors {
    val ext = MapitaTheme.colors
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        BadgeTone.Success -> ToneColors(ext.successContainer, Color(0xFF1E6B3D), ext.success)
        BadgeTone.Warning -> ToneColors(ext.warningContainer, Color(0xFF7A5A00), ext.warning)
        BadgeTone.Danger -> ToneColors(ext.dangerContainer, Color(0xFF8E2424), ext.danger)
        BadgeTone.Info -> ToneColors(ext.infoContainer, Color(0xFF1C4F99), ext.info)
        BadgeTone.Gold -> ToneColors(ext.goldContainer, Color(0xFF6B5410), ext.gold)
        BadgeTone.Brand -> ToneColors(scheme.primaryContainer, scheme.primary, scheme.secondary)
        BadgeTone.Neutral -> ToneColors(scheme.surfaceVariant, scheme.onSurfaceVariant, scheme.outline)
    }
}

/**
 * Etiqueta de estado (badge) con punto de color + texto. El texto siempre
 * acompaña al color, para no depender solo del color (WCAG 1.4.1).
 */
@Composable
fun MapitaStatusBadge(
    text: String,
    tone: BadgeTone,
    modifier: Modifier = Modifier,
) {
    val c = tone.colors()
    Row(
        modifier = modifier
            .background(c.container, CircleShape)
            .padding(horizontal = Spacing.sm + Spacing.xxs, vertical = Spacing.xs)
            .semantics { contentDescription = "Estado: $text" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs + Spacing.xxs),
    ) {
        Box(Modifier.size(8.dp).background(c.dot, CircleShape))
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = c.content)
    }
}

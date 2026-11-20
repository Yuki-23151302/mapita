package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/** Variantes de tarjeta del prototipo. */
enum class MapitaCardStyle {
    /** Tarjeta blanca con borde sutil (listas: clases, eventos, reportes). */
    Surface,
    /** Tarjeta verde institucional (indicadores del panel, encabezados de rol). */
    Brand,
    /** Tarjeta seleccionada / destacada (borde verde). */
    Highlighted,
}

/**
 * Tarjeta base del sistema de diseño. Si recibe `onClick` toda la tarjeta es
 * un área táctil (≥ 48 dp de alto).
 */
@Composable
fun MapitaCard(
    modifier: Modifier = Modifier,
    style: MapitaCardStyle = MapitaCardStyle.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = when (style) {
        MapitaCardStyle.Brand -> CardDefaults.cardColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)
        else -> CardDefaults.cardColors(containerColor = scheme.surface, contentColor = scheme.onSurface)
    }
    val border = when (style) {
        MapitaCardStyle.Surface -> BorderStroke(1.dp, scheme.outlineVariant)
        MapitaCardStyle.Highlighted -> BorderStroke(2.dp, scheme.secondary)
        MapitaCardStyle.Brand -> null
    }
    val inner: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm), content = content)
    }
    val m = modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget)
    if (onClick != null) {
        Card(onClick = onClick, modifier = m, shape = MaterialTheme.shapes.large, colors = colors, border = border, content = inner)
    } else {
        Card(modifier = m, shape = MaterialTheme.shapes.large, colors = colors, border = border, content = inner)
    }
}

/**
 * Encabezado de sección (H3) con acción opcional a la derecha («Ver todo»).
 * Se marca como heading para navegación por encabezados en TalkBack.
 */
@Composable
fun MapitaSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(Sizing.IconMd))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            MapitaTextButton(text = actionLabel, onClick = onAction)
        }
    }
}

/** Indicador numérico del panel administrativo («Total edificios 4», «Alumnos 3,200»). */
@Composable
fun MapitaMetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    style: MapitaCardStyle = MapitaCardStyle.Brand,
    onClick: (() -> Unit)? = null,
) {
    MapitaCard(modifier = modifier, style = style, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(Sizing.IconLg))
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium)
                Text(value, style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

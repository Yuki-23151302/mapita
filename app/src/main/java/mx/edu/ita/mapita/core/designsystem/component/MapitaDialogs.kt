package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/**
 * Diálogo modal maestro (overlay). Se usa para confirmaciones, avisos de
 * cambio de salón y explicaciones de permisos.
 *
 * La acción principal va abajo (botón lleno) y la secundaria debajo de ella,
 * ambas a ancho completo para alcanzarlas con el pulgar.
 */
@Composable
fun MapitaDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    dismissLabel: String? = null,
    confirmStyle: MapitaButtonStyle = MapitaButtonStyle.Primary,
    confirmIcon: ImageVector? = null,
    body: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = icon?.let { { Icon(it, contentDescription = null, tint = iconTint, modifier = Modifier.size(Sizing.IconLg)) } },
        title = { Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                body?.invoke()
            }
        },
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MapitaButton(text = confirmLabel, onClick = onConfirm, style = confirmStyle, leadingIcon = confirmIcon)
                if (dismissLabel != null) {
                    MapitaButton(text = dismissLabel, onClick = onDismiss, style = MapitaButtonStyle.Outlined)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
    )
}

/**
 * Explicación previa / posterior a solicitar un permiso (ubicación, cámara,
 * notificaciones). Si el permiso fue denegado de forma permanente,
 * `confirmLabel` debe llevar a los ajustes del sistema.
 */
@Composable
fun MapitaPermissionDialog(
    title: String,
    rationale: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector = Icons.Outlined.LocationOff,
    dismissLabel: String = stringResource(R.string.action_not_now),
) = MapitaDialog(
    title = title,
    message = rationale,
    confirmLabel = confirmLabel,
    onConfirm = onConfirm,
    onDismiss = onDismiss,
    icon = icon,
    dismissLabel = dismissLabel,
)

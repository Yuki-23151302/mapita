package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/** Indicador de carga a pantalla completa o dentro de una sección. */
@Composable
fun MapitaLoadingState(
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.state_loading),
) {
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.xl).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        Text(
            message,
            modifier = Modifier.padding(top = Spacing.md),
            style = MaterialTheme.typography.bodyMedium,
            color = MapitaTheme.colors.textSecondary,
        )
    }
}

/**
 * Estado informativo centrado: vacío (sin clases, sin reportes, sin
 * resultados) o error. Siempre explica qué pasó y, si aplica, ofrece la
 * siguiente acción.
 */
@Composable
fun MapitaMessageState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.widthIn(max = Sizing.ContentMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(
                modifier = Modifier.size(Sizing.IllustrationSize).background(tint.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(Sizing.IconLg + Spacing.lg))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MapitaTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                MapitaButton(text = actionLabel, onClick = onAction, fillWidth = false, modifier = Modifier.padding(top = Spacing.sm))
            }
        }
    }
}

/** Estado vacío (sin datos). */
@Composable
fun MapitaEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) = MapitaMessageState(icon, title, message, modifier, MaterialTheme.colorScheme.secondary, actionLabel, onAction)

/** Estado de error con opción de reintentar. */
@Composable
fun MapitaErrorState(
    message: String,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.state_error_generic),
    onRetry: (() -> Unit)? = null,
) = MapitaMessageState(
    icon = Icons.Outlined.ErrorOutline,
    title = title,
    message = message,
    modifier = modifier,
    tint = MapitaTheme.colors.danger,
    actionLabel = onRetry?.let { stringResource(R.string.action_retry) },
    onAction = onRetry,
)

/**
 * Aviso persistente de modo sin conexión (offline-first): la app sigue
 * funcionando con los datos guardados en el dispositivo.
 */
@Composable
fun MapitaOfflineBanner(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = visible, enter = expandVertically(), exit = shrinkVertically(), modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MapitaTheme.colors.warningContainer)
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MapitaTheme.colors.onWarningContainer, modifier = Modifier.size(Sizing.IconSm))
            Text(stringResource(R.string.state_offline), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.onWarningContainer)
        }
    }
}

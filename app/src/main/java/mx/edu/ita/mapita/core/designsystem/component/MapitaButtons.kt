package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/** Jerarquía de botones del sistema de diseño. */
enum class MapitaButtonStyle {
    /** Acción principal de la pantalla («Iniciar Sesión», «Enviar Reporte»). Verde institucional. */
    Primary,
    /** Acción de navegación/ruta («Cómo Llegar», «Ver salón»). Verde secundario. */
    Secondary,
    /** Acción alternativa sin énfasis («Entendido», «Cancelar»). */
    Outlined,
    /** Acción destructiva («Rechazar», «Desactivar»). */
    Danger,
    /** Acción principal sobre fondo verde de marca (onboarding, encabezados oscuros). */
    OnBrand,
}

/**
 * Botón maestro de mapITA. Cubre estados habilitado, deshabilitado y cargando,
 * con altura mínima de 52 dp (área táctil ≥ 48 dp).
 *
 * Mientras `loading` es verdadero el botón ignora toques y anuncia el estado a
 * TalkBack, evitando envíos duplicados en formularios.
 */
@Composable
fun MapitaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MapitaButtonStyle = MapitaButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    fillWidth: Boolean = true,
) {
    val cargandoCd = stringResource(R.string.cd_loading)
    val base = modifier
        .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
        .defaultMinSize(minHeight = Sizing.ButtonHeight)
        .semantics { if (loading) stateDescription = cargandoCd }
    val clickable = enabled && !loading
    val content: @Composable () -> Unit = {
        ButtonContent(text = text, loading = loading, leadingIcon = leadingIcon)
    }
    val colors = MaterialTheme.colorScheme
    when (style) {
        MapitaButtonStyle.Primary, MapitaButtonStyle.Secondary, MapitaButtonStyle.Danger, MapitaButtonStyle.OnBrand -> {
            val container = when (style) {
                MapitaButtonStyle.Primary -> colors.primary
                MapitaButtonStyle.Secondary -> colors.secondary
                MapitaButtonStyle.OnBrand -> MapitaTheme.colors.brandMint
                else -> MapitaTheme.colors.danger
            }
            val contentColor = if (style == MapitaButtonStyle.OnBrand) MapitaTheme.colors.brandDeep else Color.White
            Button(
                onClick = { if (clickable) onClick() },
                modifier = base,
                enabled = enabled,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = container,
                    contentColor = contentColor,
                    disabledContainerColor = colors.surfaceContainerHighest,
                    disabledContentColor = colors.onSurfaceVariant,
                ),
            ) { content() }
        }

        MapitaButtonStyle.Outlined -> OutlinedButton(
            onClick = { if (clickable) onClick() },
            modifier = base,
            enabled = enabled,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.5.dp, if (enabled) colors.primary else colors.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primary),
        ) { content() }
    }
}

@Composable
private fun ButtonContent(text: String, loading: Boolean, leadingIcon: ImageVector?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        when {
            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(Sizing.IconSm),
                    strokeWidth = 2.dp,
                    color = LocalContentColor.current,
                )
                Spacer(Modifier.width(Spacing.sm))
            }
            leadingIcon != null -> {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(Sizing.IconSm))
                Spacer(Modifier.width(Spacing.sm))
            }
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Enlace de texto con área táctil de 48 dp («¿Olvidaste tu contraseña?», «Entrar como invitado»). */
@Composable
fun MapitaTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = Sizing.MinTouchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(Sizing.IconSm))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

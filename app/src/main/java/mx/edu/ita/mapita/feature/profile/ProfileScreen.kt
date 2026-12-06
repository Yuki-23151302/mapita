package mx.edu.ita.mapita.feature.profile

import mx.edu.ita.mapita.core.ui.Nombres
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ContactSupport
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.runtime.Composable
import mx.edu.ita.mapita.navigation.ContactoRoute
import mx.edu.ita.mapita.navigation.EstadisticasRoute
import mx.edu.ita.mapita.navigation.LegalRoute
import mx.edu.ita.mapita.navigation.ValorarRoute
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.SesionActiva
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Usuario

/** Sección «Perfil»: datos del usuario, accesos a ajustes/soporte y cierre de sesión. */
@Composable
fun ProfileScreen(
    sesion: SesionActiva,
    onCerrarSesion: () -> Unit,
    onIniciarSesion: () -> Unit,
    onAjustes: () -> Unit = {},
    onAyuda: () -> Unit = {},
    onDestino: (Any) -> Unit = {},
) {
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    MapitaScreen(title = stringResource(R.string.profile_title), contentWindowInsets = WindowInsets.statusBars) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = Sizing.ContentMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            val usuario = sesion.usuario
            if (usuario == null) {
                GuestCard(onIniciarSesion)
            } else {
                UserCard(usuario)
            }

            MapitaCard {
                OptionRow(Icons.Outlined.Settings, stringResource(R.string.profile_settings), stringResource(R.string.profile_settings_desc), enabled = true, onClick = onAjustes)
                HorizontalDivider()
                OptionRow(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.profile_support), stringResource(R.string.profile_support_desc), enabled = true, onClick = onAyuda)
            }
            MapitaCard {
                OptionRow(Icons.Outlined.BarChart, stringResource(R.string.drawer_stats), stringResource(R.string.profile_stats_desc), enabled = true, onClick = { onDestino(EstadisticasRoute) })
                HorizontalDivider()
                OptionRow(Icons.Outlined.ContactSupport, stringResource(R.string.drawer_contact), stringResource(R.string.profile_contact_desc), enabled = true, onClick = { onDestino(ContactoRoute) })
                HorizontalDivider()
                OptionRow(Icons.Outlined.StarRate, stringResource(R.string.drawer_rate), stringResource(R.string.profile_rate_desc), enabled = true, onClick = { onDestino(ValorarRoute) })
                HorizontalDivider()
                OptionRow(Icons.Outlined.Gavel, stringResource(R.string.drawer_legal), stringResource(R.string.profile_legal_desc), enabled = true, onClick = { onDestino(LegalRoute(0)) })
            }

            if (usuario != null) {
                MapitaButton(
                    text = stringResource(R.string.profile_logout),
                    onClick = { confirmarSalida = true },
                    style = MapitaButtonStyle.Outlined,
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                )
            }
        }
    }

    if (confirmarSalida) {
        MapitaDialog(
            icon = Icons.AutoMirrored.Outlined.Logout,
            title = stringResource(R.string.profile_logout_confirm_title),
            message = stringResource(R.string.profile_logout_confirm_body),
            confirmLabel = stringResource(R.string.profile_logout),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarSalida = false; onCerrarSesion() },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { confirmarSalida = false },
        )
    }
}

@Composable
private fun UserCard(usuario: Usuario) {
    MapitaCard(style = MapitaCardStyle.Brand) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box(
                Modifier.size(56.dp).background(MapitaTheme.colors.brandMint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    Nombres.iniciales(usuario.nombre),
                    style = MaterialTheme.typography.titleLarge,
                    color = MapitaTheme.colors.brandDeep,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(usuario.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                MapitaStatusBadge(stringResource(usuario.rol.etiqueta), BadgeTone.Gold, modifier = Modifier.padding(top = Spacing.xs))
            }
        }
        InfoLine(stringResource(R.string.profile_control), usuario.numControl)
        InfoLine(stringResource(R.string.profile_email), usuario.correo)
        usuario.carrera?.let { InfoLine(stringResource(R.string.profile_career), it) }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun GuestCard(onIniciarSesion: () -> Unit) {
    MapitaCard(style = MapitaCardStyle.Highlighted) {
        Text(stringResource(R.string.profile_guest_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.profile_guest_body), style = MaterialTheme.typography.bodyMedium)
        MapitaButton(text = stringResource(R.string.gate_action), onClick = onIniciarSesion, leadingIcon = Icons.AutoMirrored.Outlined.Login)
    }
}

@Composable
private fun OptionRow(icon: ImageVector, title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit = {}) {
    Surface(onClick = onClick, enabled = enabled, color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget + Spacing.sm).padding(vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (enabled) subtitle else stringResource(R.string.profile_soon, subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                )
            }
            if (enabled) Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
        }
    }
}

package mx.edu.ita.mapita.feature.main

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.navigation.TopLevelDestination

/**
 * Control de acceso por rol en la UI (CP-03): el invitado ve la sección,
 * pero se le explica qué necesita y se le ofrece iniciar sesión en un toque.
 */
@Composable
fun LoginRequiredScreen(destino: TopLevelDestination, onIniciarSesion: () -> Unit) {
    MapitaScreen(title = stringResource(destino.label), contentWindowInsets = WindowInsets.statusBars) {
        MapitaEmptyState(
            icon = Icons.Outlined.Lock,
            title = when (destino) {
                TopLevelDestination.CLASES -> stringResource(R.string.gate_title_clases)
                TopLevelDestination.REPORTES -> stringResource(R.string.gate_title_reportes)
                else -> "Sección exclusiva del administrador"
            },
            message = stringResource(R.string.gate_body),
            actionLabel = stringResource(R.string.gate_action),
            onAction = onIniciarSesion,
        )
    }
}

/** Sección que se implementa en una etapa posterior (nunca una pantalla en blanco). */
@Composable
fun ComingSoonScreen(destino: TopLevelDestination) {
    val nombre = stringResource(destino.label)
    MapitaScreen(title = nombre, contentWindowInsets = WindowInsets.statusBars) {
        MapitaEmptyState(
            icon = Icons.Outlined.Construction,
            title = stringResource(R.string.soon_title, nombre),
            message = stringResource(R.string.soon_body),
        )
    }
}

package mx.edu.ita.mapita.feature.main

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import mx.edu.ita.mapita.feature.mapa.CampusMapa
import mx.edu.ita.mapita.feature.mapa.DestinoMapa
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Map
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
                else -> stringResource(R.string.gate_title_admin)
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

/**
 * Mapa 3D del campus a pantalla completa. Si no hay GeoJSON instalado ni incluido,
 * explica cómo conseguirlo y ofrece el buscador como alternativa.
 */
@Composable
fun MapaCampusScreen(onBack: () -> Unit, onBuscar: () -> Unit, destino: DestinoMapa? = null) {
    MapitaScreen(title = stringResource(R.string.map_placeholder_title), onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        CampusMapa(modifier = Modifier.fillMaxSize(), destino = destino) {
            MapitaEmptyState(
                icon = Icons.Outlined.Map,
                title = stringResource(R.string.map_placeholder_title),
                message = stringResource(R.string.map_placeholder_body) + "\n\n" + stringResource(R.string.map_placeholder_hint),
                actionLabel = stringResource(R.string.home_quick_search),
                onAction = onBuscar,
            )
        }
    }
}

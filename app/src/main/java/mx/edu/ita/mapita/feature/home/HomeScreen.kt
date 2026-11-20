package mx.edu.ita.mapita.feature.home

import mx.edu.ita.mapita.core.ui.Nombres
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.SesionActiva
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaOfflineBanner
import mx.edu.ita.mapita.core.designsystem.component.MapitaSearchBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.tono
import java.time.LocalDate

/**
 * Pantalla principal («Ventana de Inicio» por rol). Saludo (H1) y buscador
 * arriba; mapa al centro (Etapa 4, pendiente del GeoJSON) y, para el alumno,
 * el carrusel «Próximas Clases» que conecta el horario con el mapa.
 */
@Composable
fun HomeScreen(
    sesion: SesionActiva,
    onVerSalon: (edificioId: String, salonId: String) -> Unit,
    onBuscar: () -> Unit,
) {
    val vm = mapitaViewModel(key = "home-${sesion.usuario?.id}") { c, _ ->
        HomeViewModel(c.academicRepository, c.teacherRepository, sesion.usuario?.id, sesion.rol)
    }
    val proximas by vm.proximas.collectAsStateWithLifecycle()
    val saludo = sesion.usuario?.let { stringResource(R.string.home_greeting, Nombres.corto(it.nombre)) }
        ?: stringResource(R.string.home_guest_greeting)

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        MapitaOfflineBanner(visible = !LocalEnLinea.current)
        Column(
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = saludo,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            MapitaSearchBar(query = "", onQueryChange = {}, onClick = onBuscar)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            MapitaEmptyState(
                icon = Icons.Outlined.Map,
                title = stringResource(R.string.home_map_pending_title),
                message = stringResource(R.string.home_map_pending_body),
            )
        }
        if (proximas.clases.isNotEmpty()) {
            UpcomingClasses(proximas, onVerSalon)
        }
    }
}

@Composable
private fun UpcomingClasses(proximas: ProximasClases, onVerSalon: (String, String) -> Unit) {
    val dia = proximas.dia
    val titulo = when (dia) {
        LocalDate.now() -> "Próximas Clases"
        LocalDate.now().plusDays(1) -> "Clases de mañana"
        null -> "Próximas Clases"
        else -> "Clases del ${Formatos.diaLargo(dia.dayOfWeek).lowercase()}"
    }
    Column(Modifier.padding(bottom = Spacing.md)) {
        MapitaSectionHeader(titulo, modifier = Modifier.padding(horizontal = Spacing.lg))
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            items(proximas.clases, key = { it.id }) { clase ->
                UpcomingClassCard(clase, onVerSalon = { onVerSalon(clase.salon.edificioId, clase.salon.id) })
            }
        }
    }
}

@Composable
private fun UpcomingClassCard(clase: Clase, onVerSalon: () -> Unit) {
    MapitaCard(modifier = Modifier.width(260.dp), onClick = onVerSalon) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                clase.materia,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            MapitaStatusBadge(clase.estado.etiqueta, clase.estado.tono)
        }
        Text("${clase.edificioNombre} · ${clase.salon.nombre}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(Formatos.rangoHoras(clase.horaInicio, clase.horaFin), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
        MapitaButton(text = "Ver salón", onClick = onVerSalon, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.MeetingRoom)
    }
}

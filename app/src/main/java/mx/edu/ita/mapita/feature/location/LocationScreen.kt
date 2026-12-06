package mx.edu.ita.mapita.feature.location

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.CampusRepository

data class LocationUiState(
    val cargando: Boolean = true,
    val edificio: Edificio? = null,
    val salones: List<Salon> = emptyList(),
    val destino: Salon? = null,
)

class LocationViewModel(repository: CampusRepository, edificioId: String, salonId: String?) : ViewModel() {
    val state: StateFlow<LocationUiState> = combine(
        repository.edificio(edificioId),
        repository.salonesDe(edificioId),
    ) { edificio, salones ->
        LocationUiState(false, edificio, salones, salones.firstOrNull { it.id == salonId })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocationUiState())
}

/**
 * Ficha del edificio («Selección de Edificio»): horario, abierto/cerrado,
 * selector de piso y el salón destino resaltado. Es el destino de «Ver salón»,
 * «Trazar nueva ruta» y «Cómo Llegar».
 *
 * En la Etapa 4 esta misma ficha se muestra sobre el mapa 2.5D y «Cómo Llegar»
 * traza la ruta con A*.
 */
@Composable
fun LocationScreen(edificioId: String, salonId: String?, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "ubicacion-$edificioId-$salonId") { c, _ -> LocationViewModel(c.campusRepository, edificioId, salonId) }
    val state by vm.state.collectAsStateWithLifecycle()

    MapitaScreen(title = state.edificio?.nombre ?: stringResource(R.string.ev_place), onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        val edificio = state.edificio
        when {
            state.cargando -> MapitaLoadingState()
            edificio == null -> MapitaEmptyState(
                icon = Icons.Outlined.LocationOff,
                title = stringResource(R.string.loc_not_found),
                message = stringResource(R.string.loc_not_found_body),
                actionLabel = stringResource(R.string.action_back),
                onAction = onBack,
            )
            else -> LocationContent(edificio, state.salones, state.destino)
        }
    }
}

@Composable
private fun LocationContent(edificio: Edificio, salones: List<Salon>, destino: Salon?) {
    val pisos = salones.map { it.piso }.distinct().sorted().ifEmpty { listOf(0) }
    var piso by rememberSaveable { mutableIntStateOf(destino?.piso ?: pisos.first()) }
    val abierto = edificio.estaAbierto()

    Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (destino != null) {
                MapitaCard(style = MapitaCardStyle.Brand) {
                    Text(stringResource(R.string.loc_your_destination), style = MaterialTheme.typography.labelLarge, color = MapitaTheme.colors.brandMint)
                    Text(destino.nombre, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                    Text("${edificio.nombre} · ${Formatos.piso(destino.piso)}", style = MaterialTheme.typography.bodyMedium)
                }
            }
            MapitaCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(edificio.nombre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    MapitaStatusBadge(stringResource(if (abierto) R.string.mapadm_open else R.string.mapadm_closed), if (abierto) BadgeTone.Success else BadgeTone.Danger)
                }
                MapitaStatusBadge(stringResource(edificio.categoria.etiqueta), BadgeTone.Brand)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        if (edificio.horaApertura != null && edificio.horaCierre != null)
                            stringResource(R.string.loc_hours, Formatos.rangoHoras(edificio.horaApertura, edificio.horaCierre))
                        else stringResource(R.string.loc_free_access),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            MapitaSectionHeader(stringResource(R.string.loc_pick_floor))
            MapitaFilterChipRow(
                options = pisos,
                selected = piso,
                onSelect = { piso = it },
                label = { Formatos.piso(it) },
                contentPadding = PaddingValues(0.dp),
            )
            val delPiso = salones.filter { it.piso == piso }
            MapitaCard {
                if (delPiso.isEmpty()) {
                    Text(stringResource(R.string.loc_no_rooms), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary)
                } else {
                    delPiso.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider()
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        ) {
                            val esDestino = s.id == destino?.id
                            Icon(
                                if (esDestino) Icons.Outlined.Place else Icons.Outlined.MeetingRoom,
                                contentDescription = null,
                                tint = if (esDestino) MapitaTheme.colors.gold else MaterialTheme.colorScheme.secondary,
                            )
                            Text(s.nombre, style = if (esDestino) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (esDestino) MapitaStatusBadge(stringResource(R.string.loc_destination), BadgeTone.Gold)
                        }
                    }
                }
            }

            MapitaButton(
                text = stringResource(R.string.action_how_to_get),
                onClick = {},
                enabled = false,
                style = MapitaButtonStyle.Secondary,
                leadingIcon = Icons.Outlined.Directions,
            )
            Text(
                stringResource(R.string.loc_route_pending),
                style = MaterialTheme.typography.bodySmall,
                color = MapitaTheme.colors.textSecondary,
            )
        }
    }
}

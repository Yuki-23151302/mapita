package mx.edu.ita.mapita.feature.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.Evento
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.EventRepository

// ─────────────────────────────── ViewModels ───────────────────────────────

data class EventsUiState(
    val cargando: Boolean = true,
    val filtros: List<CategoriaEvento?> = listOf(null),
    val filtro: CategoriaEvento? = null,
    val eventos: List<Evento> = emptyList(),
    val total: Int = 0,
)

class EventsViewModel(repository: EventRepository) : ViewModel() {
    private val filtro = MutableStateFlow<CategoriaEvento?>(null)

    val state: StateFlow<EventsUiState> = combine(repository.proximos(), filtro) { eventos, f ->
        EventsUiState(
            cargando = false,
            // Solo se ofrecen categorías con eventos: la fila crece con el contenido.
            filtros = listOf<CategoriaEvento?>(null) + eventos.map { it.categoria }.distinct().sortedBy { it.ordinal },
            filtro = f,
            eventos = if (f == null) eventos else eventos.filter { it.categoria == f },
            total = eventos.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EventsUiState())

    fun filtrar(categoria: CategoriaEvento?) { filtro.value = categoria }
}

class EventDetailViewModel(repository: EventRepository, id: String) : ViewModel() {
    /** null mientras carga; Result.failure si el evento ya no existe. */
    val evento: StateFlow<Result<Evento>?> = repository.evento(id)
        .map { it?.let { e -> Result.success(e) } ?: Result.failure(NoSuchElementException()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

// ─────────────────────────────── Cartelera ───────────────────────────────

/** Sección «Eventos» (RF-10): cartelera con filtros por categoría. */
@Composable
fun EventsScreen(onVerDetalle: (String) -> Unit) {
    val vm = mapitaViewModel { c, _ -> EventsViewModel(c.eventRepository) }
    val state by vm.state.collectAsStateWithLifecycle()

    MapitaScreen(title = "Eventos", contentWindowInsets = WindowInsets.statusBars) {
        when {
            state.cargando -> MapitaLoadingState()
            state.total == 0 -> MapitaEmptyState(
                icon = Icons.Outlined.EventBusy,
                title = "No hay eventos próximos",
                message = "Cuando el instituto publique talleres, conferencias o actividades, aparecerán aquí.",
            )
            else -> {
                MapitaFilterChipRow(
                    options = state.filtros,
                    selected = state.filtro,
                    onSelect = vm::filtrar,
                    label = { it?.etiqueta ?: "Todos" },
                    contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
                )
                if (state.eventos.isEmpty()) {
                    MapitaEmptyState(
                        icon = Icons.Outlined.EventBusy,
                        title = "Sin eventos en esta categoría",
                        message = "Prueba con otra categoría o elige «Todos».",
                        actionLabel = "Ver todos",
                        onAction = { vm.filtrar(null) },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(state.eventos, key = { it.id }) { EventCard(it, onVerDetalle = { onVerDetalle(it.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventCard(evento: Evento, onVerDetalle: () -> Unit) {
    MapitaCard(onClick = onVerDetalle) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            DateBlock(evento)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    MapitaStatusBadge(evento.categoria.etiqueta, BadgeTone.Brand)
                    MapitaStatusBadge(evento.tipo, BadgeTone.Neutral)
                }
                Text(evento.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(evento.lugar, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        MapitaButton("Ver Detalles", onClick = onVerDetalle, style = MapitaButtonStyle.Outlined, fillWidth = false, modifier = Modifier.align(Alignment.End))
    }
}

/** Bloque de fecha tipo calendario (día y mes). */
@Composable
private fun DateBlock(evento: Evento) {
    Column(
        modifier = Modifier
            .size(64.dp)
            .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.medium)
            .clearAndSetSemantics { },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("${evento.inicio.dayOfMonth}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
        Text(Formatos.fechaCorta(evento.inicio.toLocalDate()).substringAfter(' ').uppercase(Formatos.locale), style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.brandMint)
    }
}

// ─────────────────────────────── Detalle ───────────────────────────────

/** Detalle del evento con «Cómo Llegar» hacia el lugar (Figura A.10). */
@Composable
fun EventDetailScreen(eventoId: String, onBack: () -> Unit, onComoLlegar: (edificioId: String) -> Unit) {
    val vm = mapitaViewModel(key = "evento-$eventoId") { c, _ -> EventDetailViewModel(c.eventRepository, eventoId) }
    val resultado by vm.evento.collectAsStateWithLifecycle()

    MapitaScreen(title = "Detalle del evento", onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        val r = resultado
        when {
            r == null -> MapitaLoadingState()
            r.isFailure -> MapitaEmptyState(
                icon = Icons.Outlined.EventBusy,
                title = "Este evento ya no está disponible",
                message = "Es posible que lo hayan cancelado o que ya haya terminado.",
                actionLabel = "Volver a la cartelera",
                onAction = onBack,
            )
            else -> EventDetailContent(r.getOrThrow(), onComoLlegar)
        }
    }
}

@Composable
private fun EventDetailContent(e: Evento, onComoLlegar: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                MapitaStatusBadge(e.categoria.etiqueta, BadgeTone.Brand)
                MapitaStatusBadge(e.tipo, BadgeTone.Neutral)
            }
            Text(e.titulo, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
            MapitaCard {
                DetailRow(Icons.Outlined.Today, "Fecha", Formatos.fechaLarga(e.inicio.toLocalDate()))
                DetailRow(Icons.Outlined.Schedule, "Horario", Formatos.rangoHoras(e.inicio.toLocalTime(), e.fin.toLocalTime()))
                DetailRow(Icons.Outlined.Place, "Ubicación", e.lugar)
            }
            Text("Descripción", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(e.descripcion, style = MaterialTheme.typography.bodyLarge)
            MapitaButton("Cómo Llegar", onClick = { onComoLlegar(e.edificioId) }, style = MapitaButtonStyle.Secondary, leadingIcon = Icons.Outlined.Directions)
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.textSecondary)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

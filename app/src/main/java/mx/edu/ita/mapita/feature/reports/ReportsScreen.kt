package mx.edu.ita.mapita.feature.reports

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ElectricalServices
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Plumbing
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Reporte
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.tono
import mx.edu.ita.mapita.data.repository.ReportRepository
import java.io.File

/** Filtros de la bandeja (Figura A.12). «En revisión» agrupa revisión y reparación. */
enum class FiltroReporte(@param:StringRes val etiqueta: Int, val estados: Set<EstadoReporte>?) {
    TODOS(R.string.users_filter_all, null),
    PENDIENTES(R.string.admin_pending, setOf(EstadoReporte.PENDIENTE)),
    EN_REVISION(R.string.rep_filter_in_review, setOf(EstadoReporte.EN_REVISION, EstadoReporte.EN_REPARACION)),
    RESUELTOS(R.string.admin_resolved, setOf(EstadoReporte.RESUELTO)),
    RECHAZADOS(R.string.rep_filter_rejected, setOf(EstadoReporte.RECHAZADO));

    fun incluye(r: Reporte) = estados == null || r.estado in estados
}

/** Alcance de la bandeja para alumnos y maestros: los reportes de toda la comunidad o solo los propios. */
enum class AlcanceReporte(@param:StringRes val etiqueta: Int) {
    TODOS(R.string.rep_scope_all),
    MIOS(R.string.rep_scope_mine),
}

data class ReportsUiState(
    val cargando: Boolean = true,
    val usuarioId: String = "",
    val alcance: AlcanceReporte = AlcanceReporte.TODOS,
    val filtro: FiltroReporte = FiltroReporte.TODOS,
    /** Todos los reportes conocidos por este teléfono (de toda la comunidad). */
    val lista: List<Reporte> = emptyList(),
) {
    /** Reportes dentro del alcance elegido, antes de filtrar por estado. */
    val todos: List<Reporte> get() = if (alcance == AlcanceReporte.MIOS) lista.filter { it.autorId == usuarioId } else lista
    val visibles: List<Reporte> get() = todos.filter(filtro::incluye)
    fun conteo(f: FiltroReporte) = todos.count(f::incluye)
}

class ReportsViewModel(repository: ReportRepository, private val usuarioId: String) : ViewModel() {
    private val alcance = MutableStateFlow(AlcanceReporte.TODOS)
    private val filtro = MutableStateFlow(FiltroReporte.TODOS)
    val state: StateFlow<ReportsUiState> = combine(repository.bandeja(usuarioId, verTodos = true), alcance, filtro) { lista, a, f ->
        ReportsUiState(cargando = false, usuarioId = usuarioId, alcance = a, filtro = f, lista = lista)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    fun filtrar(f: FiltroReporte) { filtro.value = f }
    fun cambiarAlcance(a: AlcanceReporte) { alcance.value = a }
}

/**
 * Bandeja «Reportes» (RF-11/RF-12): toda la comunidad ve los reportes y su estado (así se
 * evitan reportes repetidos); alumnos y maestros pueden quedarse con «Mis reportes». El
 * administrador los atiende desde el detalle.
 */
@Composable
fun ReportsScreen(
    usuarioId: String,
    esAdministrador: Boolean,
    onNuevo: () -> Unit,
    onVer: (String) -> Unit,
) {
    val vm = mapitaViewModel(key = "reportes-$usuarioId") { c, _ -> ReportsViewModel(c.reportRepository, usuarioId) }
    val state by vm.state.collectAsStateWithLifecycle()

    MapitaScreen(
        title = stringResource(if (esAdministrador) R.string.rep_title_admin else R.string.nav_reportes),
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.rep_new)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) {
        if (state.cargando) {
            MapitaLoadingState()
            return@MapitaScreen
        }
        if (!esAdministrador) {
            MapitaFilterChipRow(
                options = AlcanceReporte.entries,
                selected = state.alcance,
                onSelect = vm::cambiarAlcance,
                label = { stringResource(it.etiqueta) },
                contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm),
            )
        }
        MapitaFilterChipRow(
            options = FiltroReporte.entries,
            selected = state.filtro,
            onSelect = vm::filtrar,
            label = { stringResource(it.etiqueta) },
            count = { state.conteo(it) },
            contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        when {
            state.todos.isEmpty() -> MapitaEmptyState(
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                title = stringResource(if (state.alcance == AlcanceReporte.MIOS) R.string.rep_empty_user else R.string.rep_empty_admin),
                message = stringResource(if (state.alcance == AlcanceReporte.MIOS) R.string.rep_empty_user_body else R.string.rep_empty_admin_body),
                actionLabel = stringResource(R.string.rep_new),
                onAction = onNuevo,
            )
            state.visibles.isEmpty() -> MapitaEmptyState(
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                title = stringResource(R.string.rep_empty_filter, stringResource(state.filtro.etiqueta).lowercase()),
                message = stringResource(R.string.rep_empty_filter_body),
                actionLabel = stringResource(R.string.rep_see_all),
                onAction = { vm.filtrar(FiltroReporte.TODOS) },
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.visibles, key = { it.id }) { r ->
                    ReportCard(
                        r,
                        // Solo el administrador ve quién reportó; los demás distinguen los suyos.
                        autor = when {
                            esAdministrador -> r.autorNombre
                            r.autorId == usuarioId -> stringResource(R.string.rep_by_you)
                            else -> null
                        },
                        onVer = { onVer(r.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportCard(r: Reporte, autor: String?, onVer: () -> Unit) {
    MapitaCard(onClick = onVer) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            ReportThumbnail(r)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(stringResource(r.tipo.etiqueta), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${r.area} · ${r.edificioNombre}", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (autor?.let { "$it · " } ?: "") + Formatos.fechaHora(r.creadoEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            MapitaStatusBadge(stringResource(r.estado.etiqueta), r.estado.tono)
            if (!r.sincronizado) {
                Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = MapitaTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.rep_pending_send), style = MaterialTheme.typography.labelSmall, color = MapitaTheme.colors.textSecondary)
            }
            Box(Modifier.weight(1f))
            MapitaButton(stringResource(R.string.action_view), onClick = onVer, style = MapitaButtonStyle.Outlined, fillWidth = false)
        }
    }
}

/** Primera foto del reporte o, si no tiene, el ícono del tipo de falla. */
@Composable
fun ReportThumbnail(r: Reporte, size: Int = 72) {
    val foto = r.fotos.firstOrNull()
    if (foto != null) {
        AsyncImage(
            model = File(foto),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size.dp).clip(MaterialTheme.shapes.medium),
        )
    } else {
        Box(
            Modifier.size(size.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) { Icon(r.tipo.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size((size / 2).dp)) }
    }
}

val TipoIncidencia.icono: ImageVector get() = when (this) {
    TipoIncidencia.ELECTRICA -> Icons.Outlined.ElectricalServices
    TipoIncidencia.CLIMA -> Icons.Outlined.AcUnit
    TipoIncidencia.ILUMINACION -> Icons.Outlined.Lightbulb
    TipoIncidencia.MOBILIARIO -> Icons.Outlined.Chair
    TipoIncidencia.EQUIPO_COMPUTO -> Icons.Outlined.Computer
    TipoIncidencia.PROYECTOR -> Icons.Outlined.Tv
    TipoIncidencia.SANITARIOS -> Icons.Outlined.Plumbing
    TipoIncidencia.LIMPIEZA -> Icons.Outlined.CleaningServices
    TipoIncidencia.OTRO -> Icons.Outlined.Build
}

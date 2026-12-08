package mx.edu.ita.mapita.feature.reports

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Reporte
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.tono
import mx.edu.ita.mapita.data.repository.ReportRepository
import java.io.File

class ReportDetailViewModel(private val repository: ReportRepository, private val id: String) : ViewModel() {
    /** null mientras carga; Result.failure si el reporte no existe. */
    val reporte: StateFlow<Result<Reporte>?> = repository.reporte(id)
        .map { it?.let { r -> Result.success(r) } ?: Result.failure(NoSuchElementException()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _aviso = MutableStateFlow<Texto?>(null)
    val aviso: StateFlow<Texto?> = _aviso.asStateFlow()

    fun cambiarEstado(estado: EstadoReporte, nota: String?) = viewModelScope.launch {
        repository.cambiarEstado(id, estado, nota)
        _aviso.value = texto(R.string.repd_state_updated, texto(estado.etiqueta))
    }

    fun avisoMostrado() { _aviso.value = null }
}

/** Texto e ícono de cada acción del administrador. */
@Composable
private fun EstadoReporte.accion(): Pair<String, ImageVector> = when (this) {
    EstadoReporte.EN_REVISION -> stringResource(R.string.repd_accept) to Icons.AutoMirrored.Outlined.FactCheck
    EstadoReporte.EN_REPARACION -> stringResource(R.string.repd_to_repair) to Icons.Outlined.Construction
    EstadoReporte.RESUELTO -> stringResource(R.string.repd_resolve) to Icons.Outlined.TaskAlt
    EstadoReporte.RECHAZADO -> stringResource(R.string.repd_reject) to Icons.Outlined.Block
    EstadoReporte.PENDIENTE -> stringResource(R.string.repd_pending) to Icons.AutoMirrored.Outlined.FactCheck
}

/**
 * Detalle del reporte con su seguimiento cronológico (Figura A.13). El
 * administrador acepta, rechaza y avanza el estado (RF-12, CP-12); cada cambio
 * queda registrado con fecha y nota.
 */
@Composable
fun ReportDetailScreen(
    reporteId: String,
    usuarioId: String?,
    esAdministrador: Boolean,
    onBack: () -> Unit,
    onVerUbicacion: (edificioId: String) -> Unit,
) {
    val vm = mapitaViewModel(key = "reporte-$reporteId") { c, _ -> ReportDetailViewModel(c.reportRepository, reporteId) }
    val resultado by vm.reporte.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var accion by remember { mutableStateOf<EstadoReporte?>(null) }

    val avisoTexto = aviso?.resolver()
    LaunchedEffect(avisoTexto) { avisoTexto?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }

    MapitaScreen(title = stringResource(R.string.repd_title), onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        val r = resultado
        when {
            r == null -> MapitaLoadingState()
            r.isFailure -> MapitaEmptyState(
                icon = Icons.AutoMirrored.Outlined.FactCheck,
                title = stringResource(R.string.repd_not_found),
                message = stringResource(R.string.repd_not_found_body),
                actionLabel = stringResource(R.string.rep_back_to_list),
                onAction = onBack,
            )
            else -> DetailContent(r.getOrThrow(), usuarioId, esAdministrador, onVerUbicacion, onAccion = { accion = it })
        }
    }

    accion?.let { estado ->
        var nota by remember(estado) { mutableStateOf("") }
        val (texto, icono) = estado.accion()
        MapitaDialog(
            icon = icono,
            iconTint = if (estado == EstadoReporte.RECHAZADO) MapitaTheme.colors.danger else MaterialTheme.colorScheme.primary,
            title = stringResource(R.string.repd_confirm_title, texto),
            message = stringResource(R.string.repd_confirm_body, stringResource(estado.etiqueta)),
            body = {
                MapitaTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    label = stringResource(if (estado == EstadoReporte.RECHAZADO) R.string.repd_reason else R.string.repd_note),
                    singleLine = false,
                    minLines = 2,
                    maxLength = 200,
                )
            },
            confirmLabel = texto,
            confirmStyle = if (estado == EstadoReporte.RECHAZADO) MapitaButtonStyle.Danger else MapitaButtonStyle.Primary,
            onConfirm = { vm.cambiarEstado(estado, nota); accion = null },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { accion = null },
        )
    }
}

@Composable
private fun DetailContent(
    r: Reporte,
    usuarioId: String?,
    esAdministrador: Boolean,
    onVerUbicacion: (String) -> Unit,
    onAccion: (EstadoReporte) -> Unit,
) {
    Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                ReportThumbnail(r, size = 56)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(r.tipo.etiqueta), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.repd_folio, r.id.uppercase()), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
                MapitaStatusBadge(stringResource(r.estado.etiqueta), r.estado.tono)
            }
            if (!r.sincronizado) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = MapitaTheme.colors.textSecondary)
                    Text(stringResource(R.string.repd_saved_local), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
            }

            if (r.fotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(r.fotos) { foto ->
                        AsyncImage(
                            model = File(foto),
                            contentDescription = stringResource(R.string.repd_photo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(width = 200.dp, height = 150.dp).clip(MaterialTheme.shapes.medium),
                        )
                    }
                }
            }

            MapitaCard {
                // El nombre del autor solo lo ven el administrador y el propio autor.
                val autor = when {
                    esAdministrador -> r.autorNombre
                    r.autorId == usuarioId -> stringResource(R.string.rep_by_you)
                    else -> stringResource(R.string.rep_by_community)
                }
                Text(stringResource(R.string.repd_reported_by, autor), style = MaterialTheme.typography.labelLarge)
                Text(Formatos.fechaHora(r.creadoEn), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                Text(r.descripcion, style = MaterialTheme.typography.bodyLarge)
            }

            MapitaCard(onClick = { onVerUbicacion(r.edificioId) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Icon(Icons.Outlined.Place, contentDescription = null, tint = MapitaTheme.colors.gold)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.repd_location), style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.textSecondary)
                        Text("${r.edificioNombre} · ${Formatos.piso(r.piso)} · ${r.area}", style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(stringResource(R.string.action_view), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }

            MapitaSectionHeader(stringResource(R.string.repd_tracking))
            Timeline(r)

            if (esAdministrador) {
                val siguientes = ReportRepository.siguientesEstados(r.estado)
                if (siguientes.isNotEmpty()) {
                    MapitaSectionHeader(stringResource(R.string.repd_attend))
                    siguientes.forEach { estado ->
                        val (texto, icono) = estado.accion()
                        MapitaButton(
                            text = texto,
                            onClick = { onAccion(estado) },
                            style = when (estado) {
                                EstadoReporte.RECHAZADO -> MapitaButtonStyle.Outlined
                                EstadoReporte.RESUELTO -> MapitaButtonStyle.Secondary
                                else -> MapitaButtonStyle.Primary
                            },
                            leadingIcon = icono,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cronología del ticket: muestra las etapas alcanzadas con su fecha y las
 * que faltan en gris, para que el autor sepa en qué paso va su reporte.
 */
@Composable
private fun Timeline(r: Reporte) {
    val ciclo = if (r.estado == EstadoReporte.RECHAZADO) listOf(EstadoReporte.PENDIENTE, EstadoReporte.RECHAZADO)
    else listOf(EstadoReporte.PENDIENTE, EstadoReporte.EN_REVISION, EstadoReporte.EN_REPARACION, EstadoReporte.RESUELTO)
    val porEstado = r.seguimiento.groupBy { it.estado }.mapValues { it.value.last() }
    MapitaCard {
        ciclo.forEachIndexed { i, estado ->
            val paso = porEstado[estado]
            val alcanzado = paso != null
            val color = if (alcanzado) {
                if (estado == EstadoReporte.RECHAZADO) MapitaTheme.colors.danger else MaterialTheme.colorScheme.secondary
            } else MaterialTheme.colorScheme.outlineVariant
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(24.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                        if (alcanzado) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (i < ciclo.lastIndex) Box(Modifier.width(2.dp).height(36.dp).background(color))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (estado == EstadoReporte.PENDIENTE) R.string.repd_created else estado.etiqueta),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (alcanzado) MaterialTheme.colorScheme.onSurface else MapitaTheme.colors.textSecondary,
                    )
                    // Una etapa sin registro pero con etapas posteriores alcanzadas se omitió.
                    val omitida = paso == null && ciclo.drop(i + 1).any { porEstado[it] != null }
                    Text(
                        paso?.let { Formatos.fechaHora(it.fecha) } ?: stringResource(if (omitida) R.string.repd_not_needed else R.string.repd_pending),
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                    )
                    paso?.nota?.takeIf { estado != EstadoReporte.PENDIENTE }?.let {
                        Text("«$it»", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

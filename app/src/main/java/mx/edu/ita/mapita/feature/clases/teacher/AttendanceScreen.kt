package mx.edu.ita.mapita.feature.clases.teacher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.RegistroAlumno
import java.time.LocalDate

/**
 * Pase de lista (RF-09, CP-09): un toque por alumno para marcar Presente,
 * Ausente, Retardo o Justificado, contador «Registrados» siempre visible,
 * acción rápida para los restantes y guardado con confirmación.
 */
@Composable
fun AttendanceScreen(claseId: String, fecha: LocalDate, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "lista-$claseId-$fecha") { c, _ -> AttendanceViewModel(c.teacherRepository, claseId, fecha) }
    val state by vm.state.collectAsStateWithLifecycle()
    val guardado by vm.guardadoOk.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(guardado) {
        guardado?.let {
            snackbar.showSnackbar("Pase de lista guardado: $it de ${state.total} registrados")
            vm.confirmacionMostrada()
        }
    }
    BackHandler(enabled = state.hayCambios) { confirmarSalida = true }

    MapitaScreen(
        title = state.clase?.let { "${it.materia} (${it.grupo})" } ?: "Pase de lista",
        onBack = { if (state.hayCambios) confirmarSalida = true else onBack() },
        snackbarHostState = snackbar,
        contentWindowInsets = WindowInsets.statusBars,
    ) {
        when {
            state.cargando -> MapitaLoadingState()
            state.alumnos.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.Groups,
                title = "Este grupo no tiene alumnos",
                message = "Cuando Servicios Escolares inscriba alumnos aparecerán aquí.",
            )
            else -> Column(Modifier.fillMaxSize()) {
                SummaryHeader(state, onMarcarRestantes = vm::marcarRestantesPresentes)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    items(state.alumnos, key = { it.alumno.id }) { r ->
                        StudentRow(r, state.estadoDe(r.alumno.id), onMarcar = { vm.marcar(r.alumno.id, it) })
                    }
                }
                HorizontalDivider()
                MapitaButton(
                    text = if (state.hayCambios) "Guardar pase de lista" else "Sin cambios por guardar",
                    onClick = { vm.guardar() },
                    enabled = state.hayCambios,
                    loading = state.guardando,
                    leadingIcon = Icons.Outlined.Save,
                    modifier = Modifier.padding(Spacing.lg).navigationBarsPadding(),
                )
            }
        }
    }

    if (confirmarSalida) {
        MapitaDialog(
            title = "¿Salir sin guardar?",
            message = "Los estados que marcaste no se guardarán.",
            confirmLabel = "Guardar y salir",
            onConfirm = { confirmarSalida = false; vm.guardar(alTerminar = onBack) },
            dismissLabel = "Salir sin guardar",
            onDismiss = { confirmarSalida = false; onBack() },
        )
    }
}

@Composable
private fun SummaryHeader(state: AttendanceUiState, onMarcarRestantes: () -> Unit) {
    MapitaCard(style = MapitaCardStyle.Brand, modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Formatos.fechaLarga(state.fecha), style = MaterialTheme.typography.labelLarge, color = MapitaTheme.colors.brandMint)
                Text(
                    "${state.registrados}/${state.total} Registrados",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        LinearProgressIndicator(
            progress = { if (state.total == 0) 0f else state.registrados / state.total.toFloat() },
            color = MapitaTheme.colors.brandMint,
            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f),
            modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp),
        )
        Text(
            EstadoAsistencia.entries.joinToString("  ·  ") { "${it.etiqueta} ${state.conteo(it)}" },
            style = MaterialTheme.typography.bodySmall,
        )
        if (state.faltanPorRegistrar > 0) {
            Surface(onClick = onMarcarRestantes, color = Color.Transparent, contentColor = MapitaTheme.colors.brandMint) {
                Row(
                    Modifier.heightIn(min = Sizing.MinTouchTarget),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null)
                    Text("Marcar a los ${state.faltanPorRegistrar} restantes como Presente", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private data class Opcion(val estado: EstadoAsistencia, val corto: String, val icono: ImageVector)

private val opciones = listOf(
    Opcion(EstadoAsistencia.PRESENTE, "Presente", Icons.Outlined.Check),
    Opcion(EstadoAsistencia.AUSENTE, "Ausente", Icons.Outlined.Close),
    Opcion(EstadoAsistencia.RETARDO, "Retardo", Icons.Outlined.Schedule),
    Opcion(EstadoAsistencia.JUSTIFICADO, "Justif.", Icons.Outlined.EditNote),
)

@Composable
private fun StudentRow(r: RegistroAlumno, estado: EstadoAsistencia?, onMarcar: (EstadoAsistencia) -> Unit) {
    MapitaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(r.alumno.nombre, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(r.alumno.numControl, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
            if (estado == null) {
                Text("Sin registrar", style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.textSecondary)
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            opciones.forEach { o ->
                val sel = o.estado == estado
                val color = colorDe(o.estado)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (sel) color else MaterialTheme.colorScheme.surface,
                    contentColor = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    border = BorderStroke(1.dp, if (sel) color else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .selectable(selected = sel, role = Role.RadioButton, onClick = { onMarcar(o.estado) })
                        .semantics { contentDescription = "${r.alumno.nombre}: ${o.estado.etiqueta}" },
                ) {
                    Column(Modifier.padding(vertical = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(o.icono, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(o.corto, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Colores semánticos del prototipo (con contraste suficiente para texto blanco). */
@Composable
private fun colorDe(e: EstadoAsistencia): Color = when (e) {
    EstadoAsistencia.PRESENTE -> MapitaTheme.colors.success
    EstadoAsistencia.AUSENTE -> MapitaTheme.colors.danger
    EstadoAsistencia.RETARDO -> Color(0xFFB7860B)
    EstadoAsistencia.JUSTIFICADO -> MapitaTheme.colors.info
}

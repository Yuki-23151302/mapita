package mx.edu.ita.mapita.feature.clases.student

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTabLabel
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.model.NivelAsistencia
import mx.edu.ita.mapita.core.model.PuntoTendencia
import mx.edu.ita.mapita.core.model.ResumenMateria
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.tono
import mx.edu.ita.mapita.feature.clases.common.DaySelector
import mx.edu.ita.mapita.feature.clases.common.InfoRow
import java.time.LocalDate

/**
 * Sección «Clases» del alumno (RF-06, RF-08): pestañas Horario, Resumen y
 * Justificantes. Las pestañas también se cambian deslizando.
 */
@Composable
fun StudentClassesScreen(
    alumnoId: String,
    onVerSalon: (edificioId: String, salonId: String) -> Unit,
    onNuevoJustificante: () -> Unit,
) {
    val vm = mapitaViewModel(key = "clases-$alumnoId") { c, _ -> StudentClassesViewModel(c.academicRepository, alumnoId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val pager = rememberPagerState { ClasesTab.entries.size }
    val scope = rememberCoroutineScope()

    MapitaScreen(
        title = "Clases",
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            if (pager.currentPage == ClasesTab.JUSTIFICANTES.ordinal) {
                ExtendedFloatingActionButton(
                    onClick = onNuevoJustificante,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Solicitar justificante") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) {
        PrimaryTabRow(selectedTabIndex = pager.currentPage, containerColor = MaterialTheme.colorScheme.background) {
            ClasesTab.entries.forEach { tab ->
                Tab(
                    selected = pager.currentPage == tab.ordinal,
                    onClick = { scope.launch { pager.animateScrollToPage(tab.ordinal) } },
                    text = { MapitaTabLabel(tab.titulo) },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MapitaTheme.colors.textSecondary,
                    modifier = Modifier.heightIn(min = Sizing.MinTouchTarget),
                )
            }
        }
        if (state.cargando) {
            MapitaLoadingState()
        } else {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                when (ClasesTab.entries[page]) {
                    ClasesTab.HORARIO -> ScheduleTab(state, vm::seleccionarDia, onVerSalon)
                    ClasesTab.RESUMEN -> SummaryTab(state)
                    ClasesTab.JUSTIFICANTES -> ExcusesTab(state.justificantes, state.materiaPorClase, onNuevoJustificante)
                }
            }
        }
    }
}

// ─────────────────────────────── Horario ───────────────────────────────

@Composable
private fun ScheduleTab(
    state: StudentClassesUiState,
    onSeleccionarDia: (LocalDate) -> Unit,
    onVerSalon: (String, String) -> Unit,
) {
    // El selector de días es el primer elemento: se desplaza con la lista y deja más alto útil.
    LazyColumn(
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { DaySelector(state.semana, state.diaSeleccionado, onSeleccionarDia) }
        if (state.clasesDelDia.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().height(320.dp)) {
                    MapitaEmptyState(
                        icon = Icons.Outlined.EventBusy,
                        title = "Sin clases este día",
                        message = "No tienes clases el ${Formatos.diaLargo(state.diaSeleccionado.dayOfWeek).lowercase()}. Elige otro día arriba.",
                    )
                }
            }
        } else {
            items(state.clasesDelDia, key = { it.id }) { clase ->
                ClassCard(clase, onVerSalon = { onVerSalon(clase.salon.edificioId, clase.salon.id) })
            }
        }
    }
}

/** Tarjeta de clase reutilizable (horario del alumno y carrusel de Inicio). */
@Composable
fun ClassCard(clase: Clase, onVerSalon: () -> Unit, modifier: Modifier = Modifier) {
    MapitaCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${clase.materia} (Grupo ${clase.grupo})",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(clase.docenteNombre, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
            MapitaStatusBadge(clase.estado.etiqueta, clase.estado.tono)
        }
        InfoRow(Icons.Outlined.MeetingRoom, "${clase.edificioNombre} · ${clase.salon.nombre} · ${Formatos.piso(clase.salon.piso)}")
        InfoRow(Icons.Outlined.Schedule, Formatos.rangoHoras(clase.horaInicio, clase.horaFin))
        MapitaButton(
            text = "Ver salón",
            onClick = onVerSalon,
            style = MapitaButtonStyle.Outlined,
            fillWidth = false,
            leadingIcon = Icons.Outlined.MeetingRoom,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

// ─────────────────────────────── Resumen ───────────────────────────────

@Composable
private fun SummaryTab(state: StudentClassesUiState) {
    if (state.resumen.all { it.total == 0 }) {
        MapitaEmptyState(
            icon = Icons.Outlined.EventAvailable,
            title = "Aún no hay registros",
            message = "Cuando tus maestros pasen lista, aquí verás tu porcentaje de asistencia por materia.",
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        state.asistenciaGeneral?.let { general ->
            item {
                MapitaCard(style = MapitaCardStyle.Brand) {
                    Text("Asistencia general", style = MaterialTheme.typography.labelLarge)
                    Text("$general %", style = MaterialTheme.typography.displaySmall)
                    Text(
                        when (NivelAsistencia.de(general)) {
                            NivelAsistencia.BUENA -> "¡Vas muy bien! Sigue así."
                            NivelAsistencia.EN_RIESGO -> "Cuidado: estás cerca del mínimo de 80 %."
                            NivelAsistencia.CRITICA -> "Estás por debajo del 80 %. Habla con tus maestros."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (state.tendencia.size >= 2) {
            item { MapitaSectionHeader("Tendencia semanal") }
            item { TrendChart(state.tendencia) }
        }
        item { MapitaSectionHeader("Por materia") }
        items(state.resumen, key = { it.materia }) { SubjectSummaryCard(it) }
    }
}

@Composable
private fun SubjectSummaryCard(r: ResumenMateria) {
    val nivel = NivelAsistencia.de(r.porcentaje)
    val color = when (nivel) {
        NivelAsistencia.BUENA -> MapitaTheme.colors.success
        NivelAsistencia.EN_RIESGO -> MapitaTheme.colors.warning
        NivelAsistencia.CRITICA -> MapitaTheme.colors.danger
    }
    MapitaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.materia, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            MapitaStatusBadge("${r.porcentaje} %", nivel.tono)
        }
        LinearProgressIndicator(
            progress = { r.porcentaje / 100f },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
        Text(
            "${r.presentes} asistencias · ${r.retardos} retardos · ${r.ausencias} faltas · ${r.justificadas} justificadas",
            style = MaterialTheme.typography.bodySmall,
            color = MapitaTheme.colors.textSecondary,
        )
    }
}

/** Gráfica de barras simple: porcentaje de asistencia por semana. */
@Composable
private fun TrendChart(puntos: List<PuntoTendencia>) {
    val barColor = MaterialTheme.colorScheme.secondary
    val limiteColor = MapitaTheme.colors.warning
    val descripcion = puntos.joinToString { "semana del ${Formatos.fechaCorta(it.inicioSemana)}: ${it.porcentaje} %" }
    MapitaCard(modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Tendencia de asistencia: $descripcion" }) {
        Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            puntos.forEach { p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("${p.porcentaje}%", style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.width(28.dp).height(100.dp)) {
                        Canvas(Modifier.fillMaxSize()) {
                            val h = size.height * p.porcentaje / 100f
                            drawRoundRect(barColor, topLeft = Offset(0f, size.height - h), size = Size(size.width, h), cornerRadius = CornerRadius(8f, 8f))
                            val y80 = size.height * 0.2f
                            drawLine(limiteColor, Offset(-8f, y80), Offset(size.width + 8f, y80), strokeWidth = 3f)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            puntos.forEach {
                Text(Formatos.fechaCorta(it.inicioSemana), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        Text("La línea amarilla marca el mínimo de 80 %.", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
    }
}

// ─────────────────────────────── Justificantes ───────────────────────────────

@Composable
private fun ExcusesTab(justificantes: List<Justificante>, materias: Map<String, String>, onNuevo: () -> Unit) {
    if (justificantes.isEmpty()) {
        MapitaEmptyState(
            icon = Icons.Outlined.School,
            title = "Sin solicitudes",
            message = "Si faltaste por una razón válida, solicita un justificante y adjunta tu evidencia.",
            actionLabel = "Solicitar justificante",
            onAction = onNuevo,
        )
        return
    }
    LazyColumn(
        // Espacio inferior para que el botón flotante no tape la última tarjeta.
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { MapitaSectionHeader("Mis solicitudes") }
        items(justificantes, key = { it.id }) { j ->
            MapitaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(j.claseId?.let(materias::get) ?: "Todas las clases del día", style = MaterialTheme.typography.titleMedium)
                        Text("Falta del ${Formatos.fechaLarga(j.fechaFalta).lowercase()}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    }
                    MapitaStatusBadge(j.estado.etiqueta, j.estado.tono)
                }
                MapitaStatusBadge(j.tipo.etiqueta, BadgeTone.Neutral)
                Text(j.descripcion, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (j.fotos.isNotEmpty()) {
                    Text("${j.fotos.size} fotografía(s) adjunta(s)", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
            }
        }
    }
}

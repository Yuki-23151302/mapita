package mx.edu.ita.mapita.feature.clases.teacher

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaDropdownField
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTabLabel
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.tono
import mx.edu.ita.mapita.feature.clases.common.DaySelector
import mx.edu.ita.mapita.feature.clases.common.InfoRow
import java.time.LocalDate

private enum class TeacherTab(@param:StringRes val titulo: Int) { CLASES(R.string.teach_tab_classes), JUSTIFICANTES(R.string.classes_tab_excuses) }

/**
 * Sección «Clases» del maestro (RF-09, Figura A.11): clases del día con su
 * estado (Programada · En curso · Finalizada), pase de lista, «Ver salón»,
 * cambio de salón (genera el aviso al alumno) y autorización de justificantes.
 */
@Composable
fun TeacherClassesScreen(
    docenteId: String,
    onPaseDeLista: (claseId: String, fecha: LocalDate) -> Unit,
    onVerSalon: (edificioId: String, salonId: String) -> Unit,
) {
    val vm = mapitaViewModel(key = "docente-$docenteId") { c, _ ->
        TeacherClassesViewModel(c.teacherRepository, c.campusRepository, docenteId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val pager = rememberPagerState { TeacherTab.entries.size }
    val scope = rememberCoroutineScope()
    var cambiarSalonDe by remember { mutableStateOf<Clase?>(null) }
    var rechazar by remember { mutableStateOf<Justificante?>(null) }

    val avisoTexto = aviso?.texto?.resolver()
    LaunchedEffect(aviso) {
        if (aviso != null && avisoTexto != null) { snackbar.showSnackbar(avisoTexto); vm.avisoMostrado() }
    }

    MapitaScreen(title = stringResource(R.string.nav_clases), snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        PrimaryTabRow(selectedTabIndex = pager.currentPage, containerColor = MaterialTheme.colorScheme.background) {
            TeacherTab.entries.forEach { tab ->
                Tab(
                    selected = pager.currentPage == tab.ordinal,
                    onClick = { scope.launch { pager.animateScrollToPage(tab.ordinal) } },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MapitaTheme.colors.textSecondary,
                    modifier = Modifier.heightIn(min = Sizing.MinTouchTarget),
                    text = {
                        if (tab == TeacherTab.JUSTIFICANTES && state.justificantesPendientes > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                MapitaTabLabel(stringResource(tab.titulo))
                                Badge { Text("${state.justificantesPendientes}") }
                            }
                        } else {
                            MapitaTabLabel(stringResource(tab.titulo))
                        }
                    },
                )
            }
        }
        if (state.cargando) {
            MapitaLoadingState()
        } else {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                when (TeacherTab.entries[page]) {
                    TeacherTab.CLASES -> Column(Modifier.fillMaxSize()) {
                        ClassesList(
                            encabezado = { DaySelector(state.semana, state.diaSeleccionado, vm::seleccionarDia) },
                            clases = state.clasesDelDia,
                            dia = state.diaSeleccionado,
                            onEstado = vm::cambiarEstado,
                            onPaseDeLista = { onPaseDeLista(it.id, state.diaSeleccionado) },
                            onVerSalon = { onVerSalon(it.salon.edificioId, it.salon.id) },
                            onCambiarSalon = { cambiarSalonDe = it },
                        )
                    }
                    TeacherTab.JUSTIFICANTES -> ExcusesInbox(
                        justificantes = state.justificantes,
                        onAprobar = { vm.resolver(it, aprobar = true) },
                        onRechazar = { rechazar = it },
                    )
                }
            }
        }
    }

    cambiarSalonDe?.let { clase ->
        ChangeRoomDialog(
            clase = clase,
            opciones = state.salones.filter { it.salon.id != clase.salon.id },
            onConfirm = { vm.cambiarSalon(clase, it); cambiarSalonDe = null },
            onDismiss = { cambiarSalonDe = null },
        )
    }
    rechazar?.let { j ->
        MapitaDialog(
            icon = Icons.Outlined.Close,
            iconTint = MapitaTheme.colors.danger,
            title = stringResource(R.string.teach_reject_title),
            message = stringResource(R.string.teach_reject_body, j.alumnoNombre),
            confirmLabel = stringResource(R.string.action_reject),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { vm.resolver(j, aprobar = false); rechazar = null },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { rechazar = null },
        )
    }
}

@Composable
private fun ClassesList(
    encabezado: @Composable () -> Unit,
    clases: List<Clase>,
    dia: LocalDate,
    onEstado: (Clase, EstadoClase) -> Unit,
    onPaseDeLista: (Clase) -> Unit,
    onVerSalon: (Clase) -> Unit,
    onCambiarSalon: (Clase) -> Unit,
) {
    val esFuturo = dia.isAfter(LocalDate.now())
    // El selector de días se desplaza con la lista (más alto útil en horizontal).
    LazyColumn(
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { encabezado() }
        if (clases.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().height(320.dp)) {
                    MapitaEmptyState(
                        icon = Icons.Outlined.EventBusy,
                        title = stringResource(R.string.classes_no_classes),
                        message = stringResource(R.string.teach_no_groups, Formatos.diaLargo(dia.dayOfWeek).lowercase(Formatos.locale)),
                    )
                }
            }
        }
        items(clases, key = { it.id }) { clase ->
            MapitaCard {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        "${clase.materia} (${clase.grupo})",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    MapitaStatusBadge(stringResource(clase.estado.etiqueta), clase.estado.tono)
                }
                InfoRow(Icons.Outlined.MeetingRoom, "${clase.edificioNombre} · ${clase.salon.nombre}")
                InfoRow(Icons.Outlined.Schedule, Formatos.rangoHoras(clase.horaInicio, clase.horaFin))

                Text(stringResource(R.string.teach_class_status), style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.textSecondary)
                MapitaFilterChipRow(
                    options = listOf(EstadoClase.PROGRAMADA, EstadoClase.EN_CURSO, EstadoClase.FINALIZADA),
                    selected = clase.estado,
                    onSelect = { onEstado(clase, it) },
                    label = { stringResource(it.etiqueta) },
                    contentPadding = PaddingValues(),
                )
                MapitaButton(
                    text = stringResource(R.string.teach_roll_call),
                    onClick = { onPaseDeLista(clase) },
                    enabled = !esFuturo,
                    leadingIcon = Icons.AutoMirrored.Outlined.FactCheck,
                )
                if (esFuturo) {
                    Text(stringResource(R.string.teach_roll_later), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaButton(stringResource(R.string.action_view_room), onClick = { onVerSalon(clase) }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.MeetingRoom, modifier = Modifier.weight(1f))
                    MapitaButton(stringResource(R.string.teach_change_room), onClick = { onCambiarSalon(clase) }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.SwapHoriz, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChangeRoomDialog(
    clase: Clase,
    opciones: List<OpcionSalon>,
    onConfirm: (OpcionSalon) -> Unit,
    onDismiss: () -> Unit,
) {
    var elegido by remember { mutableStateOf<OpcionSalon?>(null) }
    val errSalon = stringResource(R.string.teach_err_room)
    var error by remember { mutableStateOf<String?>(null) }
    MapitaDialog(
        icon = Icons.Outlined.SwapHoriz,
        iconTint = MapitaTheme.colors.gold,
        title = stringResource(R.string.teach_change_room),
        message = stringResource(R.string.teach_change_room_body, clase.materia, clase.grupo, clase.edificioNombre, clase.salon.nombre),
        body = {
            MapitaDropdownField(
                label = stringResource(R.string.teach_new_room),
                options = opciones,
                selected = elegido,
                onSelect = { elegido = it; error = null },
                optionLabel = { it.etiqueta },
                errorMessage = error,
            )
        },
        confirmLabel = stringResource(R.string.teach_change_notify),
        onConfirm = { elegido?.let(onConfirm) ?: run { error = errSalon } },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
    )
}

@Composable
private fun ExcusesInbox(
    justificantes: List<Pair<Justificante, String?>>,
    onAprobar: (Justificante) -> Unit,
    onRechazar: (Justificante) -> Unit,
) {
    if (justificantes.isEmpty()) {
        MapitaEmptyState(
            icon = Icons.Outlined.TaskAlt,
            title = stringResource(R.string.teach_no_excuses),
            message = stringResource(R.string.teach_no_excuses_body),
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { MapitaSectionHeader(stringResource(R.string.teach_group_requests)) }
        items(justificantes, key = { it.first.id }) { (j, materia) ->
            MapitaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(j.alumnoNombre, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.teach_excuse_line, materia ?: stringResource(R.string.exc_all_classes), Formatos.fechaCorta(j.fechaFalta)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MapitaTheme.colors.textSecondary,
                        )
                    }
                    MapitaStatusBadge(stringResource(j.estado.etiqueta), j.estado.tono)
                }
                MapitaStatusBadge(stringResource(j.tipo.etiqueta), BadgeTone.Neutral)
                Text(j.descripcion, style = MaterialTheme.typography.bodyMedium)
                if (j.fotos.isNotEmpty()) {
                    Text("${j.fotos.size} fotografía(s) de evidencia", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
                if (j.estado == EstadoSolicitud.PENDIENTE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MapitaButton(stringResource(R.string.action_reject), onClick = { onRechazar(j) }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Close, modifier = Modifier.weight(1f))
                        MapitaButton(stringResource(R.string.action_approve), onClick = { onAprobar(j) }, leadingIcon = Icons.Outlined.Check, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

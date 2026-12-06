package mx.edu.ita.mapita.feature.clases.student

import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.ImeAction
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.model.EstadoClase
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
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
    val snackbar = remember { SnackbarHostState() }
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val avisoTexto = aviso?.resolver()
    LaunchedEffect(avisoTexto) { avisoTexto?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }
    var registrando by remember { mutableStateOf<Clase?>(null) }
    val context = LocalContext.current

    MapitaScreen(
        title = stringResource(R.string.nav_clases),
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHostState = snackbar,
        floatingActionButton = {
            if (pager.currentPage == ClasesTab.JUSTIFICANTES.ordinal) {
                ExtendedFloatingActionButton(
                    onClick = onNuevoJustificante,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.exc_title)) },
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
                    text = { MapitaTabLabel(stringResource(tab.titulo)) },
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
                    ClasesTab.HORARIO -> ScheduleTab(state, vm::seleccionarDia, onVerSalon, onRegistrar = { registrando = it })
                    ClasesTab.RESUMEN -> SummaryTab(state)
                    ClasesTab.JUSTIFICANTES -> ExcusesTab(state.justificantes, state.materiaPorClase, onNuevoJustificante)
                }
            }
        }
    }
    registrando?.let { clase ->
        RegistroAsistenciaDialog(
            clase,
            onEscanear = {
                registrando = null
                val opciones = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                GmsBarcodeScanning.getClient(context, opciones).startScan()
                    .addOnSuccessListener { b -> b.rawValue?.let(vm::registrarConQr) }
            },
            onCodigo = { registrando = null; vm.registrarConCodigo(clase.id, it) },
            onDismiss = { registrando = null },
        )
    }
}

// ─────────────────────────────── Horario ───────────────────────────────

@Composable
private fun ScheduleTab(
    state: StudentClassesUiState,
    onSeleccionarDia: (LocalDate) -> Unit,
    onVerSalon: (String, String) -> Unit,
    onRegistrar: (Clase) -> Unit,
) {
    val esHoy = state.diaSeleccionado == LocalDate.now()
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
                        title = stringResource(R.string.classes_no_classes),
                        message = stringResource(R.string.classes_no_classes_body, Formatos.diaLargo(state.diaSeleccionado.dayOfWeek).lowercase(Formatos.locale)),
                    )
                }
            }
        } else {
            items(state.clasesDelDia, key = { it.id }) { clase ->
                ClassCard(
                    clase,
                    onVerSalon = { onVerSalon(clase.salon.edificioId, clase.salon.id) },
                    onRegistrarAsistencia = if (esHoy && clase.estado != EstadoClase.CANCELADA) ({ onRegistrar(clase) }) else null,
                )
            }
        }
    }
}

/** Tarjeta de clase reutilizable (horario del alumno y carrusel de Inicio). */
@Composable
fun ClassCard(clase: Clase, onVerSalon: () -> Unit, modifier: Modifier = Modifier, onRegistrarAsistencia: (() -> Unit)? = null) {
    MapitaCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.classes_subject_group, clase.materia, clase.grupo),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(clase.docenteNombre, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
            MapitaStatusBadge(stringResource(clase.estado.etiqueta), clase.estado.tono)
        }
        InfoRow(Icons.Outlined.MeetingRoom, "${clase.edificioNombre} · ${clase.salon.nombre} · ${Formatos.piso(clase.salon.piso)}")
        InfoRow(Icons.Outlined.Schedule, Formatos.rangoHoras(clase.horaInicio, clase.horaFin))
        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            if (onRegistrarAsistencia != null) {
                MapitaButton(
                    text = stringResource(R.string.qr_student_button),
                    onClick = onRegistrarAsistencia,
                    style = MapitaButtonStyle.Secondary,
                    fillWidth = false,
                    leadingIcon = Icons.Outlined.QrCodeScanner,
                )
            }
            MapitaButton(
                text = stringResource(R.string.action_view_room),
                onClick = onVerSalon,
                style = MapitaButtonStyle.Outlined,
                fillWidth = false,
                leadingIcon = Icons.Outlined.MeetingRoom,
            )
        }
    }
}

/**
 * Registro de asistencia del alumno: escanear el QR que muestra el maestro (Google Code Scanner,
 * no requiere permiso de cámara) o escribir el código de 6 caracteres.
 */
@Composable
private fun RegistroAsistenciaDialog(clase: Clase, onEscanear: () -> Unit, onCodigo: (String) -> Unit, onDismiss: () -> Unit) {
    var codigo by rememberSaveable { mutableStateOf("") }
    MapitaDialog(
        icon = Icons.Outlined.QrCodeScanner,
        title = stringResource(R.string.qr_student_title),
        message = stringResource(R.string.qr_student_body, clase.materia),
        confirmLabel = stringResource(R.string.qr_student_send),
        onConfirm = { if (codigo.isNotBlank()) onCodigo(codigo) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onDismiss,
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MapitaButton(stringResource(R.string.qr_scan), onClick = onEscanear, leadingIcon = Icons.Outlined.QrCodeScanner)
                MapitaTextField(
                    value = codigo,
                    onValueChange = { codigo = it.uppercase().take(7) },
                    label = stringResource(R.string.qr_code_field),
                    placeholder = "ABC 123",
                    imeAction = ImeAction.Done,
                )
            }
        },
    )
}

// ─────────────────────────────── Resumen ───────────────────────────────

@Composable
private fun SummaryTab(state: StudentClassesUiState) {
    if (state.resumen.all { it.total == 0 }) {
        MapitaEmptyState(
            icon = Icons.Outlined.EventAvailable,
            title = stringResource(R.string.classes_no_records),
            message = stringResource(R.string.classes_no_records_body),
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
                    Text(stringResource(R.string.classes_overall), style = MaterialTheme.typography.labelLarge)
                    Text("$general %", style = MaterialTheme.typography.displaySmall)
                    Text(
                        when (NivelAsistencia.de(general)) {
                            NivelAsistencia.BUENA -> stringResource(R.string.classes_level_good)
                            NivelAsistencia.EN_RIESGO -> stringResource(R.string.classes_level_risk)
                            NivelAsistencia.CRITICA -> stringResource(R.string.classes_level_critical)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (state.tendencia.size >= 2) {
            item { MapitaSectionHeader(stringResource(R.string.classes_weekly_trend)) }
            item { TrendChart(state.tendencia) }
        }
        item { MapitaSectionHeader(stringResource(R.string.classes_by_subject)) }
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
            stringResource(R.string.classes_counts, r.presentes, r.retardos, r.ausencias, r.justificadas),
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
    val context = LocalContext.current
    val descripcion = puntos.joinToString { context.getString(R.string.classes_week_of, Formatos.fechaCorta(it.inicioSemana), it.porcentaje) }
    val cd = stringResource(R.string.classes_trend_cd, descripcion)
    MapitaCard(modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = cd }) {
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
        Text(stringResource(R.string.classes_min_line), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
    }
}

// ─────────────────────────────── Justificantes ───────────────────────────────

@Composable
private fun ExcusesTab(justificantes: List<Justificante>, materias: Map<String, String>, onNuevo: () -> Unit) {
    if (justificantes.isEmpty()) {
        MapitaEmptyState(
            icon = Icons.Outlined.School,
            title = stringResource(R.string.classes_no_requests),
            message = stringResource(R.string.classes_no_requests_body),
            actionLabel = stringResource(R.string.exc_title),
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
        item { MapitaSectionHeader(stringResource(R.string.classes_my_requests)) }
        items(justificantes, key = { it.id }) { j ->
            MapitaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(j.claseId?.let(materias::get) ?: stringResource(R.string.exc_all_classes), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.classes_absence_of, Formatos.fechaLarga(j.fechaFalta).lowercase(Formatos.locale)), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    }
                    MapitaStatusBadge(stringResource(j.estado.etiqueta), j.estado.tono)
                }
                MapitaStatusBadge(stringResource(j.tipo.etiqueta), BadgeTone.Neutral)
                Text(j.descripcion, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (j.fotos.isNotEmpty()) {
                    Text(stringResource(R.string.classes_photos, j.fotos.size), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
            }
        }
    }
}

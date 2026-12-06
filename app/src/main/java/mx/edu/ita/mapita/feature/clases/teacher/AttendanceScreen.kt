package mx.edu.ita.mapita.feature.clases.teacher

import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.ui.text.input.KeyboardType
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import kotlinx.coroutines.delay
import mx.edu.ita.mapita.core.ui.CodigoQr
import java.time.LocalDateTime
import java.time.ZoneId
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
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
    val codigo by vm.codigo.collectAsStateWithLifecycle()
    val usados by vm.usados.collectAsStateWithLifecycle()
    val pidiendoCupo by vm.pidiendoCupo.collectAsStateWithLifecycle()
    val generando by vm.generando.collectAsStateWithLifecycle()
    val sinConexion by vm.sinConexion.collectAsStateWithLifecycle()
    var busqueda by rememberSaveable { mutableStateOf("") }
    val snackbar = remember { SnackbarHostState() }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    LaunchedEffect(guardado) {
        guardado?.let {
            snackbar.showSnackbar(context.getString(R.string.att_saved, it, state.total))
            vm.confirmacionMostrada()
        }
    }
    LaunchedEffect(sinConexion) {
        if (sinConexion) {
            snackbar.showSnackbar(context.getString(R.string.qr_teacher_offline))
            vm.avisoSinConexionMostrado()
        }
    }
    BackHandler(enabled = state.hayCambios) { confirmarSalida = true }

    MapitaScreen(
        title = state.clase?.let { stringResource(R.string.att_title_class, it.materia, it.grupo) } ?: stringResource(R.string.teach_roll_call),
        onBack = { if (state.hayCambios) confirmarSalida = true else onBack() },
        snackbarHostState = snackbar,
        contentWindowInsets = WindowInsets.statusBars,
    ) {
        when {
            state.cargando -> MapitaLoadingState()
            state.alumnos.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.Groups,
                title = stringResource(R.string.att_no_students),
                message = stringResource(R.string.att_no_students_body),
            )
            else -> Column(Modifier.fillMaxSize()) {
                SummaryHeader(state, onMarcarRestantes = vm::marcarRestantesPresentes)
                MapitaButton(
                    text = stringResource(R.string.qr_teacher_button),
                    onClick = vm::pedirCupo,
                    style = MapitaButtonStyle.Outlined,
                    leadingIcon = Icons.Outlined.QrCode2,
                    modifier = Modifier.padding(horizontal = Spacing.lg),
                )
                // Buscador: para marcar a mano a quien llega tarde (después de cerrar el QR).
                MapitaTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = stringResource(R.string.att_search),
                    leadingIcon = Icons.Outlined.Search,
                    modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.sm),
                )
                val visibles = filtrarAlumnos(state.alumnos, busqueda)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    if (visibles.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.att_search_empty, busqueda),
                                style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary,
                                modifier = Modifier.padding(vertical = Spacing.lg),
                            )
                        }
                    }
                    items(visibles, key = { it.alumno.id }) { r ->
                        StudentRow(r, state.estadoDe(r.alumno.id), onMarcar = { vm.marcar(r.alumno.id, it) })
                    }
                }
                HorizontalDivider()
                MapitaButton(
                    text = stringResource(if (state.hayCambios) R.string.att_save else R.string.att_no_changes),
                    onClick = { vm.guardar() },
                    enabled = state.hayCambios,
                    loading = state.guardando,
                    leadingIcon = Icons.Outlined.Save,
                    modifier = Modifier.padding(Spacing.lg).navigationBarsPadding(),
                )
            }
        }
    }

    if (pidiendoCupo) {
        CupoDialog(
            maximo = state.total,
            sugerido = state.faltanPorRegistrar.coerceAtLeast(1),
            generando = generando,
            onGenerar = vm::generarCodigo,
            onCancelar = vm::cancelarCupo,
        )
    }

    codigo?.let { c ->
        // Reloj para ocultar el QR en cuanto vence, aunque nadie más lo toque.
        var ahora by remember { mutableStateOf(java.time.Instant.now()) }
        LaunchedEffect(c) { while (true) { ahora = java.time.Instant.now(); delay(1_000) } }
        val lleno = usados >= c.cupo
        val vencido = !ahora.isBefore(c.expira)
        MapitaDialog(
            icon = when { lleno -> Icons.Outlined.HowToReg; vencido -> Icons.Outlined.TimerOff; else -> Icons.Outlined.QrCode2 },
            title = stringResource(R.string.qr_teacher_title),
            message = stringResource(
                when { lleno -> R.string.qr_full; vencido -> R.string.qr_expired_teacher; else -> R.string.qr_teacher_body },
            ),
            confirmLabel = stringResource(R.string.qr_renew),
            onConfirm = vm::pedirCupo,
            dismissLabel = stringResource(R.string.action_close),
            onDismiss = vm::cerrarCodigo,
            body = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    if (!lleno && !vencido) {
                        CodigoQr(c.contenidoQr, contentDescription = stringResource(R.string.qr_cd, c.codigo), tamano = 220.dp)
                        Text(c.codigo.chunked(3).joinToString(" "), style = MaterialTheme.typography.headlineMedium, letterSpacing = 4.sp)
                        Text(
                            stringResource(R.string.qr_expires, Formatos.hora(LocalDateTime.ofInstant(c.expira, ZoneId.systemDefault()).toLocalTime())),
                            style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary,
                        )
                    }
                    Text(
                        stringResource(R.string.qr_uses, usados.coerceAtMost(c.cupo), c.cupo),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    LinearProgressIndicator(
                        progress = { (usados.toFloat() / c.cupo).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp),
                    )
                }
            },
        )
    }

    if (confirmarSalida) {
        MapitaDialog(
            title = stringResource(R.string.discard_title),
            message = stringResource(R.string.att_discard_body),
            confirmLabel = stringResource(R.string.att_save_exit),
            onConfirm = { confirmarSalida = false; vm.guardar(alTerminar = onBack) },
            dismissLabel = stringResource(R.string.discard_confirm),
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
                    stringResource(R.string.att_registered, state.registrados, state.total),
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
            EstadoAsistencia.entries.map { "${stringResource(it.etiqueta)} ${state.conteo(it)}" }.joinToString("  ·  "),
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
                    Text(stringResource(R.string.att_mark_rest, state.faltanPorRegistrar), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** El maestro cuenta a los alumnos presentes: solo ese número podrá registrarse con el QR. */
@Composable
private fun CupoDialog(maximo: Int, sugerido: Int, generando: Boolean, onGenerar: (Int) -> Unit, onCancelar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf(sugerido.coerceAtMost(maximo).toString()) }
    val numero = texto.toIntOrNull()
    val valido = numero != null && numero in 1..maximo
    MapitaDialog(
        icon = Icons.Outlined.Groups,
        title = stringResource(R.string.qr_cupo_title),
        message = stringResource(R.string.qr_cupo_body),
        confirmLabel = stringResource(R.string.qr_generate),
        onConfirm = { if (valido && !generando) onGenerar(numero!!) },
        dismissLabel = stringResource(R.string.action_cancel),
        onDismiss = onCancelar,
        body = {
            MapitaTextField(
                value = texto,
                onValueChange = { nuevo -> texto = nuevo.filter(Char::isDigit).take(3) },
                label = stringResource(R.string.qr_cupo_field),
                keyboardType = KeyboardType.Number,
                errorMessage = if (valido || texto.isEmpty()) null else stringResource(R.string.qr_cupo_error, maximo),
                supportingText = if (generando) stringResource(R.string.qr_generating) else null,
            )
        },
    )
}

private data class Opcion(val estado: EstadoAsistencia, @param:StringRes val corto: Int, val icono: ImageVector)

private val opciones = listOf(
    Opcion(EstadoAsistencia.PRESENTE, R.string.att_short_present, Icons.Outlined.Check),
    Opcion(EstadoAsistencia.AUSENTE, R.string.att_short_absent, Icons.Outlined.Close),
    Opcion(EstadoAsistencia.RETARDO, R.string.att_short_late, Icons.Outlined.Schedule),
    Opcion(EstadoAsistencia.JUSTIFICADO, R.string.att_short_excused, Icons.Outlined.EditNote),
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
                Text(stringResource(R.string.att_unregistered), style = MaterialTheme.typography.labelMedium, color = MapitaTheme.colors.textSecondary)
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            opciones.forEach { o ->
                val sel = o.estado == estado
                val color = colorDe(o.estado)
                val cdEstado = "${r.alumno.nombre}: ${stringResource(o.estado.etiqueta)}"
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (sel) color else MaterialTheme.colorScheme.surface,
                    contentColor = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    border = BorderStroke(1.dp, if (sel) color else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .selectable(selected = sel, role = Role.RadioButton, onClick = { onMarcar(o.estado) })
                        .semantics { contentDescription = cdEstado },
                ) {
                    Column(Modifier.padding(vertical = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(o.icono, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(stringResource(o.corto), style = MaterialTheme.typography.labelSmall, maxLines = 1)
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

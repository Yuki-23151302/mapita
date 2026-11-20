package mx.edu.ita.mapita.feature.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaDropdownField
import mx.edu.ita.mapita.core.designsystem.component.MapitaPhotoPicker
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.rememberCameraCapture
import mx.edu.ita.mapita.data.repository.ReportRepository.Companion.MAX_DESCRIPCION
import mx.edu.ita.mapita.data.repository.ReportRepository.Companion.MAX_FOTOS
import mx.edu.ita.mapita.feature.reports.ReportFormState.Campo

/**
 * Formulario «Reporte de fallas» (RF-11, CP-10, CP-11): tipo, edificio, piso,
 * aula o área, descripción y fotografías (galería o cámara). Sin conexión se
 * guarda y se envía después.
 */
@Composable
fun ReportFormScreen(usuarioId: String, onBack: () -> Unit, onVerReporte: (String) -> Unit) {
    val vm = mapitaViewModel(key = "nuevo-reporte-$usuarioId") { c, _ ->
        ReportFormViewModel(c.reportRepository, c.campusRepository, c.authRepository, c.fotoStorage, usuarioId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val autor by vm.autor.collectAsStateWithLifecycle()
    val edificios by vm.edificios.collectAsStateWithLifecycle()
    val areas by vm.areas.collectAsStateWithLifecycle()
    val camara = rememberCameraCapture(onFoto = vm::agregarFotoCamara)
    val enLinea = LocalEnLinea.current
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    val bloqueado = state.enviando

    BackHandler(enabled = state.tieneCambios && state.creadoId == null) { confirmarSalida = true }

    MapitaScreen(
        title = "Reporte de fallas",
        onBack = { if (state.tieneCambios && state.creadoId == null) confirmarSalida = true else onBack() },
        contentWindowInsets = WindowInsets.statusBars,
    ) {
        if (state.enviando || state.procesandoFotos) LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondary)
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                autor?.let { u ->
                    MapitaCard(style = MapitaCardStyle.Brand) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(u.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            MapitaStatusBadge(u.rol.etiqueta, BadgeTone.Gold)
                        }
                        Text("${u.numControl} · ${u.correo}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Los campos marcados con * son obligatorios.", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)

                MapitaDropdownField(
                    label = "Tipo de incidencia *",
                    options = TipoIncidencia.entries,
                    selected = state.tipo,
                    onSelect = vm::onTipo,
                    optionLabel = { it.etiqueta },
                    placeholder = "Selecciona una categoría",
                    errorMessage = state.errores[Campo.TIPO],
                    enabled = !bloqueado,
                )
                MapitaDropdownField(
                    label = "Edificio *",
                    options = edificios,
                    selected = state.edificio,
                    onSelect = vm::onEdificio,
                    optionLabel = { it.nombre },
                    placeholder = "Selecciona un edificio",
                    errorMessage = state.errores[Campo.EDIFICIO],
                    enabled = !bloqueado,
                )
                MapitaDropdownField(
                    label = "Piso *",
                    options = state.pisosDisponibles,
                    selected = state.piso,
                    onSelect = vm::onPiso,
                    optionLabel = Formatos::piso,
                    placeholder = if (state.edificio == null) "Primero elige el edificio" else "Selecciona un piso",
                    errorMessage = state.errores[Campo.PISO],
                    enabled = !bloqueado && state.edificio != null,
                )
                MapitaDropdownField(
                    label = "Aula o área *",
                    options = areas,
                    selected = state.area,
                    onSelect = vm::onArea,
                    optionLabel = { it.etiqueta },
                    placeholder = if (state.edificio == null) "Primero elige el edificio" else "Selecciona un aula o área",
                    errorMessage = state.errores[Campo.AREA].takeIf { state.area?.salon != null || state.area == null },
                    enabled = !bloqueado && state.edificio != null,
                )
                if (state.area != null && state.area?.salon == null) {
                    MapitaTextField(
                        value = state.areaLibre,
                        onValueChange = vm::onAreaLibre,
                        label = "Describe el área *",
                        placeholder = "Ej. Pasillo planta baja, junto a la entrada",
                        leadingIcon = Icons.Outlined.Place,
                        errorMessage = state.errores[Campo.AREA],
                        maxLength = 80,
                        enabled = !bloqueado,
                    )
                }
                MapitaTextField(
                    value = state.descripcion,
                    onValueChange = vm::onDescripcion,
                    label = "Descripción *",
                    placeholder = "¿Qué falla? ¿Desde cuándo? ¿Es un riesgo?",
                    leadingIcon = Icons.Outlined.EditNote,
                    singleLine = false,
                    minLines = 4,
                    maxLength = MAX_DESCRIPCION,
                    errorMessage = state.errores[Campo.DESCRIPCION],
                    imeAction = ImeAction.Default,
                    enabled = !bloqueado,
                )
                MapitaPhotoPicker(
                    fotos = state.fotos,
                    onAgregar = vm::agregarFotos,
                    onQuitar = vm::quitarFoto,
                    max = MAX_FOTOS,
                    enabled = !bloqueado && !state.procesandoFotos,
                    onTomarFoto = camara::tomarFoto,
                )
                if (!enLinea) {
                    Text(
                        "Sin conexión: el reporte se guardará en tu teléfono y se enviará al recuperar internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                    )
                }
                MapitaButton(
                    text = "Enviar Reporte",
                    onClick = vm::enviar,
                    loading = state.enviando,
                    enabled = !state.procesandoFotos,
                    leadingIcon = Icons.AutoMirrored.Outlined.Send,
                )
            }
        }
    }

    state.creadoId?.let { id ->
        MapitaDialog(
            icon = Icons.Outlined.CheckCircle,
            iconTint = MapitaTheme.colors.success,
            title = "Reporte registrado",
            message = if (enLinea) "Tu reporte quedó como «Pendiente». Te avisaremos cuando cambie de estado."
            else "Tu reporte quedó guardado como «Pendiente» y se enviará en cuanto tengas conexión.",
            confirmLabel = "Ver seguimiento",
            onConfirm = { onVerReporte(id) },
            dismissLabel = "Volver a Reportes",
            onDismiss = onBack,
        )
    }
    if (confirmarSalida) {
        MapitaDialog(
            title = "¿Descartar el reporte?",
            message = "Perderás los datos y fotos que capturaste.",
            confirmLabel = "Descartar",
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarSalida = false; onBack() },
            dismissLabel = "Seguir editando",
            onDismiss = { confirmarSalida = false },
        )
    }
}

package mx.edu.ita.mapita.feature.reports

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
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
        title = stringResource(R.string.rep_form_title),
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
                            MapitaStatusBadge(stringResource(u.rol.etiqueta), BadgeTone.Gold)
                        }
                        Text("${u.numControl} · ${u.correo}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(stringResource(R.string.form_required_hint), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)

                MapitaDropdownField(
                    label = stringResource(R.string.rep_field_type),
                    options = TipoIncidencia.entries,
                    selected = state.tipo,
                    onSelect = vm::onTipo,
                    optionLabel = { stringResource(it.etiqueta) },
                    placeholder = stringResource(R.string.rep_field_type_ph),
                    errorMessage = state.errores[Campo.TIPO]?.resolver(),
                    enabled = !bloqueado,
                )
                MapitaDropdownField(
                    label = stringResource(R.string.evadm_field_building),
                    options = edificios,
                    selected = state.edificio,
                    onSelect = vm::onEdificio,
                    optionLabel = { it.nombre },
                    placeholder = stringResource(R.string.rep_field_building_ph),
                    errorMessage = state.errores[Campo.EDIFICIO]?.resolver(),
                    enabled = !bloqueado,
                )
                MapitaDropdownField(
                    label = stringResource(R.string.rep_field_floor),
                    options = state.pisosDisponibles,
                    selected = state.piso,
                    onSelect = vm::onPiso,
                    optionLabel = { Formatos.piso(it) },
                    placeholder = stringResource(if (state.edificio == null) R.string.rep_choose_building_first else R.string.rep_field_floor_ph),
                    errorMessage = state.errores[Campo.PISO]?.resolver(),
                    enabled = !bloqueado && state.edificio != null,
                )
                MapitaDropdownField(
                    label = stringResource(R.string.rep_field_area),
                    options = areas,
                    selected = state.area,
                    onSelect = vm::onArea,
                    optionLabel = { it.salon?.nombre ?: stringResource(R.string.rep_other_area) },
                    placeholder = stringResource(if (state.edificio == null) R.string.rep_choose_building_first else R.string.rep_field_area_ph),
                    errorMessage = state.errores[Campo.AREA]?.resolver().takeIf { state.area?.salon != null || state.area == null },
                    enabled = !bloqueado && state.edificio != null,
                )
                if (state.area != null && state.area?.salon == null) {
                    MapitaTextField(
                        value = state.areaLibre,
                        onValueChange = vm::onAreaLibre,
                        label = stringResource(R.string.rep_field_area_free),
                        placeholder = stringResource(R.string.rep_field_area_free_ph),
                        leadingIcon = Icons.Outlined.Place,
                        errorMessage = state.errores[Campo.AREA]?.resolver(),
                        maxLength = 80,
                        enabled = !bloqueado,
                    )
                }
                MapitaTextField(
                    value = state.descripcion,
                    onValueChange = vm::onDescripcion,
                    label = stringResource(R.string.evadm_field_desc),
                    placeholder = stringResource(R.string.rep_field_desc_ph),
                    leadingIcon = Icons.Outlined.EditNote,
                    singleLine = false,
                    minLines = 4,
                    maxLength = MAX_DESCRIPCION,
                    errorMessage = state.errores[Campo.DESCRIPCION]?.resolver(),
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
                        stringResource(R.string.rep_offline_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                    )
                }
                MapitaButton(
                    text = stringResource(R.string.rep_send),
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
            title = stringResource(R.string.rep_created_title),
            message = stringResource(if (enLinea) R.string.rep_created_online else R.string.rep_created_offline),
            confirmLabel = stringResource(R.string.rep_view_tracking),
            onConfirm = { onVerReporte(id) },
            dismissLabel = stringResource(R.string.rep_back_to_list),
            onDismiss = onBack,
        )
    }
    if (confirmarSalida) {
        MapitaDialog(
            title = stringResource(R.string.rep_discard_title),
            message = stringResource(R.string.rep_discard_body),
            confirmLabel = stringResource(R.string.action_discard),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarSalida = false; onBack() },
            dismissLabel = stringResource(R.string.discard_keep),
            onDismiss = { confirmarSalida = false },
        )
    }
}

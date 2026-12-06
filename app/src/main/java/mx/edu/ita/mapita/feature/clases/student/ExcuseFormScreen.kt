package mx.edu.ita.mapita.feature.clases.student

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDateField
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaDropdownField
import mx.edu.ita.mapita.core.designsystem.component.MapitaPhotoPicker
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.TipoJustificante
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.core.ui.rememberCameraCapture
import mx.edu.ita.mapita.feature.clases.student.ExcuseFormViewModel.Companion.MAX_DESCRIPCION
import mx.edu.ita.mapita.feature.clases.student.ExcuseFormViewModel.Companion.MAX_FOTOS
import androidx.compose.ui.text.input.ImeAction

/**
 * Formulario «Solicitar justificante» (RF-08, Figura A.9): fecha, tipo,
 * materia, descripción y hasta 5 fotografías. Valida campos obligatorios,
 * confirma al enviar y avisa si hay cambios sin enviar al salir.
 */
@Composable
fun ExcuseFormScreen(alumnoId: String, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "justificante-$alumnoId") { c, _ ->
        ExcuseFormViewModel(c.academicRepository, c.fotoStorage, alumnoId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val materias by vm.materias.collectAsStateWithLifecycle()
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    val enLinea = LocalEnLinea.current
    val camara = rememberCameraCapture(onFoto = vm::agregarFotoCamara)

    val salir = { if (state.tieneCambios && !state.enviado) confirmarSalida = true else onBack() }
    BackHandler(enabled = state.tieneCambios && !state.enviado) { confirmarSalida = true }

    MapitaScreen(title = stringResource(R.string.exc_title), onBack = salir, contentWindowInsets = WindowInsets.statusBars) {
        if (state.enviando || state.procesandoFotos) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondary)
        }
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    stringResource(R.string.form_required_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                )
                MapitaDateField(
                    label = stringResource(R.string.exc_date),
                    value = state.fecha,
                    onValueChange = vm::onFecha,
                    errorMessage = state.errorFecha?.resolver(),
                )
                MapitaDropdownField(
                    label = stringResource(R.string.exc_type),
                    options = TipoJustificante.entries,
                    selected = state.tipo,
                    onSelect = vm::onTipo,
                    optionLabel = { stringResource(it.etiqueta) },
                    errorMessage = state.errorTipo?.resolver(),
                    enabled = !state.enviando,
                )
                MapitaDropdownField(
                    label = stringResource(R.string.exc_subject),
                    options = materias,
                    selected = state.materia,
                    onSelect = vm::onMateria,
                    optionLabel = { if (it.claseId == null) stringResource(R.string.exc_all_classes) else it.nombre },
                    placeholder = stringResource(R.string.exc_all_classes),
                    enabled = !state.enviando,
                )
                MapitaTextField(
                    value = state.descripcion,
                    onValueChange = vm::onDescripcion,
                    label = stringResource(R.string.exc_reason),
                    leadingIcon = Icons.Outlined.EditNote,
                    singleLine = false,
                    minLines = 4,
                    maxLength = MAX_DESCRIPCION,
                    errorMessage = state.errorDescripcion?.resolver(),
                    imeAction = ImeAction.Default,
                    enabled = !state.enviando,
                )
                MapitaPhotoPicker(
                    fotos = state.fotos,
                    onAgregar = vm::agregarFotos,
                    onQuitar = vm::quitarFoto,
                    max = MAX_FOTOS,
                    enabled = !state.enviando && !state.procesandoFotos,
                    onTomarFoto = camara::tomarFoto,
                )
                if (!enLinea) {
                    Text(
                        stringResource(R.string.exc_offline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                    )
                }
                MapitaButton(
                    text = stringResource(R.string.exc_send),
                    onClick = vm::enviar,
                    loading = state.enviando,
                    enabled = !state.procesandoFotos,
                    leadingIcon = Icons.AutoMirrored.Outlined.Send,
                )
            }
        }
    }

    if (state.enviado) {
        MapitaDialog(
            icon = Icons.Outlined.CheckCircle,
            iconTint = MapitaTheme.colors.success,
            title = stringResource(R.string.exc_sent_title),
            message = stringResource(R.string.exc_sent_body),
            confirmLabel = stringResource(R.string.action_understood),
            onConfirm = onBack,
            onDismiss = onBack,
        )
    }
    if (confirmarSalida) {
        MapitaDialog(
            title = stringResource(R.string.exc_discard_title),
            message = stringResource(R.string.exc_discard_body),
            confirmLabel = stringResource(R.string.action_discard),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarSalida = false; onBack() },
            dismissLabel = stringResource(R.string.discard_keep),
            onDismiss = { confirmarSalida = false },
        )
    }
}

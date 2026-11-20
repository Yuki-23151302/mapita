package mx.edu.ita.mapita.feature.clases.student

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

    MapitaScreen(title = "Solicitar justificante", onBack = salir, contentWindowInsets = WindowInsets.statusBars) {
        if (state.enviando || state.procesandoFotos) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.secondary)
        }
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    "Los campos marcados con * son obligatorios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                )
                MapitaDateField(
                    label = "Fecha de la falta *",
                    value = state.fecha,
                    onValueChange = vm::onFecha,
                    errorMessage = state.errorFecha,
                )
                MapitaDropdownField(
                    label = "Tipo de justificante *",
                    options = TipoJustificante.entries,
                    selected = state.tipo,
                    onSelect = vm::onTipo,
                    optionLabel = { it.etiqueta },
                    errorMessage = state.errorTipo,
                    enabled = !state.enviando,
                )
                MapitaDropdownField(
                    label = "Materia",
                    options = materias,
                    selected = state.materia,
                    onSelect = vm::onMateria,
                    optionLabel = { it.nombre },
                    placeholder = "Todas las clases del día",
                    enabled = !state.enviando,
                )
                MapitaTextField(
                    value = state.descripcion,
                    onValueChange = vm::onDescripcion,
                    label = "Descripción del motivo *",
                    leadingIcon = Icons.Outlined.EditNote,
                    singleLine = false,
                    minLines = 4,
                    maxLength = MAX_DESCRIPCION,
                    errorMessage = state.errorDescripcion,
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
                        "Sin conexión: tu solicitud se guardará y se enviará en cuanto vuelvas a tener internet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                    )
                }
                MapitaButton(
                    text = "Enviar Solicitud",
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
            title = "Solicitud enviada",
            message = "Tu maestro revisará el justificante. Verás el estado en la pestaña Justificantes.",
            confirmLabel = "Entendido",
            onConfirm = onBack,
            onDismiss = onBack,
        )
    }
    if (confirmarSalida) {
        MapitaDialog(
            title = "¿Descartar la solicitud?",
            message = "Perderás los datos que capturaste.",
            confirmLabel = "Descartar",
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarSalida = false; onBack() },
            dismissLabel = "Seguir editando",
            onDismiss = { confirmarSalida = false },
        )
    }
}

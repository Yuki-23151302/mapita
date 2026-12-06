package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.Formatos
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MapitaTheme.colors.fieldContainer,
    unfocusedContainerColor = MapitaTheme.colors.fieldContainer,
    errorContainerColor = MapitaTheme.colors.dangerContainer,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MapitaTheme.colors.fieldBorder,
    errorBorderColor = MapitaTheme.colors.danger,
)

/**
 * Selector de una opción (menú desplegable) con el mismo estilo crema de los
 * campos de texto («Tipo de justificante», «Edificio», «Piso»…).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> MapitaDropdownField(
    label: String,
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.field_select_option),
    errorMessage: String? = null,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = if (selected != null) optionLabel(selected) else "",
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { { Text(it) } },
            shape = MaterialTheme.shapes.medium,
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
                .semantics { if (errorMessage != null) error(errorMessage) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = { onSelect(option); expanded = false },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/**
 * Campo de fecha con calendario. Por defecto solo permite fechas pasadas o la
 * de hoy (p. ej. «Fecha de la falta»).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapitaDateField(
    label: String,
    value: LocalDate?,
    onValueChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    maxDate: LocalDate = LocalDate.now(),
    minDate: LocalDate = LocalDate.now().minusDays(30),
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sinElegir = stringResource(R.string.field_not_chosen)
    val texto = value?.let(Formatos::fechaLarga).orEmpty()
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.field_pick_date)) },
            trailingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { { Text(it) } },
            shape = MaterialTheme.shapes.medium,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        // Capa táctil sobre el campo de solo lectura: abre el calendario.
        Surface(
            onClick = { open = true },
            color = androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier
                .matchParentSize()
                .padding(top = 8.dp, bottom = if (errorMessage != null) 24.dp else 0.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = "$label: ${texto.ifEmpty { sinElegir }}"
                },
        ) {}
    }
    if (open) {
        // Calendario siempre en español, aunque el teléfono esté en otro idioma.
        val config = LocalConfiguration.current
        // Solo afecta al calendario (no cambia el idioma de la app), por eso no aplica la advertencia de Play Core.
        @SuppressLint("AppBundleLocaleChanges")
        val configEs = remember(config) { Configuration(config).apply { setLocale(Formatos.locale) } }
        CompositionLocalProvider(LocalConfiguration provides configEs) {
            SpanishDatePickerDialog(label, value, minDate, maxDate, onValueChange, onClose = { open = false })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpanishDatePickerDialog(
    label: String,
    value: LocalDate?,
    minDate: LocalDate,
    maxDate: LocalDate,
    onValueChange: (LocalDate) -> Unit,
    onClose: () -> Unit,
) {
    run {
        val toMillis = { d: LocalDate -> d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() }
        val state = rememberDatePickerState(
            initialSelectedDateMillis = value?.let(toMillis),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis in toMillis(minDate)..toMillis(maxDate)
                override fun isSelectableYear(year: Int) = year in minDate.year..maxDate.year
            },
        )
        DatePickerDialog(
            onDismissRequest = onClose,
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            onValueChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        onClose()
                    },
                    enabled = state.selectedDateMillis != null,
                ) { Text(stringResource(R.string.action_accept)) }
            },
            dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
        ) {
            DatePicker(
                state = state,
                title = { Text(label.removeSuffix(" *"), modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
                headline = {
                    val elegido = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    Text(
                        elegido?.let(Formatos::fechaLarga) ?: stringResource(R.string.field_pick_date),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
                    )
                },
                showModeToggle = false,
            )
        }
    }
}

/**
 * Evidencia fotográfica: miniaturas + botón «Agregar fotografías» con el
 * selector de fotos del sistema (no requiere permiso de almacenamiento).
 */
@Composable
fun MapitaPhotoPicker(
    fotos: List<String>,
    onAgregar: (List<Uri>) -> Unit,
    onQuitar: (String) -> Unit,
    modifier: Modifier = Modifier,
    max: Int = 5,
    enabled: Boolean = true,
    /** Si se indica, se ofrece también «Tomar foto» con la cámara. */
    onTomarFoto: (() -> Unit)? = null,
) {
    val restantes = max - fotos.size
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = max.coerceAtLeast(2)),
    ) { uris -> if (uris.isNotEmpty()) onAgregar(uris.take(restantes)) }
    val habilitado = enabled && restantes > 0

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(stringResource(R.string.photos_add), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            PhotoSourceButton(
                icon = Icons.Outlined.AddPhotoAlternate,
                label = stringResource(R.string.photos_gallery),
                enabled = habilitado,
                onClick = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            )
            if (onTomarFoto != null) {
                PhotoSourceButton(
                    icon = Icons.Outlined.PhotoCamera,
                    label = stringResource(R.string.photos_take),
                    enabled = habilitado,
                    onClick = onTomarFoto,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Text(
            if (restantes > 0) stringResource(R.string.photos_remaining, restantes, max) else stringResource(R.string.photos_max, max),
            style = MaterialTheme.typography.bodySmall,
            color = MapitaTheme.colors.textSecondary,
        )
        if (fotos.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                items(fotos, key = { it }) { ruta ->
                    Box {
                        AsyncImage(
                            model = File(ruta),
                            contentDescription = stringResource(R.string.photos_attached_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(88.dp).clip(MaterialTheme.shapes.medium),
                        )
                        IconButton(
                            onClick = { onQuitar(ruta) },
                            enabled = enabled,
                            modifier = Modifier.align(Alignment.TopEnd),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.photos_remove_cd),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f), CircleShape).padding(2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoSourceButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (enabled) 0.5f else 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(Modifier.padding(Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** Campo de hora con reloj de 24 h («Hora de inicio», «Hora de fin»). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapitaTimeField(
    label: String,
    value: LocalTime?,
    onValueChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val sinElegir = stringResource(R.string.field_not_chosen)
    val texto = value?.let(Formatos::hora).orEmpty()
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.field_pick_time)) },
            trailingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
            isError = errorMessage != null,
            supportingText = errorMessage?.let { { Text(it) } },
            shape = MaterialTheme.shapes.medium,
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            onClick = { open = true },
            color = androidx.compose.ui.graphics.Color.Transparent,
            modifier = Modifier
                .matchParentSize()
                .padding(top = 8.dp, bottom = if (errorMessage != null) 24.dp else 0.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = "$label: ${texto.ifEmpty { sinElegir }}"
                },
        ) {}
    }
    if (open) {
        val state = rememberTimePickerState(initialHour = value?.hour ?: 9, initialMinute = value?.minute ?: 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label.removeSuffix(" *")) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = { onValueChange(LocalTime.of(state.hour, state.minute)); open = false }) { Text(stringResource(R.string.action_accept)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

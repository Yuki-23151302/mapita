package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme

/**
 * Campo de texto maestro (fondo crema del prototipo).
 *
 * Estados: reposo, foco (borde verde), error (borde rojo + mensaje + ícono),
 * deshabilitado y contraseña con botón mostrar/ocultar.
 *
 * @param errorMessage si no es nulo, el campo se muestra en estado de error y
 *   el mensaje se anuncia a TalkBack.
 * @param supportingText ayuda visible cuando no hay error (p. ej. «8 dígitos»).
 */
@Composable
fun MapitaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    errorMessage: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLength: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val isError = errorMessage != null
    val ext = MapitaTheme.colors
    val scheme = MaterialTheme.colorScheme

    OutlinedTextField(
        value = value,
        onValueChange = { new -> if (maxLength == null || new.length <= maxLength) onValueChange(new) },
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (errorMessage != null) error(errorMessage) },
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = when {
            isPassword -> {
                {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = stringResource(if (passwordVisible) R.string.cd_hide_password else R.string.cd_show_password),
                        )
                    }
                }
            }
            isError -> { { Icon(Icons.Outlined.ErrorOutline, contentDescription = null) } }
            else -> null
        },
        supportingText = when {
            errorMessage != null -> { { Text(errorMessage) } }
            supportingText != null -> { { Text(supportingText) } }
            maxLength != null && !singleLine -> { { Text("${value.length}/$maxLength") } }
            else -> null
        },
        isError = isError,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = keyboardActions,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ext.fieldContainer,
            unfocusedContainerColor = ext.fieldContainer,
            errorContainerColor = ext.dangerContainer,
            disabledContainerColor = scheme.surfaceVariant,
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = ext.fieldBorder,
            errorBorderColor = ext.danger,
            focusedLabelColor = scheme.primary,
            cursorColor = scheme.primary,
        ),
    )
}

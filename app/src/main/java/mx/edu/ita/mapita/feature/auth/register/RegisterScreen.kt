package mx.edu.ita.mapita.feature.auth.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.mapitaViewModel

/**
 * «Crear cuenta» (Register): alta de alumno con número de control, correo
 * institucional y contraseña. Al terminar entra directo a la app.
 * En horizontal los campos se acomodan en dos columnas.
 */
@Composable
fun RegisterScreen(onBack: () -> Unit, onVerTerminos: () -> Unit) {
    val vm = mapitaViewModel { c, _ -> RegisterViewModel(c.authRepository, c.sessionRepository) }
    val s by vm.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val horizontal = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    MapitaScreen(title = stringResource(R.string.reg_title), onBack = onBack, contentWindowInsets = WindowInsets.safeDrawing) {
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (horizontal) Sizing.ContentMaxWidth * 2 else Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(stringResource(R.string.reg_subtitle), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary)
                val datos: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MapitaTextField(s.numControl, vm::onControl, stringResource(R.string.login_control), leadingIcon = Icons.Outlined.Badge,
                            supportingText = stringResource(R.string.login_control_help), errorMessage = s.errores[CampoRegistro.CONTROL]?.let { stringResource(it) },
                            keyboardType = KeyboardType.Number, imeAction = ImeAction.Next, keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), enabled = !s.cargando)
                        MapitaTextField(s.nombre, vm::onNombre, stringResource(R.string.reg_name), leadingIcon = Icons.Outlined.Person,
                            errorMessage = s.errores[CampoRegistro.NOMBRE]?.let { stringResource(it) }, imeAction = ImeAction.Next,
                            keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), enabled = !s.cargando)
                        MapitaTextField(s.correo, vm::onCorreo, stringResource(R.string.rec_email), leadingIcon = Icons.Outlined.Email,
                            supportingText = stringResource(R.string.rec_email_help), errorMessage = s.errores[CampoRegistro.CORREO]?.let { stringResource(it) },
                            keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), enabled = !s.cargando)
                    }
                }
                val acceso: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MapitaTextField(s.carrera, vm::onCarrera, stringResource(R.string.reg_career), leadingIcon = Icons.Outlined.School,
                            imeAction = ImeAction.Next, keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), enabled = !s.cargando)
                        MapitaTextField(s.password, vm::onPassword, stringResource(R.string.login_password), leadingIcon = Icons.Outlined.Lock, isPassword = true,
                            supportingText = stringResource(R.string.reg_password_help), errorMessage = s.errores[CampoRegistro.PASSWORD]?.let { stringResource(it) },
                            imeAction = ImeAction.Next, keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }), enabled = !s.cargando)
                        MapitaTextField(s.confirmar, vm::onConfirmar, stringResource(R.string.reg_confirm), leadingIcon = Icons.Outlined.Lock, isPassword = true,
                            errorMessage = s.errores[CampoRegistro.CONFIRMAR]?.let { stringResource(it) },
                            imeAction = ImeAction.Done, keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }), enabled = !s.cargando)
                    }
                }
                if (horizontal) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) { datos(Modifier.weight(1f)); acceso(Modifier.weight(1f)) }
                } else { datos(Modifier); acceso(Modifier) }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = s.aceptaTerminos, onCheckedChange = vm::onTerminos, enabled = !s.cargando)
                    Text(stringResource(R.string.reg_terms), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                MapitaTextButton(stringResource(R.string.reg_terms_read), onClick = onVerTerminos)
                s.errores[CampoRegistro.TERMINOS]?.let {
                    Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                MapitaButton(
                    text = stringResource(R.string.reg_submit),
                    onClick = { focus.clearFocus(); vm.registrar() },
                    loading = s.cargando,
                    leadingIcon = Icons.Outlined.PersonAdd,
                )
                MapitaTextButton(stringResource(R.string.reg_have_account), onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

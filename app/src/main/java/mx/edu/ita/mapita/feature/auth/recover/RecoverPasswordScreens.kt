package mx.edu.ita.mapita.feature.auth.recover

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Support
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.component.SystemBarsAppearance
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.mapitaViewModel

/** Frame «Recuperar Contraseña». */
@Composable
fun RecoverPasswordScreen(onBack: () -> Unit, onSent: (String) -> Unit) {
    SystemBarsAppearance(darkBackground = false)
    val vm = mapitaViewModel { c, _ -> RecoverPasswordViewModel(c.authRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    LaunchedEffect(state.enviadoA) {
        state.enviadoA?.let { onSent(it); vm.navegacionAtendida() }
    }

    MapitaScreen(title = "", onBack = onBack, contentWindowInsets = WindowInsets.safeDrawing) {
        FormColumn {
            Text(
                stringResource(R.string.rec_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.rec_body), style = MaterialTheme.typography.bodyLarge)
            MapitaTextField(
                value = state.correo,
                onValueChange = vm::onCorreoChange,
                label = stringResource(R.string.rec_email),
                leadingIcon = Icons.Outlined.AlternateEmail,
                supportingText = stringResource(R.string.rec_email_help),
                errorMessage = state.error?.let { stringResource(it) },
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Send,
                keyboardActions = KeyboardActions(onSend = { focus.clearFocus(); vm.enviar() }),
                enabled = !state.cargando,
            )
            MapitaButton(
                text = stringResource(R.string.rec_submit),
                onClick = { focus.clearFocus(); vm.enviar() },
                enabled = state.correo.isNotBlank() || state.cargando,
                loading = state.cargando,
            )
            HelpNote()
        }
    }
}

/** Frame «Recuperar Contraseña Confirmación» con contador para reenviar. */
@Composable
fun RecoverConfirmationScreen(correo: String, onBackToLogin: () -> Unit) {
    SystemBarsAppearance(darkBackground = false)
    val vm = mapitaViewModel(key = correo) { c, _ -> RecoverConfirmationViewModel(c.authRepository, correo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val reenviadoMsg = stringResource(R.string.rec_resent)

    LaunchedEffect(state.reenviado) {
        if (state.reenviado) { snackbar.showSnackbar(reenviadoMsg); vm.avisoReenvioMostrado() }
    }

    MapitaScreen(title = "", onBack = onBackToLogin, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.safeDrawing) {
        FormColumn(centered = true) {
            Box(
                Modifier.size(Sizing.IllustrationSize).background(MapitaTheme.colors.successContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, tint = MapitaTheme.colors.success, modifier = Modifier.size(48.dp)) }
            Text(
                stringResource(R.string.rec_ok_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
            )
            Text(stringResource(R.string.rec_ok_body, correo), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Text(stringResource(R.string.rec_ok_spam), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary, textAlign = TextAlign.Center)

            MapitaButton(text = stringResource(R.string.rec_back_login), onClick = onBackToLogin)
            MapitaButton(
                text = if (state.puedeReenviar || state.reenviando) stringResource(R.string.rec_resend)
                else stringResource(R.string.rec_resend_in, state.segundosParaReenviar),
                onClick = vm::reenviar,
                style = MapitaButtonStyle.Outlined,
                enabled = state.puedeReenviar,
                loading = state.reenviando,
            )
            state.error?.let {
                Text(stringResource(it), color = MapitaTheme.colors.danger, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            HelpNote()
        }
    }
}

@Composable
private fun FormColumn(centered: Boolean = false, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        ) { content() }
    }
}

@Composable
private fun HelpNote() {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Icon(Icons.Outlined.Support, contentDescription = null, tint = MapitaTheme.colors.textSecondary)
        Text(stringResource(R.string.rec_help), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
    }
}

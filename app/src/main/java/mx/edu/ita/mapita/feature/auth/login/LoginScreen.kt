package mx.edu.ita.mapita.feature.auth.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.LocalActivity
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.runtime.Composable
import androidx.fragment.app.FragmentActivity
import mx.edu.ita.mapita.core.security.Biometria
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogo
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogoVariant
import mx.edu.ita.mapita.core.designsystem.component.MapitaOfflineBanner
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.component.SystemBarsAppearance
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.mapitaViewModel

/** Pantalla con estado (conectada al ViewModel). */
@Composable
fun LoginScreen(onForgotPassword: () -> Unit, onRegister: () -> Unit = {}) {
    val vm = mapitaViewModel { c, _ -> LoginViewModel(c.authRepository, c.sessionRepository, c.settingsRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? FragmentActivity
    val titulo = stringResource(R.string.bio_prompt_login_title)
    val subtitulo = stringResource(R.string.bio_prompt_subtitle)
    val cancelar = stringResource(R.string.bio_prompt_cancel)
    LoginContent(
        onRegister = onRegister,
        onBiometric = if (activity != null && state.cuentaBiometrica != null) {
            { Biometria.autenticar(activity, titulo, subtitulo, cancelar, onExito = vm::entrarConBiometria, onError = { vm.errorBiometria() }) }
        } else null,
        state = state,
        onNumControlChange = vm::onNumControlChange,
        onPasswordChange = vm::onPasswordChange,
        onSubmit = vm::iniciarSesion,
        onGuest = { vm.entrarComoInvitado() },
        onForgotPassword = onForgotPassword,
    )
}

/**
 * Frame «Inicio de Sesión»: encabezado verde con el título, campos crema,
 * enlace de recuperación, acción principal y acceso como invitado.
 * El contenido se desplaza y respeta el teclado (imePadding).
 */
@Composable
fun LoginContent(
    state: LoginUiState,
    onNumControlChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onGuest: () -> Unit,
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit = {},
    onBiometric: (() -> Unit)? = null,
) {
    SystemBarsAppearance(darkBackground = true)
    val focus = LocalFocusManager.current
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // Encabezado (H1)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MapitaTheme.colors.brandDeep, RoundedCornerShape(bottomStart = Spacing.xl, bottomEnd = Spacing.xl))
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                MapitaLogo(variant = MapitaLogoVariant.Wordmark, maxWidth = Sizing.IllustrationSize + Spacing.xxxl)
                Text(
                    stringResource(R.string.login_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MapitaTheme.colors.onBrand,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.onBrand.copy(alpha = 0.85f))
            }
        }
        MapitaOfflineBanner(visible = !LocalEnLinea.current)

        Column(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .widthIn(max = Sizing.ContentMaxWidth)
                .padding(horizontal = Spacing.xl, vertical = Spacing.xl)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (state.errorGeneral != null) {
                ErrorBox(stringResource(state.errorGeneral))
            }
            MapitaTextField(
                value = state.numControl,
                onValueChange = onNumControlChange,
                label = stringResource(R.string.login_control),
                leadingIcon = Icons.Outlined.Badge,
                supportingText = stringResource(R.string.login_control_help),
                errorMessage = state.errorControl?.let { stringResource(it) },
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
                enabled = !state.cargando,
            )
            MapitaTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = stringResource(R.string.login_password),
                leadingIcon = Icons.Outlined.Lock,
                isPassword = true,
                errorMessage = state.errorPassword?.let { stringResource(it) },
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); onSubmit() }),
                enabled = !state.cargando,
            )
            MapitaTextButton(
                text = stringResource(R.string.login_forgot),
                onClick = onForgotPassword,
                enabled = !state.cargando,
                modifier = Modifier.align(Alignment.End),
            )
            MapitaButton(
                text = stringResource(R.string.login_submit),
                onClick = { focus.clearFocus(); onSubmit() },
                enabled = state.puedeEnviar || state.cargando,
                loading = state.cargando,
            )
            if (onBiometric != null && state.cuentaBiometrica != null) {
                MapitaButton(
                    text = stringResource(R.string.bio_login),
                    onClick = onBiometric,
                    style = MapitaButtonStyle.Secondary,
                    leadingIcon = Icons.Outlined.Fingerprint,
                    enabled = !state.cargando,
                )
                Text(
                    stringResource(R.string.bio_login_as, state.cuentaBiometrica),
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            MapitaTextButton(
                text = stringResource(R.string.login_register),
                onClick = onRegister,
                enabled = !state.cargando,
                leadingIcon = Icons.Outlined.PersonAdd,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                HorizontalDivider(Modifier.weight(1f))
                Text(stringResource(R.string.login_or), style = MaterialTheme.typography.labelLarge, color = MapitaTheme.colors.textSecondary)
                HorizontalDivider(Modifier.weight(1f))
            }
            MapitaButton(
                text = stringResource(R.string.login_guest),
                onClick = onGuest,
                style = MapitaButtonStyle.Outlined,
                leadingIcon = Icons.Outlined.TravelExplore,
                enabled = !state.cargando,
            )
            Text(
                stringResource(R.string.login_guest_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MapitaTheme.colors.textSecondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            Spacer(Modifier.height(Spacing.lg))
        }
    }
}

@Composable
private fun ErrorBox(message: String) {
    Surface(
        color = MapitaTheme.colors.dangerContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Assertive },
    ) {
        Row(Modifier.padding(Spacing.md), horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MapitaTheme.colors.danger)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
        }
    }
}

@Preview(widthDp = 412, heightDp = 917)
@Composable
private fun LoginPreview() {
    MapitaTheme {
        LoginContent(
            state = LoginUiState(numControl = "2015", errorControl = R.string.login_err_control_format, errorGeneral = R.string.login_err_credentials),
            onNumControlChange = {}, onPasswordChange = {}, onSubmit = {}, onGuest = {}, onForgotPassword = {},
        )
    }
}

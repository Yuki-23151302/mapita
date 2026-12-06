package mx.edu.ita.mapita.feature.auth.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import mx.edu.ita.mapita.core.ui.Nombres
import mx.edu.ita.mapita.data.repository.SettingsRepository
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.LoginResult
import mx.edu.ita.mapita.data.repository.SessionRepository

data class LoginUiState(
    val numControl: String = "",
    val password: String = "",
    @param:StringRes val errorControl: Int? = null,
    @param:StringRes val errorPassword: Int? = null,
    @param:StringRes val errorGeneral: Int? = null,
    val cargando: Boolean = false,
    /** Cuenta que activó el inicio biométrico en este teléfono (nombre para mostrar). */
    val cuentaBiometrica: String? = null,
) {
    /** El botón se habilita en cuanto hay algo que validar. */
    val puedeEnviar: Boolean get() = numControl.isNotBlank() && password.isNotEmpty() && !cargando
}

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()
    private var usuarioBiometrico: String? = null

    init {
        settingsRepository?.let { repo ->
            viewModelScope.launch {
                usuarioBiometrico = repo.preferencias.first().usuarioBiometrico
                val usuario = usuarioBiometrico?.let { authRepository.observarUsuario(it).first() }
                _state.update { it.copy(cuentaBiometrica = usuario?.takeIf { u -> u.activo }?.let { u -> "${Nombres.corto(u.nombre)} · ${u.numControl}" }) }
            }
        }
    }

    /** Huella o rostro confirmados por BiometricPrompt: abre la sesión guardada. */
    fun entrarConBiometria() = viewModelScope.launch {
        val id = usuarioBiometrico
        val usuario = id?.let { authRepository.observarUsuario(it).first() }
        if (usuario == null || !usuario.activo) {
            settingsRepository?.biometria(null)
            _state.update { it.copy(cuentaBiometrica = null, errorGeneral = R.string.bio_err_account) }
        } else sessionRepository.iniciarSesion(usuario.id)
    }

    fun errorBiometria() = _state.update { it.copy(errorGeneral = R.string.state_error_generic) }

    fun onNumControlChange(value: String) = _state.update {
        it.copy(numControl = value.filter(Char::isDigit).take(LONGITUD_CONTROL), errorControl = null, errorGeneral = null)
    }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, errorPassword = null, errorGeneral = null) }

    fun iniciarSesion() {
        val actual = _state.value
        if (actual.cargando) return
        val errorControl = when {
            actual.numControl.isBlank() -> R.string.login_err_control_empty
            actual.numControl.length != LONGITUD_CONTROL -> R.string.login_err_control_format
            else -> null
        }
        val errorPassword = if (actual.password.isEmpty()) R.string.login_err_password_empty else null
        if (errorControl != null || errorPassword != null) {
            _state.update { it.copy(errorControl = errorControl, errorPassword = errorPassword) }
            return
        }
        _state.update { it.copy(cargando = true, errorGeneral = null) }
        viewModelScope.launch {
            when (val r = authRepository.iniciarSesion(actual.numControl, actual.password)) {
                // La sesión guardada dispara el cambio a la app principal (AppViewModel).
                is LoginResult.Exito -> sessionRepository.iniciarSesion(r.usuario.id)
                LoginResult.CredencialesInvalidas -> falla(R.string.login_err_credentials)
                LoginResult.CuentaDesactivada -> falla(R.string.login_err_disabled)
                LoginResult.SinConexion -> falla(R.string.login_err_offline)
            }
        }
    }

    fun entrarComoInvitado() = viewModelScope.launch { sessionRepository.entrarComoInvitado() }

    private fun falla(@StringRes mensaje: Int) =
        _state.update { it.copy(cargando = false, errorGeneral = mensaje, password = "") }

    private companion object {
        const val LONGITUD_CONTROL = 8
    }
}

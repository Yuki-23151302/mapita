package mx.edu.ita.mapita.feature.auth.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
) {
    /** El botón se habilita en cuanto hay algo que validar. */
    val puedeEnviar: Boolean get() = numControl.isNotBlank() && password.isNotEmpty() && !cargando
}

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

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

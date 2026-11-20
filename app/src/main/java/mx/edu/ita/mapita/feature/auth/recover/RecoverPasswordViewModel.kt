package mx.edu.ita.mapita.feature.auth.recover

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.RecuperacionResult

const val DOMINIO_INSTITUCIONAL = "@aguascalientes.tecnm.mx"

/** Valida el correo institucional; devuelve el recurso del error o null. */
@StringRes
fun validarCorreoInstitucional(correo: String): Int? {
    val c = correo.trim().lowercase()
    return when {
        c.isEmpty() -> R.string.rec_err_empty
        !c.endsWith(DOMINIO_INSTITUCIONAL) || c.length <= DOMINIO_INSTITUCIONAL.length -> R.string.rec_err_domain
        else -> null
    }
}

// ───────────────────────────── Solicitud ─────────────────────────────

data class RecoverUiState(
    val correo: String = "",
    @param:StringRes val error: Int? = null,
    val cargando: Boolean = false,
    /** Correo al que se envió el enlace; dispara la navegación a la confirmación. */
    val enviadoA: String? = null,
)

class RecoverPasswordViewModel(private val authRepository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RecoverUiState())
    val state: StateFlow<RecoverUiState> = _state.asStateFlow()

    fun onCorreoChange(value: String) = _state.update { it.copy(correo = value.trim(), error = null) }

    fun enviar() {
        val correo = _state.value.correo
        validarCorreoInstitucional(correo)?.let { e -> _state.update { it.copy(error = e) }; return }
        _state.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val error = when (authRepository.enviarEnlaceRecuperacion(correo)) {
                RecuperacionResult.Enviado -> null
                RecuperacionResult.CorreoNoRegistrado -> R.string.rec_err_unknown
                RecuperacionResult.SinConexion -> R.string.rec_err_offline
            }
            _state.update { it.copy(cargando = false, error = error, enviadoA = if (error == null) correo else null) }
        }
    }

    fun navegacionAtendida() = _state.update { it.copy(enviadoA = null) }
}

// ───────────────────────────── Confirmación ─────────────────────────────

data class RecoverConfirmationUiState(
    val segundosParaReenviar: Int = ESPERA_REENVIO_S,
    val reenviando: Boolean = false,
    val reenviado: Boolean = false,
    @param:StringRes val error: Int? = null,
) {
    val puedeReenviar: Boolean get() = segundosParaReenviar == 0 && !reenviando
}

private const val ESPERA_REENVIO_S = 60

class RecoverConfirmationViewModel(
    private val authRepository: AuthRepository,
    private val correo: String,
) : ViewModel() {
    private val _state = MutableStateFlow(RecoverConfirmationUiState())
    val state: StateFlow<RecoverConfirmationUiState> = _state.asStateFlow()
    private var contador: Job? = null

    init { iniciarContador() }

    fun reenviar() {
        if (!_state.value.puedeReenviar) return
        _state.update { it.copy(reenviando = true, error = null, reenviado = false) }
        viewModelScope.launch {
            val r = authRepository.enviarEnlaceRecuperacion(correo)
            _state.update {
                it.copy(
                    reenviando = false,
                    reenviado = r == RecuperacionResult.Enviado,
                    error = if (r == RecuperacionResult.SinConexion) R.string.rec_err_offline else null,
                )
            }
            if (r == RecuperacionResult.Enviado) iniciarContador()
        }
    }

    fun avisoReenvioMostrado() = _state.update { it.copy(reenviado = false) }

    private fun iniciarContador() {
        contador?.cancel()
        _state.update { it.copy(segundosParaReenviar = ESPERA_REENVIO_S) }
        contador = viewModelScope.launch {
            while (_state.value.segundosParaReenviar > 0) {
                delay(1_000)
                _state.update { it.copy(segundosParaReenviar = it.segundosParaReenviar - 1) }
            }
        }
    }
}

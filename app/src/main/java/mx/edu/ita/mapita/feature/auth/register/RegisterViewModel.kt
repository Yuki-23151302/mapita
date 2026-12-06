package mx.edu.ita.mapita.feature.auth.register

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
import mx.edu.ita.mapita.data.repository.NuevaCuenta
import mx.edu.ita.mapita.data.repository.RegistroResult
import mx.edu.ita.mapita.data.repository.SessionRepository

/** Campos del formulario «Crear cuenta». */
enum class CampoRegistro { CONTROL, NOMBRE, CORREO, PASSWORD, CONFIRMAR, TERMINOS }

data class RegisterUiState(
    val numControl: String = "",
    val nombre: String = "",
    val correo: String = "",
    val carrera: String = "",
    val password: String = "",
    val confirmar: String = "",
    val aceptaTerminos: Boolean = false,
    val errores: Map<CampoRegistro, Int> = emptyMap(),
    @param:StringRes val errorGeneral: Int? = null,
    val cargando: Boolean = false,
)

/** Reglas de validación del registro (también usadas por las pruebas unitarias). */
object ValidacionRegistro {
    const val DOMINIO = "@aguascalientes.tecnm.mx"
    const val MIN_PASSWORD = 8

    fun validar(s: RegisterUiState): Map<CampoRegistro, Int> = buildMap {
        when {
            s.numControl.isBlank() -> put(CampoRegistro.CONTROL, R.string.login_err_control_empty)
            !Regex("\\d{8}").matches(s.numControl) -> put(CampoRegistro.CONTROL, R.string.login_err_control_format)
        }
        if (s.nombre.trim().split(' ').count { it.isNotBlank() } < 2) put(CampoRegistro.NOMBRE, R.string.reg_err_name)
        when {
            s.correo.isBlank() -> put(CampoRegistro.CORREO, R.string.rec_err_empty)
            !s.correo.trim().lowercase().endsWith(DOMINIO) || s.correo.trim().length <= DOMINIO.length -> put(CampoRegistro.CORREO, R.string.rec_err_domain)
        }
        val p = s.password
        if (p.length < MIN_PASSWORD || p.none(Char::isDigit) || p.none(Char::isLetter)) put(CampoRegistro.PASSWORD, R.string.reg_err_password)
        if (s.confirmar != p) put(CampoRegistro.CONFIRMAR, R.string.reg_err_confirm)
        if (!s.aceptaTerminos) put(CampoRegistro.TERMINOS, R.string.reg_err_terms)
    }
}

class RegisterViewModel(
    private val auth: AuthRepository,
    private val session: SessionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    private fun upd(campo: CampoRegistro?, f: (RegisterUiState) -> RegisterUiState) =
        _state.update { f(it).copy(errores = it.errores - setOfNotNull(campo), errorGeneral = null) }

    fun onControl(v: String) = upd(CampoRegistro.CONTROL) { it.copy(numControl = v.filter(Char::isDigit).take(8)) }
    fun onNombre(v: String) = upd(CampoRegistro.NOMBRE) { it.copy(nombre = v.take(80)) }
    fun onCorreo(v: String) = upd(CampoRegistro.CORREO) { it.copy(correo = v.trim().take(80)) }
    fun onCarrera(v: String) = upd(null) { it.copy(carrera = v.take(80)) }
    fun onPassword(v: String) = upd(CampoRegistro.PASSWORD) { it.copy(password = v) }
    fun onConfirmar(v: String) = upd(CampoRegistro.CONFIRMAR) { it.copy(confirmar = v) }
    fun onTerminos(v: Boolean) = upd(CampoRegistro.TERMINOS) { it.copy(aceptaTerminos = v) }

    fun registrar() {
        val s = _state.value
        if (s.cargando) return
        val errores = ValidacionRegistro.validar(s)
        if (errores.isNotEmpty()) { _state.update { it.copy(errores = errores) }; return }
        _state.update { it.copy(cargando = true) }
        viewModelScope.launch {
            when (val r = auth.registrar(NuevaCuenta(s.numControl, s.nombre, s.correo, s.carrera, s.password))) {
                // Al guardar la sesión, AppViewModel abre la app principal.
                is RegistroResult.Exito -> session.iniciarSesion(r.usuario.id)
                RegistroResult.ControlRegistrado -> _state.update {
                    it.copy(cargando = false, errores = mapOf(CampoRegistro.CONTROL to R.string.reg_err_control_taken))
                }
                RegistroResult.CorreoRegistrado -> _state.update {
                    it.copy(cargando = false, errores = mapOf(CampoRegistro.CORREO to R.string.reg_err_email_taken))
                }
            }
        }
    }
}

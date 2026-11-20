package mx.edu.ita.mapita

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.notifications.DestinoAviso
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.SessionRepository

/** Sesión activa: `usuario == null` significa modo invitado. */
data class SesionActiva(val usuario: Usuario?) {
    val rol: Rol get() = usuario?.rol ?: Rol.INVITADO
}

/** Qué parte de la app mostrar (punto de bifurcación por rol, Figura 12). */
sealed interface AppUiState {
    data object Cargando : AppUiState
    data class Acceso(val mostrarOnboarding: Boolean) : AppUiState
    data class Principal(val sesion: SesionActiva) : AppUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(
    private val sessionRepository: SessionRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = sessionRepository.sesion
        .flatMapLatest { guardada ->
            when {
                guardada.usuarioId != null -> authRepository.observarUsuario(guardada.usuarioId).map { usuario ->
                    // Si el administrador desactivó la cuenta, la sesión se cierra (CP-13).
                    if (usuario == null || !usuario.activo) AppUiState.Acceso(mostrarOnboarding = false)
                    else AppUiState.Principal(SesionActiva(usuario))
                }
                guardada.invitado -> flowOf(AppUiState.Principal(SesionActiva(usuario = null)))
                else -> flowOf(AppUiState.Acceso(mostrarOnboarding = !guardada.onboardingVisto))
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState.Cargando)

    private val _destino = MutableStateFlow<DestinoAviso?>(null)
    /** Pantalla a abrir porque el usuario tocó una notificación. */
    val destino: StateFlow<DestinoAviso?> = _destino.asStateFlow()

    fun abrirDesdeNotificacion(d: DestinoAviso?) { if (d != null) _destino.value = d }
    fun destinoAtendido() { _destino.value = null }

    fun terminarOnboarding() = viewModelScope.launch { sessionRepository.marcarOnboardingVisto() }

    /** Cierra sesión (o sale del modo invitado) y regresa a «Iniciar Sesión». */
    fun cerrarSesion() = viewModelScope.launch { sessionRepository.cerrarSesion() }
}

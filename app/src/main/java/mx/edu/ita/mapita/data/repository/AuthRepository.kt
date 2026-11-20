package mx.edu.ita.mapita.data.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.core.security.PasswordHasher
import mx.edu.ita.mapita.data.local.dao.UsuarioDao
import mx.edu.ita.mapita.data.local.toModel

/** Resultado de un intento de inicio de sesión. */
sealed interface LoginResult {
    data class Exito(val usuario: Usuario) : LoginResult
    data object CredencialesInvalidas : LoginResult
    data object CuentaDesactivada : LoginResult
    data object SinConexion : LoginResult
}

/** Resultado de solicitar el enlace de recuperación. */
sealed interface RecuperacionResult {
    data object Enviado : RecuperacionResult
    data object CorreoNoRegistrado : RecuperacionResult
    data object SinConexion : RecuperacionResult
}

/**
 * Contrato de autenticación (RF-01). La implementación local valida contra
 * Room; la de Firebase Authentication la sustituirá sin tocar ViewModels.
 */
interface AuthRepository {
    suspend fun iniciarSesion(numControl: String, password: String): LoginResult
    suspend fun enviarEnlaceRecuperacion(correo: String): RecuperacionResult
    fun observarUsuario(id: String): Flow<Usuario?>
}

class LocalAuthRepository(
    private val usuarioDao: UsuarioDao,
    private val esperarDatos: suspend () -> Unit,
    private val hayConexion: () -> Boolean,
) : AuthRepository {

    override suspend fun iniciarSesion(numControl: String, password: String): LoginResult {
        delay(LATENCIA_SIMULADA_MS)
        esperarDatos()
        val usuario = usuarioDao.porNumControl(numControl.trim()) ?: return LoginResult.CredencialesInvalidas
        if (!PasswordHasher.verificar(password, usuario.salt, usuario.passwordHash)) return LoginResult.CredencialesInvalidas
        if (!usuario.activo) return LoginResult.CuentaDesactivada
        return LoginResult.Exito(usuario.toModel())
    }

    override suspend fun enviarEnlaceRecuperacion(correo: String): RecuperacionResult {
        delay(LATENCIA_SIMULADA_MS)
        esperarDatos()
        // El envío de correo requiere red, aun en el modo local.
        if (!hayConexion()) return RecuperacionResult.SinConexion
        return if (usuarioDao.porCorreo(correo.trim()) != null) RecuperacionResult.Enviado
        else RecuperacionResult.CorreoNoRegistrado
    }

    override fun observarUsuario(id: String): Flow<Usuario?> = usuarioDao.observar(id).map { it?.toModel() }

    private companion object {
        const val LATENCIA_SIMULADA_MS = 700L
    }
}

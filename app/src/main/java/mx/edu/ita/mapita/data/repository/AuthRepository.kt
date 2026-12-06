package mx.edu.ita.mapita.data.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.core.security.PasswordHasher
import mx.edu.ita.mapita.data.local.dao.UsuarioDao
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity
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

/** Resultado de crear una cuenta nueva (pantalla «Crear cuenta»). */
sealed interface RegistroResult {
    data class Exito(val usuario: Usuario) : RegistroResult
    data object ControlRegistrado : RegistroResult
    data object CorreoRegistrado : RegistroResult
}

/** Datos del formulario de registro (alumnos). */
data class NuevaCuenta(
    val numControl: String,
    val nombre: String,
    val correo: String,
    val carrera: String,
    val password: String,
)

/**
 * Cuenta en la nube (Firebase Authentication con correo y contraseña). La implementación
 * real es `FirebaseSesion`; en pruebas unitarias no se usa.
 */
interface CuentaNube {
    suspend fun entrar(correo: String, password: String): Boolean
    suspend fun verificar(correo: String, password: String): Boolean
    suspend fun restablecer(correo: String): Boolean
}

/**
 * Contrato de autenticación (RF-01). La implementación local valida contra
 * Room; la de Firebase Authentication la sustituirá sin tocar ViewModels.
 */
interface AuthRepository {
    suspend fun iniciarSesion(numControl: String, password: String): LoginResult
    suspend fun enviarEnlaceRecuperacion(correo: String): RecuperacionResult
    fun observarUsuario(id: String): Flow<Usuario?>
    suspend fun registrar(cuenta: NuevaCuenta): RegistroResult
}

class LocalAuthRepository(
    private val usuarioDao: UsuarioDao,
    private val esperarDatos: suspend () -> Unit,
    private val hayConexion: () -> Boolean,
    private val nube: CuentaNube? = null,
) : AuthRepository {

    override suspend fun iniciarSesion(numControl: String, password: String): LoginResult {
        delay(LATENCIA_SIMULADA_MS)
        esperarDatos()
        val usuario = usuarioDao.porNumControl(numControl.trim()) ?: return LoginResult.CredencialesInvalidas
        if (!PasswordHasher.verificar(password, usuario.salt, usuario.passwordHash)) {
            // ¿La cambió con «¿Olvidaste tu contraseña?»? Firebase tiene la nueva: se acepta y se guarda su hash.
            if (!hayConexion() || nube?.verificar(usuario.correo, password) != true) return LoginResult.CredencialesInvalidas
            val sal = PasswordHasher.nuevaSal()
            usuarioDao.cambiarPassword(usuario.id, PasswordHasher.hash(password, sal), sal)
        }
        if (!usuario.activo) return LoginResult.CuentaDesactivada
        // Sesión también en Firebase Auth (reglas de Firestore). Sin red se continúa en modo local.
        if (hayConexion()) nube?.entrar(usuario.correo, password)
        return LoginResult.Exito(usuario.toModel())
    }

    override suspend fun enviarEnlaceRecuperacion(correo: String): RecuperacionResult {
        delay(LATENCIA_SIMULADA_MS)
        esperarDatos()
        // El envío de correo requiere red, aun en el modo local.
        if (!hayConexion()) return RecuperacionResult.SinConexion
        if (usuarioDao.porCorreo(correo.trim()) == null) return RecuperacionResult.CorreoNoRegistrado
        // Firebase Auth envía el enlace real (la cuenta existe en Firebase desde su primer inicio de sesión).
        nube?.restablecer(correo)
        return RecuperacionResult.Enviado
    }

    override fun observarUsuario(id: String): Flow<Usuario?> = usuarioDao.observar(id).map { it?.toModel() }

    /** Alta de alumno: la contraseña se guarda solo como hash con sal (PasswordHasher). */
    override suspend fun registrar(cuenta: NuevaCuenta): RegistroResult {
        delay(LATENCIA_SIMULADA_MS)
        esperarDatos()
        if (usuarioDao.porNumControl(cuenta.numControl.trim()) != null) return RegistroResult.ControlRegistrado
        if (usuarioDao.porCorreo(cuenta.correo.trim()) != null) return RegistroResult.CorreoRegistrado
        val sal = PasswordHasher.nuevaSal()
        val entidad = UsuarioEntity(
            id = "u-reg-" + cuenta.numControl.trim(),
            numControl = cuenta.numControl.trim(),
            nombre = cuenta.nombre.trim().replace(Regex(" +"), " "),
            correo = cuenta.correo.trim().lowercase(),
            rol = Rol.ALUMNO,
            activo = true,
            carrera = cuenta.carrera.trim().ifEmpty { null },
            passwordHash = PasswordHasher.hash(cuenta.password, sal),
            salt = sal,
        )
        usuarioDao.guardar(entidad)
        if (hayConexion()) nube?.entrar(entidad.correo, cuenta.password)
        return RegistroResult.Exito(entidad.toModel())
    }

    private companion object {
        const val LATENCIA_SIMULADA_MS = 700L
    }
}

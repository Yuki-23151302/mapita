package mx.edu.ita.mapita.data.remote

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import mx.edu.ita.mapita.data.repository.CuentaNube
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Firebase Authentication de mapITA.
 *
 * - **Correo y contraseña**: al iniciar sesión con número de control, la cuenta se abre también
 *   en Firebase con el correo institucional (si aún no existe en Firebase, se crea). Así las
 *   reglas de Firestore saben quién escribe (`request.auth.token.email`) y funciona
 *   «¿Olvidaste tu contraseña?» con un correo real de Firebase.
 * - **Anónimo**: invitados (y cualquier operación sin sesión) entran como usuario anónimo para
 *   poder leer la cartelera.
 *
 * El modo local sigue funcionando sin internet: si Firebase no responde, la sesión local no se bloquea.
 */
object FirebaseSesion : CuentaNube {
    private val espera = 8.seconds
    /** Varias escuchas arrancan a la vez: sin esto, cada una crearía su propio usuario anónimo. */
    private val candado = Mutex()

    val disponible: Boolean get() = runCatching { FirebaseApp.getInstance() }.isSuccess
    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    /** uid de la sesión de Firebase (null sin sesión o sin Firebase). */
    val uid: String? get() = if (disponible) auth.currentUser?.uid else null

    /** Entra con correo/contraseña; si la cuenta no existe en Firebase, la crea. */
    override suspend fun entrar(correo: String, password: String): Boolean = disponible && runCatching {
        val correoNorm = correo.trim().lowercase()
        if (auth.currentUser?.email == correoNorm) return@runCatching true
        withTimeoutOrNull(espera) {
            try {
                auth.signInWithEmailAndPassword(correoNorm, password).await()
            } catch (_: FirebaseAuthInvalidUserException) {
                auth.createUserWithEmailAndPassword(correoNorm, password).await()
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                // Con la protección contra enumeración de correos, «no existe» llega como credencial inválida.
                auth.createUserWithEmailAndPassword(correoNorm, password).await()
            }
            true
        } ?: false
    }.getOrDefault(false)

    /** true si Firebase acepta esa contraseña (p. ej. después de restablecerla por correo). */
    override suspend fun verificar(correo: String, password: String): Boolean = disponible && runCatching {
        withTimeoutOrNull(espera) { auth.signInWithEmailAndPassword(correo.trim().lowercase(), password).await(); true } ?: false
    }.getOrDefault(false)

    /** Envía el correo de Firebase para restablecer la contraseña. */
    override suspend fun restablecer(correo: String): Boolean = disponible && runCatching {
        withTimeoutOrNull(espera) { auth.sendPasswordResetEmail(correo.trim().lowercase()).await(); true } ?: false
    }.getOrDefault(false)

    /** Garantiza una sesión (anónima si nadie ha entrado) antes de usar Firestore. */
    suspend fun asegurar() {
        if (!disponible || auth.currentUser != null) return
        candado.withLock {
            if (auth.currentUser != null) return
            runCatching { withTimeoutOrNull(espera) { auth.signInAnonymously().await() } }
        }
    }

    fun salir() {
        if (disponible) runCatching { auth.signOut() }
    }
}

package mx.edu.ita.mapita.core.security

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Hash de contraseñas para el modo local de demostración (sin servidor).
 * Con Firebase Authentication las credenciales nunca se guardan en el
 * dispositivo y esta clase deja de usarse.
 */
object PasswordHasher {

    fun nuevaSal(): String = ByteArray(16).also(SecureRandom()::nextBytes).toHex()

    fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray(Charsets.UTF_8))
        return digest.digest(password.toByteArray(Charsets.UTF_8)).toHex()
    }

    /** Comparación en tiempo constante. */
    fun verificar(password: String, salt: String, esperado: String): Boolean =
        MessageDigest.isEqual(hash(password, salt).toByteArray(), esperado.toByteArray())

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}

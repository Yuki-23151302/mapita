package mx.edu.ita.mapita.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Inicio de sesión con datos biométricos (huella o rostro) mediante BiometricPrompt.
 *
 * La huella nunca sale del teléfono: Android solo informa si la verificación fue
 * correcta. mapITA guarda qué cuenta activó la biometría (DataStore) y, al
 * confirmarse la identidad, abre esa sesión sin pedir la contraseña.
 */
object Biometria {
    private const val AUTENTICADORES = BIOMETRIC_STRONG or BIOMETRIC_WEAK

    enum class Disponibilidad { LISTA, SIN_HUELLAS, NO_SOPORTADA }

    fun disponibilidad(context: Context): Disponibilidad =
        when (BiometricManager.from(context).canAuthenticate(AUTENTICADORES)) {
            BiometricManager.BIOMETRIC_SUCCESS -> Disponibilidad.LISTA
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> Disponibilidad.SIN_HUELLAS
            else -> Disponibilidad.NO_SOPORTADA
        }

    /**
     * Muestra el diálogo del sistema. [onError] recibe el mensaje del sistema salvo
     * cuando el usuario cancela (botón «Usar contraseña» o atrás).
     */
    fun autenticar(
        activity: FragmentActivity,
        titulo: String,
        subtitulo: String,
        cancelar: String,
        onExito: () -> Unit,
        onError: (String) -> Unit = {},
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onExito()
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val cancelado = errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_CANCELED
                    if (!cancelado) onError(errString.toString())
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(titulo)
                .setSubtitle(subtitulo)
                .setNegativeButtonText(cancelar)
                .setAllowedAuthenticators(AUTENTICADORES)
                .build(),
        )
    }
}

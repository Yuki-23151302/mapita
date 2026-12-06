package mx.edu.ita.mapita.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionStore: DataStore<Preferences> by preferencesDataStore(name = "sesion")

/** Estado persistido de la sesión (sobrevive al cierre de la app). */
data class SesionGuardada(
    val onboardingVisto: Boolean,
    val usuarioId: String?,
    val invitado: Boolean,
)

/** Guarda quién inició sesión y si ya vio la presentación inicial. */
class SessionRepository(
    private val context: Context,
    /** Cierra también la sesión de Firebase Auth. */
    private val alSalir: () -> Unit = {},
) {

    val sesion: Flow<SesionGuardada> = context.sessionStore.data.map { p ->
        SesionGuardada(
            onboardingVisto = p[ONBOARDING] ?: false,
            usuarioId = p[USUARIO_ID],
            invitado = p[INVITADO] ?: false,
        )
    }

    suspend fun marcarOnboardingVisto() = context.sessionStore.edit { it[ONBOARDING] = true }

    suspend fun iniciarSesion(usuarioId: String) = context.sessionStore.edit {
        it[USUARIO_ID] = usuarioId
        it[INVITADO] = false
    }

    suspend fun entrarComoInvitado() = context.sessionStore.edit {
        alSalir()
        it.remove(USUARIO_ID)
        it[INVITADO] = true
    }

    suspend fun cerrarSesion() = context.sessionStore.edit {
        alSalir()
        it.remove(USUARIO_ID)
        it[INVITADO] = false
    }

    private companion object {
        val ONBOARDING = booleanPreferencesKey("onboarding_visto")
        val USUARIO_ID = stringPreferencesKey("usuario_id")
        val INVITADO = booleanPreferencesKey("invitado")
    }
}

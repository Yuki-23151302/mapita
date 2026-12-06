package mx.edu.ita.mapita.data.repository

import android.content.Context
import androidx.annotation.StringRes
import mx.edu.ita.mapita.R
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Tipos de aviso que el usuario puede activar o desactivar (Figura A.16). */
enum class TipoAviso(@param:StringRes val titulo: Int, @param:StringRes val detalle: Int) {
    REPORTES(R.string.aviso_reportes, R.string.aviso_reportes_desc),
    EVENTOS(R.string.aviso_eventos, R.string.aviso_eventos_desc),
    HORARIO(R.string.aviso_horario, R.string.aviso_horario_desc),
    CLASES(R.string.aviso_clases, R.string.aviso_clases_desc),
    RECORDATORIOS(R.string.aviso_recordatorios, R.string.aviso_recordatorios_desc),
}

/** Apariencia elegida en Ajustes › Tema. */
enum class TemaApp(@param:StringRes val etiqueta: Int) {
    SISTEMA(R.string.theme_system), CLARO(R.string.theme_light), OSCURO(R.string.theme_dark),
}

/** Preferencias de la aplicación (RF-14). */
data class Preferencias(
    val mostrarPuntosInteres: Boolean = true,
    val sugerirRuta: Boolean = true,
    val avisos: Map<TipoAviso, Boolean> = TipoAviso.entries.associateWith { true },
    val tema: TemaApp = TemaApp.SISTEMA,
    /** Usuario que puede entrar con huella o rostro (null = desactivado). */
    val usuarioBiometrico: String? = null,
    /** Minutos antes de cada clase para el recordatorio (5, 10 o 15). */
    val minutosRecordatorio: Int = MINUTOS_RECORDATORIO_DEFECTO,
) {
    companion object {
        const val MINUTOS_RECORDATORIO_DEFECTO = 10
        val OPCIONES_MINUTOS = listOf(5, 10, 15)
    }

    fun avisoActivo(tipo: TipoAviso) = avisos[tipo] ?: true
}

class SettingsRepository(private val context: Context) {

    val preferencias: Flow<Preferencias> = context.settingsStore.data.map { p ->
        Preferencias(
            mostrarPuntosInteres = p[POIS] ?: true,
            sugerirRuta = p[SUGERIR_RUTA] ?: true,
            avisos = TipoAviso.entries.associateWith { p[claveAviso(it)] ?: true },
            tema = p[TEMA]?.let { t -> TemaApp.entries.firstOrNull { it.name == t } } ?: TemaApp.SISTEMA,
            usuarioBiometrico = p[USUARIO_BIOMETRICO],
            minutosRecordatorio = p[MINUTOS_RECORDATORIO]?.takeIf { it in Preferencias.OPCIONES_MINUTOS }
                ?: Preferencias.MINUTOS_RECORDATORIO_DEFECTO,
        )
    }

    suspend fun mostrarPuntosInteres(valor: Boolean) = context.settingsStore.edit { it[POIS] = valor }
    suspend fun sugerirRuta(valor: Boolean) = context.settingsStore.edit { it[SUGERIR_RUTA] = valor }
    suspend fun aviso(tipo: TipoAviso, valor: Boolean) = context.settingsStore.edit { it[claveAviso(tipo)] = valor }

    suspend fun minutosRecordatorio(valor: Int) = context.settingsStore.edit {
        it[MINUTOS_RECORDATORIO] = valor.takeIf { v -> v in Preferencias.OPCIONES_MINUTOS } ?: Preferencias.MINUTOS_RECORDATORIO_DEFECTO
    }

    suspend fun tema(valor: TemaApp) = context.settingsStore.edit { it[TEMA] = valor.name }

    /** Activa (con el id del usuario) o desactiva (null) el inicio de sesión biométrico. */
    suspend fun biometria(usuarioId: String?) = context.settingsStore.edit {
        if (usuarioId == null) it.remove(USUARIO_BIOMETRICO) else it[USUARIO_BIOMETRICO] = usuarioId
    }

    private companion object {
        val TEMA = stringPreferencesKey("tema")
        val MINUTOS_RECORDATORIO = intPreferencesKey("minutos_recordatorio")
        val USUARIO_BIOMETRICO = stringPreferencesKey("usuario_biometrico")
        val POIS = booleanPreferencesKey("mapa_puntos_interes")
        val SUGERIR_RUTA = booleanPreferencesKey("mapa_sugerir_ruta")
        fun claveAviso(t: TipoAviso) = booleanPreferencesKey("aviso_${t.name.lowercase()}")
    }
}

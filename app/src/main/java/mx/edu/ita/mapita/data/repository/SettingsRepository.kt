package mx.edu.ita.mapita.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "preferencias")

/** Tipos de aviso que el usuario puede activar o desactivar (Figura A.16). */
enum class TipoAviso(val titulo: String, val detalle: String) {
    REPORTES("Reportes e informes", "Cuando cambia el estado de un reporte tuyo"),
    EVENTOS("Eventos", "Nuevos talleres, conferencias y actividades"),
    HORARIO("Cambios de horario y salón", "Avisos de cambio de salón con la ruta al nuevo"),
    CLASES("Estado de clases", "Cuando tu maestro inicia o termina una clase"),
}

/** Preferencias de la aplicación (RF-14). */
data class Preferencias(
    val mostrarPuntosInteres: Boolean = true,
    val sugerirRuta: Boolean = true,
    val avisos: Map<TipoAviso, Boolean> = TipoAviso.entries.associateWith { true },
) {
    fun avisoActivo(tipo: TipoAviso) = avisos[tipo] ?: true
}

class SettingsRepository(private val context: Context) {

    val preferencias: Flow<Preferencias> = context.settingsStore.data.map { p ->
        Preferencias(
            mostrarPuntosInteres = p[POIS] ?: true,
            sugerirRuta = p[SUGERIR_RUTA] ?: true,
            avisos = TipoAviso.entries.associateWith { p[claveAviso(it)] ?: true },
        )
    }

    suspend fun mostrarPuntosInteres(valor: Boolean) = context.settingsStore.edit { it[POIS] = valor }
    suspend fun sugerirRuta(valor: Boolean) = context.settingsStore.edit { it[SUGERIR_RUTA] = valor }
    suspend fun aviso(tipo: TipoAviso, valor: Boolean) = context.settingsStore.edit { it[claveAviso(tipo)] = valor }

    private companion object {
        val POIS = booleanPreferencesKey("mapa_puntos_interes")
        val SUGERIR_RUTA = booleanPreferencesKey("mapa_sugerir_ruta")
        fun claveAviso(t: TipoAviso) = booleanPreferencesKey("aviso_${t.name.lowercase()}")
    }
}

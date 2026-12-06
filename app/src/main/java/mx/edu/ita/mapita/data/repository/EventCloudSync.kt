package mx.edu.ita.mapita.data.repository

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.data.local.dao.EventoDao
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.remote.firestore.EventoDto
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection

/**
 * Cartelera de eventos en Cloud Firestore (`eventos/{id}`), con Room como copia local.
 *
 * - El administrador **registra, modifica y elimina** eventos: se guardan en Room al
 *   instante y se envían a Firestore en segundo plano ([publicar], [retirar]).
 * - Todos los perfiles **escuchan** la cartelera en tiempo real (`SincronizacionNube` → [aplicar])
 *   y la consultan al abrir Eventos ([sincronizar]): la nube es la fuente de verdad.
 * - La primera vez que un teléfono encuentra la colección vacía, publica los eventos
 *   de ejemplo para que la nube arranque con contenido.
 */
class EventCloudSync(
    context: Context,
    private val dao: EventoDao,
    private val remoto: FirestoreCollection<EventoDto>,
    private val scope: CoroutineScope,
    /** Evita romper la llave foránea con edificios que este teléfono no conoce. */
    private val existeEdificio: suspend (String) -> Boolean = { true },
) {
    private val prefs = context.getSharedPreferences("eventos_nube", Context.MODE_PRIVATE)

    fun publicar(evento: EventoEntity) {
        scope.launch { remoto.guardar(evento.id, EventoDto.de(evento)) }
    }

    fun retirar(id: String) {
        scope.launch { remoto.eliminar(id) }
    }

    /** Descarga la cartelera de la nube. Devuelve false si no hubo conexión con Firestore. */
    suspend fun sincronizar(): Boolean {
        val nube = remoto.listar() ?: return false
        aplicar(nube)
        return true
    }

    /**
     * Copia en Room la cartelera recibida de la nube (consulta o escucha en tiempo real).
     * Room conserva la última cartelera descargada para el modo sin conexión.
     */
    suspend fun aplicar(nube: List<EventoDto>) {
        if (nube.isEmpty() && !prefs.getBoolean(SINCRONIZADO, false)) {
            dao.lista().forEach { remoto.guardar(it.id, EventoDto.de(it)) }
        } else {
            val entidades = nube.mapNotNull { runCatching { it.aEntidad() }.getOrNull() }.filter { existeEdificio(it.edificioId) }
            dao.reemplazarTodos(entidades)
        }
        prefs.edit { putBoolean(SINCRONIZADO, true) }
    }

    private companion object {
        const val SINCRONIZADO = "sincronizado"
    }
}

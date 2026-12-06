package mx.edu.ita.mapita.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Evento
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.data.local.dao.CampusDao
import mx.edu.ita.mapita.data.local.dao.EventoDao
import mx.edu.ita.mapita.data.local.toModel
import java.time.LocalDateTime

/** Edificios y salones del campus (datos descriptivos; la geometría viene del GeoJSON). */
class CampusRepository(private val dao: CampusDao) {
    fun edificios(): Flow<List<Edificio>> = dao.observarEdificios().map { l -> l.map { it.toModel() } }
    fun edificio(id: String): Flow<Edificio?> = dao.observarEdificio(id).map { it?.toModel() }
    fun salon(id: String): Flow<Salon?> = dao.observarSalon(id).map { it?.toModel() }
    fun todosLosSalones(): Flow<List<Salon>> = dao.observarTodosLosSalones().map { l -> l.map { it.toModel() } }
    fun salonesDe(edificioId: String): Flow<List<Salon>> = dao.observarSalones(edificioId).map { l -> l.map { it.toModel() } }
}

/** Cartelera de eventos (RF-10). */
class EventRepository(private val dao: EventoDao, private val nube: EventCloudSync? = null) {
    /** Consulta la cartelera en Cloud Firestore; false si no hubo conexión. */
    suspend fun sincronizar(): Boolean = nube?.sincronizar() ?: false

    /** Eventos que no han terminado, del más próximo al más lejano. */
    fun proximos(): Flow<List<Evento>> = dao.proximos(LocalDateTime.now()).map { l -> l.map { it.toModel() } }
    fun evento(id: String): Flow<Evento?> = dao.observar(id).map { it?.toModel() }
}

package mx.edu.ita.mapita.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.AvisoCambioSalon
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.model.PuntoTendencia
import mx.edu.ita.mapita.core.model.ResumenMateria
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.model.TipoJustificante
import mx.edu.ita.mapita.data.local.dao.AcademicoDao
import mx.edu.ita.mapita.data.local.dao.UsuarioDao
import mx.edu.ita.mapita.data.local.entity.JustificanteEntity
import mx.edu.ita.mapita.data.local.toModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters
import java.util.UUID

/** Información académica del alumno (RF-06, RF-07, RF-08). Offline-first: lee de Room. */
class AcademicRepository(
    private val dao: AcademicoDao,
    private val usuarioDao: UsuarioDao,
) {
    fun clasesDeAlumno(alumnoId: String): Flow<List<Clase>> =
        dao.clasesDeAlumno(alumnoId).map { rows -> rows.map { it.toModel() } }

    fun resumenAsistencia(alumnoId: String): Flow<List<ResumenMateria>> =
        dao.resumenAsistencia(alumnoId).map { rows ->
            rows.map { ResumenMateria(it.materia, it.total, it.presentes, it.retardos, it.ausencias, it.justificadas) }
        }

    /** Porcentaje de asistencia por semana (lunes) de las últimas [semanas]. */
    fun tendenciaSemanal(alumnoId: String, semanas: Int = 4): Flow<List<PuntoTendencia>> =
        dao.asistenciasDeAlumno(alumnoId).map { registros ->
            val lunesActual = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            (semanas - 1 downTo 0).mapNotNull { atras ->
                val inicio = lunesActual.minusWeeks(atras.toLong())
                val semana = registros.filter { !it.fecha.isBefore(inicio) && it.fecha.isBefore(inicio.plusWeeks(1)) }
                if (semana.isEmpty()) null
                else PuntoTendencia(inicio, semana.count { it.estado != EstadoAsistencia.AUSENTE } * 100 / semana.size)
            }
        }

    fun justificantes(alumnoId: String): Flow<List<Justificante>> =
        combine(dao.justificantesDeAlumno(alumnoId), usuarioDao.observar(alumnoId)) { lista, alumno ->
            lista.map { it.toModel(alumno?.nombre.orEmpty()) }
        }

    suspend fun solicitarJustificante(
        alumnoId: String,
        claseId: String?,
        fechaFalta: LocalDate,
        tipo: TipoJustificante,
        descripcion: String,
        fotos: List<String>,
    ) {
        dao.guardarJustificante(
            JustificanteEntity(
                id = UUID.randomUUID().toString(),
                alumnoId = alumnoId,
                claseId = claseId,
                fechaFalta = fechaFalta,
                tipo = tipo,
                descripcion = descripcion.trim(),
                fotos = fotos,
                estado = EstadoSolicitud.PENDIENTE,
                creadoEn = LocalDateTime.now(),
            ),
        )
    }

    fun avisosPendientes(alumnoId: String): Flow<List<AvisoCambioSalon>> =
        dao.avisosPendientes(alumnoId).map { rows ->
            rows.map {
                AvisoCambioSalon(
                    id = it.id,
                    claseId = it.claseId,
                    materia = it.materia,
                    salonAnterior = it.salonAnterior,
                    salonNuevo = Salon(it.salonId, it.edificioId, it.salonNombre, it.salonPiso),
                    edificioNuevo = it.edificioNombre,
                    fecha = it.fecha,
                    visto = it.visto,
                )
            }
        }

    suspend fun marcarAvisoVisto(id: Long) = dao.marcarAvisoVisto(id)

    private fun JustificanteEntity.toModel(nombre: String) =
        Justificante(id, alumnoId, nombre, claseId, fechaFalta, tipo, descripcion, fotos, estado, creadoEn)
}

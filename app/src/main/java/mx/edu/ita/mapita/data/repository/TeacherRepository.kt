package mx.edu.ita.mapita.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.data.local.entity.AsistenciaEntity
import mx.edu.ita.mapita.data.local.entity.AvisoCambioSalonEntity
import mx.edu.ita.mapita.data.local.toModel
import java.time.LocalDate
import java.time.LocalDateTime

/** Lista de un grupo con el estado registrado hoy (null = sin registrar). */
data class RegistroAlumno(val alumno: Usuario, val estado: EstadoAsistencia?)

/** Funciones del docente (RF-09): estado de clases, pase de lista, salón y justificantes. */
class TeacherRepository(private val db: MapitaDatabase) {
    private val dao = db.academicoDao()

    fun clasesDeDocente(docenteId: String): Flow<List<Clase>> =
        dao.clasesDeDocente(docenteId).map { rows -> rows.map { it.toModel() } }

    fun clase(claseId: String): Flow<Clase?> = dao.clase(claseId).map { it?.toModel() }

    suspend fun cambiarEstado(claseId: String, estado: EstadoClase) = dao.cambiarEstado(claseId, estado)

    /** Lista del grupo con lo ya registrado para [fecha]. */
    fun listaDelDia(claseId: String, fecha: LocalDate): Flow<List<RegistroAlumno>> =
        combine(dao.alumnosDeClase(claseId), dao.asistenciaDelDia(claseId, fecha.toEpochDay())) { alumnos, registros ->
            val porAlumno = registros.associate { it.alumnoId to it.estado }
            alumnos.map { RegistroAlumno(it.toModel(), porAlumno[it.id]) }
        }

    /** Guarda el pase de lista completo en una sola transacción. */
    suspend fun guardarPaseDeLista(claseId: String, fecha: LocalDate, estados: Map<String, EstadoAsistencia>) {
        db.withTransaction {
            estados.forEach { (alumnoId, estado) ->
                dao.registrarAsistencia(AsistenciaEntity(claseId = claseId, alumnoId = alumnoId, fecha = fecha, estado = estado))
            }
        }
    }

    /**
     * Cambia el salón de una clase y genera el aviso para sus alumnos
     * (RF-07, CP-08). Devuelve false si el salón es el mismo.
     */
    suspend fun cambiarSalon(claseId: String, nuevoSalonId: String): Boolean {
        val clase = dao.clase(claseId).first() ?: return false
        if (clase.salonId == nuevoSalonId) return false
        db.withTransaction {
            dao.cambiarSalon(claseId, nuevoSalonId)
            dao.insertarAviso(
                AvisoCambioSalonEntity(
                    claseId = claseId,
                    salonAnterior = "${clase.edificioNombre} · ${clase.salonNombre}",
                    salonNuevoId = nuevoSalonId,
                    fecha = LocalDateTime.now(),
                    visto = false,
                ),
            )
        }
        return true
    }

    fun justificantes(docenteId: String): Flow<List<Pair<Justificante, String?>>> =
        dao.justificantesParaDocente(docenteId).map { rows ->
            rows.map {
                Justificante(it.id, it.alumnoId, it.alumnoNombre, it.claseId, it.fechaFalta, it.tipo, it.descripcion, it.fotos, it.estado, it.creadoEn) to it.materia
            }
        }

    /** Aprueba o rechaza; si se aprueba, la falta de esa clase queda como «Justificado». */
    suspend fun resolverJustificante(justificante: Justificante, aprobar: Boolean) {
        db.withTransaction {
            dao.resolverJustificante(justificante.id, if (aprobar) EstadoSolicitud.APROBADO else EstadoSolicitud.RECHAZADO)
            val claseId = justificante.claseId
            if (aprobar && claseId != null) {
                dao.registrarAsistencia(
                    AsistenciaEntity(claseId = claseId, alumnoId = justificante.alumnoId, fecha = justificante.fechaFalta, estado = EstadoAsistencia.JUSTIFICADO),
                )
            }
        }
    }
}

package mx.edu.ita.mapita.data.repository

import mx.edu.ita.mapita.data.remote.firestore.AsistenciaDto
import mx.edu.ita.mapita.data.remote.firestore.ClaseNubeDto
import mx.edu.ita.mapita.data.remote.firestore.SesionListaDto
import java.time.Instant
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
class TeacherRepository(
    private val db: MapitaDatabase,
    private val nube: NubeAcademica? = null,
    private val hayConexion: () -> Boolean = { false },
) {
    private val dao = db.academicoDao()

    fun clasesDeDocente(docenteId: String): Flow<List<Clase>> =
        dao.clasesDeDocente(docenteId).map { rows -> rows.map { it.toModel() } }

    fun clase(claseId: String): Flow<Clase?> = dao.clase(claseId).map { it?.toModel() }

    suspend fun cambiarEstado(claseId: String, estado: EstadoClase) {
        dao.cambiarEstado(claseId, estado)
        publicarClase(claseId)
    }

    /** Publica estado y salón vigentes en `clases/{id}` (los alumnos lo reciben en tiempo real). */
    private suspend fun publicarClase(claseId: String, salonAnterior: String? = null) {
        val n = nube ?: return
        val c = dao.clase(claseId).first() ?: return
        n.publicarClase(
            ClaseNubeDto(
                claseId = c.id, docenteId = c.docenteId, materia = c.materia, estado = c.estado.name,
                salonId = c.salonId, salonAnterior = salonAnterior, actualizadoEn = LocalDateTime.now().toString(),
            ),
        )
    }

    /**
     * Genera el código del pase de lista y lo publica en `sesiones_lista`. Deja de funcionar a los
     * [PaseDeListaQr.VIGENCIA_MIN] minutos o cuando [cupo] alumnos ya se registraron con él.
     * Devuelve null sin conexión: sin la nube no se puede llevar la cuenta del cupo.
     */
    suspend fun generarCodigoLista(claseId: String, cupo: Int, fecha: LocalDate = LocalDate.now()): CodigoLista? {
        val n = nube ?: return null
        if (!hayConexion() || cupo < 1) return null
        val docenteId = dao.claseEntidad(claseId)?.docenteId.orEmpty()
        val codigo = CodigoLista(claseId, fecha, PaseDeListaQr.nuevoCodigo(), Instant.now().plusSeconds(PaseDeListaQr.VIGENCIA_MIN * 60), cupo)
        val dto = SesionListaDto(claseId, docenteId, fecha.toString(), codigo.codigo, codigo.expira.toString(), codigo.expira.toEpochMilli(), cupo = cupo)
        return codigo.takeIf { n.abrirSesionLista(dto) }
    }

    /** El código deja de funcionar de inmediato (el maestro cerró el QR). */
    fun cerrarCodigoLista(codigo: CodigoLista) = nube?.cerrarSesionLista(codigo.claseId, codigo.fecha, codigo.codigo)

    /** Cuántos alumnos ya escanearon [codigo] (tiempo real). */
    fun usosDeCodigo(codigo: CodigoLista): Flow<Int> =
        nube?.observarSesionLista(codigo.claseId, codigo.fecha, codigo.codigo)?.map { it?.usados ?: 0 } ?: kotlinx.coroutines.flow.flowOf(0)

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
        // En la nube: cada alumno ve su asistencia y sus estadísticas en su propio teléfono.
        val docenteId = dao.claseEntidad(claseId)?.docenteId.orEmpty()
        val ahora = LocalDateTime.now().toString()
        estados.forEach { (alumnoId, estado) ->
            nube?.publicarAsistencia(AsistenciaDto(claseId, docenteId, alumnoId, fecha.toString(), estado.name, via = "LISTA", registradoEn = ahora, alumnoCorreo = dao.correoDe(alumnoId), alumnoControl = dao.controlDe(alumnoId)))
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
        publicarClase(claseId, salonAnterior = "${clase.edificioNombre} · ${clase.salonNombre}")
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
        val claseId = justificante.claseId
        if (aprobar && claseId != null) {
            nube?.publicarAsistencia(
                AsistenciaDto(
                    claseId, dao.claseEntidad(claseId)?.docenteId.orEmpty(), justificante.alumnoId, justificante.fechaFalta.toString(),
                    EstadoAsistencia.JUSTIFICADO.name, via = "LISTA", registradoEn = LocalDateTime.now().toString(),
                    alumnoCorreo = dao.correoDe(justificante.alumnoId), alumnoControl = dao.controlDe(justificante.alumnoId),
                ),
            )
        }
    }
}

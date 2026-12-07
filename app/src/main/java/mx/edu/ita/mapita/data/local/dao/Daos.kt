package mx.edu.ita.mapita.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.model.TipoJustificante
import mx.edu.ita.mapita.data.local.entity.AsistenciaEntity
import mx.edu.ita.mapita.data.local.entity.AvisoCambioSalonEntity
import mx.edu.ita.mapita.data.local.entity.ClaseEntity
import mx.edu.ita.mapita.data.local.entity.EdificioEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.entity.InscripcionEntity
import mx.edu.ita.mapita.data.local.entity.JustificanteEntity
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.local.entity.SalonEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// ─────────────────────────────── Usuarios ───────────────────────────────

@Dao
interface UsuarioDao {
    @Query("SELECT COUNT(*) FROM usuario")
    suspend fun contar(): Int

    @Query("SELECT * FROM usuario WHERE num_control = :numControl LIMIT 1")
    suspend fun porNumControl(numControl: String): UsuarioEntity?

    @Query("SELECT * FROM usuario WHERE lower(correo) = lower(:correo) LIMIT 1")
    suspend fun porCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuario WHERE id = :id")
    fun observar(id: String): Flow<UsuarioEntity?>

    @Query(
        """SELECT * FROM usuario WHERE rol != 'ADMINISTRADOR'
           AND (:texto = '' OR nombre LIKE '%' || :texto || '%' OR num_control LIKE :texto || '%')
           ORDER BY nombre""",
    )
    fun buscar(texto: String): Flow<List<UsuarioEntity>>

    @Query("SELECT COUNT(*) FROM usuario WHERE rol = :rol")
    fun contarPorRol(rol: Rol): Flow<Int>

    @Query("UPDATE usuario SET nombre = :nombre, correo = :correo, carrera = :carrera WHERE id = :id")
    suspend fun actualizarDatos(id: String, nombre: String, correo: String, carrera: String?)

    @Query("SELECT COUNT(*) FROM usuario WHERE lower(correo) = lower(:correo) AND id != :excepto")
    suspend fun contarCorreo(correo: String, excepto: String): Int

    @Query("UPDATE usuario SET activo = :activo WHERE id = :id")
    suspend fun cambiarActivo(id: String, activo: Boolean)

    @Upsert suspend fun guardar(usuario: UsuarioEntity)

    @Query("UPDATE usuario SET password_hash = :hash, salt = :salt WHERE id = :id")
    suspend fun cambiarPassword(id: String, hash: String, salt: String)

    @Query("SELECT * FROM usuario WHERE id = :id")
    suspend fun porId(id: String): UsuarioEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarTodos(usuarios: List<UsuarioEntity>)
}

// ─────────────────────────────── Campus ───────────────────────────────

@Dao
interface CampusDao {
    @Query("SELECT * FROM edificio ORDER BY nombre")
    fun observarEdificios(): Flow<List<EdificioEntity>>

    @Query("SELECT * FROM edificio WHERE id = :id")
    fun observarEdificio(id: String): Flow<EdificioEntity?>

    @Query("SELECT * FROM salon WHERE edificio_id = :edificioId ORDER BY piso, nombre")
    fun observarSalones(edificioId: String): Flow<List<SalonEntity>>

    @Query("SELECT * FROM salon WHERE id = :id")
    fun observarSalon(id: String): Flow<SalonEntity?>

    @Query("SELECT * FROM salon ORDER BY edificio_id, piso, nombre")
    fun observarTodosLosSalones(): Flow<List<SalonEntity>>

    @Query("SELECT COUNT(*) FROM edificio")
    fun contarEdificios(): Flow<Int>

    @Query("SELECT COUNT(*) FROM salon")
    fun contarSalones(): Flow<Int>

    @Query("UPDATE edificio SET abierto_manual = :abierto WHERE id = :id")
    suspend fun forzarAbierto(id: String, abierto: Boolean?)

    @Upsert suspend fun guardarEdificio(edificio: EdificioEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarEdificios(edificios: List<EdificioEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarSalones(salones: List<SalonEntity>)
}

// ─────────────────────────────── Académico ───────────────────────────────

/** Fila desnormalizada para pintar tarjetas de clase sin consultas extra. */
data class ClaseDetalleRow(
    val id: String,
    val materia: String,
    val grupo: String,
    @ColumnInfo(name = "docente_id") val docenteId: String,
    @ColumnInfo(name = "docente_nombre") val docenteNombre: String,
    @ColumnInfo(name = "salon_id") val salonId: String,
    @ColumnInfo(name = "salon_nombre") val salonNombre: String,
    @ColumnInfo(name = "salon_piso") val salonPiso: Int,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    @ColumnInfo(name = "edificio_nombre") val edificioNombre: String,
    @ColumnInfo(name = "dia_semana") val diaSemana: Int,
    @ColumnInfo(name = "hora_inicio") val horaInicio: LocalTime,
    @ColumnInfo(name = "hora_fin") val horaFin: LocalTime,
    val estado: EstadoClase,
)

private const val CLASE_DETALLE = """
    SELECT c.id, c.materia, c.grupo, c.docente_id, u.nombre AS docente_nombre,
           s.id AS salon_id, s.nombre AS salon_nombre, s.piso AS salon_piso,
           e.id AS edificio_id, e.nombre AS edificio_nombre,
           c.dia_semana, c.hora_inicio, c.hora_fin, c.estado
    FROM clase c
    JOIN usuario u ON u.id = c.docente_id
    JOIN salon s ON s.id = c.salon_id
    JOIN edificio e ON e.id = s.edificio_id
"""

/** Porcentaje de asistencia por materia (pestaña «Resumen»). */
data class ResumenAsistenciaRow(
    @ColumnInfo(name = "clase_id") val claseId: String,
    val materia: String,
    val total: Int,
    val presentes: Int,
    val retardos: Int,
    val ausencias: Int,
    val justificadas: Int,
)

/** Justificante con nombre del alumno y materia (bandeja del docente). */
data class JustificanteDocenteRow(
    val id: String,
    @ColumnInfo(name = "alumno_id") val alumnoId: String,
    @ColumnInfo(name = "alumno_nombre") val alumnoNombre: String,
    @ColumnInfo(name = "clase_id") val claseId: String?,
    val materia: String?,
    @ColumnInfo(name = "fecha_falta") val fechaFalta: LocalDate,
    val tipo: TipoJustificante,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoSolicitud,
    @ColumnInfo(name = "creado_en") val creadoEn: LocalDateTime,
)

/** Aviso de cambio de salón con los datos del salón nuevo. */
data class AvisoRow(
    val id: Long,
    @ColumnInfo(name = "clase_id") val claseId: String,
    val materia: String,
    @ColumnInfo(name = "salon_anterior") val salonAnterior: String,
    val fecha: LocalDateTime,
    val visto: Boolean,
    @ColumnInfo(name = "salon_id") val salonId: String,
    @ColumnInfo(name = "salon_nombre") val salonNombre: String,
    @ColumnInfo(name = "salon_piso") val salonPiso: Int,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    @ColumnInfo(name = "edificio_nombre") val edificioNombre: String,
)

@Dao
interface AcademicoDao {
    @Query("$CLASE_DETALLE JOIN inscripcion i ON i.clase_id = c.id WHERE i.alumno_id = :alumnoId ORDER BY c.dia_semana, c.hora_inicio")
    fun clasesDeAlumno(alumnoId: String): Flow<List<ClaseDetalleRow>>

    @Query("$CLASE_DETALLE WHERE c.docente_id = :docenteId ORDER BY c.dia_semana, c.hora_inicio")
    fun clasesDeDocente(docenteId: String): Flow<List<ClaseDetalleRow>>

    @Query("$CLASE_DETALLE WHERE c.id = :claseId")
    fun clase(claseId: String): Flow<ClaseDetalleRow?>

    @Query("UPDATE clase SET estado = :estado WHERE id = :claseId")
    suspend fun cambiarEstado(claseId: String, estado: EstadoClase)

    @Query("UPDATE clase SET salon_id = :salonId WHERE id = :claseId")
    suspend fun cambiarSalon(claseId: String, salonId: String)

    @Query(
        """SELECT u.* FROM usuario u JOIN inscripcion i ON i.alumno_id = u.id
           WHERE i.clase_id = :claseId ORDER BY u.nombre""",
    )
    fun alumnosDeClase(claseId: String): Flow<List<UsuarioEntity>>

    @Query("SELECT * FROM asistencia WHERE clase_id = :claseId AND fecha = :fechaEpochDay")
    fun asistenciaDelDia(claseId: String, fechaEpochDay: Long): Flow<List<AsistenciaEntity>>

    @Query(
        """SELECT MIN(c.id) AS clase_id, c.materia,
              COUNT(a.id) AS total,
              SUM(CASE WHEN a.estado = 'PRESENTE' THEN 1 ELSE 0 END) AS presentes,
              SUM(CASE WHEN a.estado = 'RETARDO' THEN 1 ELSE 0 END) AS retardos,
              SUM(CASE WHEN a.estado = 'AUSENTE' THEN 1 ELSE 0 END) AS ausencias,
              SUM(CASE WHEN a.estado = 'JUSTIFICADO' THEN 1 ELSE 0 END) AS justificadas
           FROM clase c
           JOIN inscripcion i ON i.clase_id = c.id AND i.alumno_id = :alumnoId
           LEFT JOIN asistencia a ON a.clase_id = c.id AND a.alumno_id = :alumnoId
           GROUP BY c.materia, c.grupo ORDER BY c.materia""",
    )
    fun resumenAsistencia(alumnoId: String): Flow<List<ResumenAsistenciaRow>>

    @Query("SELECT * FROM asistencia WHERE alumno_id = :alumnoId ORDER BY fecha")
    fun asistenciasDeAlumno(alumnoId: String): Flow<List<AsistenciaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun registrarAsistencia(asistencia: AsistenciaEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarClases(clases: List<ClaseEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarInscripciones(inscripciones: List<InscripcionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarAsistencias(asistencias: List<AsistenciaEntity>)

    // Justificantes
    @Query("SELECT * FROM justificante WHERE alumno_id = :alumnoId ORDER BY creado_en DESC")
    fun justificantesDeAlumno(alumnoId: String): Flow<List<JustificanteEntity>>

    /**
     * Justificantes que puede autorizar un docente: los de sus materias y los de
     * «todas las clases del día» de sus alumnos, si ese día les da clase.
     */
    @Query(
        """SELECT j.*, u.nombre AS alumno_nombre, c.materia AS materia
           FROM justificante j
           JOIN usuario u ON u.id = j.alumno_id
           LEFT JOIN clase c ON c.id = j.clase_id
           WHERE (c.docente_id = :docenteId)
              OR (j.clase_id IS NULL AND EXISTS (
                    SELECT 1 FROM clase c2 JOIN inscripcion i2 ON i2.clase_id = c2.id
                    WHERE c2.docente_id = :docenteId AND i2.alumno_id = j.alumno_id))
           ORDER BY j.estado = 'PENDIENTE' DESC, j.creado_en DESC""",
    )
    fun justificantesParaDocente(docenteId: String): Flow<List<JustificanteDocenteRow>>

    @Query("UPDATE justificante SET estado = :estado WHERE id = :id")
    suspend fun resolverJustificante(id: String, estado: EstadoSolicitud)

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun guardarJustificante(justificante: JustificanteEntity)

    // Avisos de cambio de salón
    @Query(
        """SELECT a.id, a.clase_id, c.materia, a.salon_anterior, a.fecha, a.visto,
                  s.id AS salon_id, s.nombre AS salon_nombre, s.piso AS salon_piso,
                  e.id AS edificio_id, e.nombre AS edificio_nombre
           FROM aviso_cambio_salon a
           JOIN inscripcion i ON i.clase_id = a.clase_id
           JOIN clase c ON c.id = a.clase_id
           JOIN salon s ON s.id = a.salon_nuevo_id
           JOIN edificio e ON e.id = s.edificio_id
           WHERE i.alumno_id = :alumnoId AND a.visto = 0 ORDER BY a.fecha DESC""",
    )
    fun avisosPendientes(alumnoId: String): Flow<List<AvisoRow>>

    @Query("UPDATE aviso_cambio_salon SET visto = 1 WHERE id = :id")
    suspend fun marcarAvisoVisto(id: Long)

    @Insert suspend fun insertarAviso(aviso: AvisoCambioSalonEntity): Long

    // Sincronización con la nube (SincronizacionNube)
    @Query("SELECT * FROM clase WHERE id = :id") suspend fun claseEntidad(id: String): ClaseEntity?
    @Query("SELECT clase_id FROM inscripcion WHERE alumno_id = :alumnoId") suspend fun idsClasesDeAlumno(alumnoId: String): List<String>
    @Query("SELECT * FROM salon WHERE id = :id") suspend fun salon(id: String): SalonEntity?
    @Query("SELECT COUNT(*) FROM usuario WHERE id = :id") suspend fun existeUsuario(id: String): Int
    @Query("SELECT correo FROM usuario WHERE id = :id") suspend fun correoDe(id: String): String?
    @Query("SELECT num_control FROM usuario WHERE id = :id") suspend fun controlDe(id: String): String?
}

// ─────────────────────────────── Eventos ───────────────────────────────

@Dao
interface EventoDao {
    @Query("SELECT * FROM evento WHERE fin >= :desde ORDER BY inicio")
    fun proximos(desde: LocalDateTime): Flow<List<EventoEntity>>

    @Query("SELECT * FROM evento ORDER BY inicio DESC")
    fun todos(): Flow<List<EventoEntity>>

    @Query("SELECT * FROM evento WHERE id = :id")
    fun observar(id: String): Flow<EventoEntity?>

    @Query("SELECT * FROM evento")
    suspend fun lista(): List<EventoEntity>

    @Query("SELECT COUNT(*) FROM evento WHERE fin >= :desde")
    suspend fun contarProximos(desde: LocalDateTime): Int

    @Upsert suspend fun guardar(evento: EventoEntity)
    @Query("DELETE FROM evento WHERE id = :id") suspend fun eliminar(id: String)
    @Query("DELETE FROM evento") suspend fun eliminarTodos()

    /** Sustituye la cartelera local por la de la nube. */
    @Transaction
    suspend fun reemplazarTodos(eventos: List<EventoEntity>) {
        eliminarTodos()
        insertarTodos(eventos)
    }
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarTodos(eventos: List<EventoEntity>)
}

// ─────────────────────────────── Reportes ───────────────────────────────

data class ReporteRow(
    val id: String,
    @ColumnInfo(name = "autor_id") val autorId: String,
    @ColumnInfo(name = "autor_nombre") val autorNombre: String,
    val tipo: TipoIncidencia,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    @ColumnInfo(name = "edificio_nombre") val edificioNombre: String,
    val piso: Int,
    val area: String,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoReporte,
    @ColumnInfo(name = "creado_en") val creadoEn: LocalDateTime,
    val sincronizado: Boolean,
)

private const val REPORTE_ROW = """
    SELECT r.*, u.nombre AS autor_nombre, e.nombre AS edificio_nombre
    FROM reporte r JOIN usuario u ON u.id = r.autor_id JOIN edificio e ON e.id = r.edificio_id
"""

/** Conteo por estado (panel administrativo). */
data class ConteoEstadoRow(val estado: EstadoReporte, val total: Int)

/** Conteo mensual (gráfica de tendencia de reportes). */
data class ConteoMesRow(val mes: String, val total: Int)

@Dao
interface ReporteDao {
    /** Todos los reportes (administrador). */
    @Query("$REPORTE_ROW ORDER BY r.creado_en DESC")
    fun todos(): Flow<List<ReporteRow>>

    /** Reportes creados por un usuario (alumno / maestro). */
    @Query("$REPORTE_ROW WHERE r.autor_id = :autorId ORDER BY r.creado_en DESC")
    fun deAutor(autorId: String): Flow<List<ReporteRow>>

    @Query("$REPORTE_ROW WHERE r.id = :id")
    fun observar(id: String): Flow<ReporteRow?>

    @Query("SELECT * FROM seguimiento_reporte WHERE reporte_id = :reporteId ORDER BY fecha")
    fun seguimiento(reporteId: String): Flow<List<SeguimientoReporteEntity>>

    @Query("SELECT * FROM reporte WHERE sincronizado = 0")
    suspend fun pendientesDeSincronizar(): List<ReporteEntity>

    @Query("UPDATE reporte SET estado = :estado WHERE id = :id")
    suspend fun cambiarEstado(id: String, estado: EstadoReporte)

    @Query("UPDATE reporte SET sincronizado = 1 WHERE id = :id")
    suspend fun marcarSincronizado(id: String)

    @Query("SELECT * FROM reporte WHERE id = :id") suspend fun porId(id: String): ReporteEntity?
    @Query("SELECT COUNT(*) FROM edificio WHERE id = :id") suspend fun existeEdificio(id: String): Int

    @Query("SELECT estado, COUNT(*) AS total FROM reporte GROUP BY estado")
    fun conteoPorEstado(): Flow<List<ConteoEstadoRow>>

    @Query("SELECT substr(creado_en, 1, 7) AS mes, COUNT(*) AS total FROM reporte GROUP BY mes ORDER BY mes")
    fun conteoPorMes(): Flow<List<ConteoMesRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun guardar(reporte: ReporteEntity)
    @Insert suspend fun agregarSeguimiento(seguimiento: SeguimientoReporteEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertarTodos(reportes: List<ReporteEntity>)
    @Insert suspend fun insertarSeguimientos(seguimientos: List<SeguimientoReporteEntity>)
}

package mx.edu.ita.mapita.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.model.TipoJustificante
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Tablas de la base de datos local (Room / SQLite), principio offline-first.
 * Nombres de tabla en español y snake_case, alineados al modelo de datos del
 * protocolo (Figura 20).
 */

@Entity(tableName = "usuario", indices = [Index(value = ["num_control"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "num_control") val numControl: String,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val activo: Boolean,
    val carrera: String?,
    /** Solo para el modo local de demostración; con Firebase Auth deja de usarse. */
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val salt: String,
)

@Entity(tableName = "edificio")
data class EdificioEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val categoria: CategoriaUbicacion,
    val pisos: Int,
    @ColumnInfo(name = "hora_apertura") val horaApertura: LocalTime?,
    @ColumnInfo(name = "hora_cierre") val horaCierre: LocalTime?,
    /** null = calcular por horario; true/false = forzado por el administrador. */
    @ColumnInfo(name = "abierto_manual") val abiertoManual: Boolean?,
    val alias: List<String>,
)

@Entity(
    tableName = "salon",
    foreignKeys = [ForeignKey(EdificioEntity::class, ["id"], ["edificio_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("edificio_id")],
)
data class SalonEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    val nombre: String,
    val piso: Int,
)

@Entity(
    tableName = "clase",
    foreignKeys = [
        ForeignKey(UsuarioEntity::class, ["id"], ["docente_id"]),
        ForeignKey(SalonEntity::class, ["id"], ["salon_id"]),
    ],
    indices = [Index("docente_id"), Index("salon_id")],
)
data class ClaseEntity(
    @PrimaryKey val id: String,
    val materia: String,
    val grupo: String,
    @ColumnInfo(name = "docente_id") val docenteId: String,
    @ColumnInfo(name = "salon_id") val salonId: String,
    @ColumnInfo(name = "dia_semana") val diaSemana: Int,
    @ColumnInfo(name = "hora_inicio") val horaInicio: LocalTime,
    @ColumnInfo(name = "hora_fin") val horaFin: LocalTime,
    val estado: EstadoClase,
)

/** Relación N:M alumno–clase (grupo). */
@Entity(
    tableName = "inscripcion",
    primaryKeys = ["clase_id", "alumno_id"],
    foreignKeys = [
        ForeignKey(ClaseEntity::class, ["id"], ["clase_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(UsuarioEntity::class, ["id"], ["alumno_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("alumno_id")],
)
data class InscripcionEntity(
    @ColumnInfo(name = "clase_id") val claseId: String,
    @ColumnInfo(name = "alumno_id") val alumnoId: String,
)

@Entity(
    tableName = "asistencia",
    foreignKeys = [
        ForeignKey(ClaseEntity::class, ["id"], ["clase_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(UsuarioEntity::class, ["id"], ["alumno_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["clase_id", "alumno_id", "fecha"], unique = true), Index("alumno_id")],
)
data class AsistenciaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "clase_id") val claseId: String,
    @ColumnInfo(name = "alumno_id") val alumnoId: String,
    val fecha: LocalDate,
    val estado: EstadoAsistencia,
)

@Entity(
    tableName = "justificante",
    foreignKeys = [ForeignKey(UsuarioEntity::class, ["id"], ["alumno_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("alumno_id"), Index("clase_id")],
)
data class JustificanteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "alumno_id") val alumnoId: String,
    @ColumnInfo(name = "clase_id") val claseId: String?,
    @ColumnInfo(name = "fecha_falta") val fechaFalta: LocalDate,
    val tipo: TipoJustificante,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoSolicitud,
    @ColumnInfo(name = "creado_en") val creadoEn: LocalDateTime,
)

@Entity(
    tableName = "aviso_cambio_salon",
    foreignKeys = [
        ForeignKey(ClaseEntity::class, ["id"], ["clase_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(SalonEntity::class, ["id"], ["salon_nuevo_id"]),
    ],
    indices = [Index("clase_id"), Index("salon_nuevo_id")],
)
data class AvisoCambioSalonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "clase_id") val claseId: String,
    @ColumnInfo(name = "salon_anterior") val salonAnterior: String,
    @ColumnInfo(name = "salon_nuevo_id") val salonNuevoId: String,
    val fecha: LocalDateTime,
    val visto: Boolean,
)

@Entity(
    tableName = "evento",
    foreignKeys = [ForeignKey(EdificioEntity::class, ["id"], ["edificio_id"])],
    indices = [Index("edificio_id")],
)
data class EventoEntity(
    @PrimaryKey val id: String,
    val titulo: String,
    val categoria: CategoriaEvento,
    val tipo: String,
    val descripcion: String,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    val lugar: String,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    val imagen: String?,
    /** Lugar exacto en el mapa del campus (`salon_A6_134`, `cancha_D4_01`…) para trazar la ruta. */
    @ColumnInfo(name = "elemento_id") val elementoId: String? = null,
)

@Entity(
    tableName = "reporte",
    foreignKeys = [
        ForeignKey(UsuarioEntity::class, ["id"], ["autor_id"]),
        ForeignKey(EdificioEntity::class, ["id"], ["edificio_id"]),
    ],
    indices = [Index("autor_id"), Index("edificio_id"), Index("estado")],
)
data class ReporteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "autor_id") val autorId: String,
    val tipo: TipoIncidencia,
    @ColumnInfo(name = "edificio_id") val edificioId: String,
    val piso: Int,
    val area: String,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoReporte,
    @ColumnInfo(name = "creado_en") val creadoEn: LocalDateTime,
    /** false = creado sin conexión, pendiente de subir al servidor. */
    val sincronizado: Boolean,
)

@Entity(
    tableName = "seguimiento_reporte",
    foreignKeys = [ForeignKey(ReporteEntity::class, ["id"], ["reporte_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("reporte_id")],
)
data class SeguimientoReporteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "reporte_id") val reporteId: String,
    val estado: EstadoReporte,
    val fecha: LocalDateTime,
    val nota: String?,
)

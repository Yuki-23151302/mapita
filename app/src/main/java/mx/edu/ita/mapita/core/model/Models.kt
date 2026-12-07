package mx.edu.ita.mapita.core.model

import androidx.annotation.StringRes
import mx.edu.ita.mapita.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Modelo de dominio de mapITA (Figura 20 del protocolo, ampliado).
 * La UI y los ViewModels solo conocen estas clases; las entidades de Room y
 * los DTO de red se traducen a ellas en la capa de datos.
 */

// ───────────────────────────── Usuarios y roles ─────────────────────────────

/** Perfiles del sistema (RBAC, Tabla 7 del protocolo). */
enum class Rol(@param:StringRes val etiqueta: Int) {
    INVITADO(R.string.rol_invitado),
    ALUMNO(R.string.rol_alumno),
    MAESTRO(R.string.rol_maestro),
    ADMINISTRADOR(R.string.rol_administrador),
}

data class Usuario(
    val id: String,
    val numControl: String,
    val nombre: String,
    val correo: String,
    val rol: Rol,
    val activo: Boolean,
    val carrera: String? = null,
)

/** Funciones del sistema sujetas a control de acceso por rol. */
enum class Permiso {
    VER_MAPA, VER_HORARIO_PROPIO, SOLICITAR_JUSTIFICANTE, GESTIONAR_CLASES, AUTORIZAR_JUSTIFICANTES,
    VER_EVENTOS, CREAR_REPORTE, ATENDER_REPORTES, GESTIONAR_USUARIOS, GESTIONAR_EVENTOS,
    GESTIONAR_MAPA, VER_PANEL,
}

/** Matriz de permisos (fuente única de verdad para mostrar/ocultar funciones). */
fun Rol.tiene(permiso: Permiso): Boolean = when (permiso) {
    Permiso.VER_MAPA, Permiso.VER_EVENTOS -> true
    Permiso.VER_HORARIO_PROPIO, Permiso.SOLICITAR_JUSTIFICANTE -> this == Rol.ALUMNO
    Permiso.GESTIONAR_CLASES, Permiso.AUTORIZAR_JUSTIFICANTES -> this == Rol.MAESTRO
    Permiso.CREAR_REPORTE -> this != Rol.INVITADO
    Permiso.ATENDER_REPORTES, Permiso.GESTIONAR_USUARIOS, Permiso.GESTIONAR_EVENTOS,
    Permiso.GESTIONAR_MAPA, Permiso.VER_PANEL -> this == Rol.ADMINISTRADOR
}

// ──────────────────────────────── Campus ────────────────────────────────

/** Categorías de ubicación (menú «Categorías» + contrato GeoJSON). */
enum class CategoriaUbicacion(@param:StringRes val etiqueta: Int, val clave: String) {
    AULAS(R.string.cat_aulas, "aulas"),
    LABORATORIOS(R.string.cat_laboratorios, "laboratorios"),
    OFICINAS(R.string.cat_oficinas, "oficinas"),
    BANOS(R.string.cat_banos, "banos"),
    CAFETERIA(R.string.cat_cafeteria, "cafeteria"),
    CARRERAS(R.string.cat_carreras, "carreras"),
    DEPORTES(R.string.cat_deportes, "deportes"),
    ESTACIONAMIENTO(R.string.cat_estacionamiento, "estacionamiento"),
    EXPLANADA(R.string.cat_explanada, "explanada"),
    ACCESO(R.string.cat_acceso, "acceso"),
    SERVICIOS(R.string.cat_servicios, "servicios");

    companion object {
        fun desdeClave(clave: String?): CategoriaUbicacion =
            entries.firstOrNull { it.clave == clave?.trim()?.lowercase() } ?: SERVICIOS
    }
}

data class Edificio(
    val id: String,
    val nombre: String,
    val categoria: CategoriaUbicacion,
    val pisos: Int,
    val horaApertura: LocalTime?,
    val horaCierre: LocalTime?,
    val abiertoManual: Boolean?,
    val alias: List<String> = emptyList(),
) {
    /** Abierto/Cerrado: el administrador puede forzarlo; si no, se calcula por horario. */
    fun estaAbierto(ahora: LocalTime = LocalTime.now()): Boolean = abiertoManual
        ?: if (horaApertura == null || horaCierre == null) true
        else !ahora.isBefore(horaApertura) && ahora.isBefore(horaCierre)
}

data class Salon(
    val id: String,
    val edificioId: String,
    val nombre: String,
    val piso: Int,
)

// ──────────────────────────────── Académico ────────────────────────────────

enum class EstadoClase(@param:StringRes val etiqueta: Int) {
    PROGRAMADA(R.string.clase_estado_programada), EN_CURSO(R.string.clase_estado_en_curso), FINALIZADA(R.string.clase_estado_finalizada), CANCELADA(R.string.clase_estado_cancelada),
}

data class Clase(
    val id: String,
    val materia: String,
    val grupo: String,
    val docenteId: String,
    val docenteNombre: String,
    val salon: Salon,
    val edificioNombre: String,
    val diaSemana: Int,           // 1 = lunes … 7 = domingo (java.time.DayOfWeek)
    val horaInicio: LocalTime,
    val horaFin: LocalTime,
    val estado: EstadoClase,
)

enum class EstadoAsistencia(@param:StringRes val etiqueta: Int) {
    PRESENTE(R.string.asistencia_presente), AUSENTE(R.string.asistencia_ausente), RETARDO(R.string.asistencia_retardo), JUSTIFICADO(R.string.asistencia_justificado),
}

data class Asistencia(
    val claseId: String,
    val alumnoId: String,
    val fecha: LocalDate,
    val estado: EstadoAsistencia,
)

enum class TipoJustificante(@param:StringRes val etiqueta: Int) {
    MEDICO(R.string.justificante_tipo_medico), FAMILIAR(R.string.justificante_tipo_familiar), ACADEMICO(R.string.justificante_tipo_academico), OTRO(R.string.justificante_tipo_otro),
}

enum class EstadoSolicitud(@param:StringRes val etiqueta: Int) { PENDIENTE(R.string.solicitud_pendiente), APROBADO(R.string.solicitud_aprobado), RECHAZADO(R.string.solicitud_rechazado) }

data class Justificante(
    val id: String,
    val alumnoId: String,
    val alumnoNombre: String,
    val claseId: String?,
    val fechaFalta: LocalDate,
    val tipo: TipoJustificante,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoSolicitud,
    val creadoEn: LocalDateTime,
)

data class AvisoCambioSalon(
    val id: Long,
    val claseId: String,
    val materia: String,
    val salonAnterior: String,
    val salonNuevo: Salon,
    val edificioNuevo: String,
    val fecha: LocalDateTime,
    val visto: Boolean,
)

// ──────────────────────────────── Eventos ────────────────────────────────

enum class CategoriaEvento(@param:StringRes val etiqueta: Int) {
    ELECTRONICA(R.string.solicitud_electronica), TIC(R.string.solicitud_tic), ADMINISTRACION(R.string.solicitud_administracion),
    CULTURAL(R.string.solicitud_cultural), DEPORTIVO(R.string.solicitud_deportivo), INSTITUCIONAL(R.string.solicitud_institucional),
}

data class Evento(
    val id: String,
    val titulo: String,
    val categoria: CategoriaEvento,
    val tipo: String,             // Taller, Conferencia, Torneo…
    val descripcion: String,
    val edificioId: String,
    val lugar: String,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    val imagen: String? = null,
    /** Lugar exacto en el mapa del campus; null en eventos que solo tienen edificio. */
    val elementoId: String? = null,
)

// ──────────────────────────────── Reportes ────────────────────────────────

/** Ciclo de vida del ticket (Figura 22). */
enum class EstadoReporte(@param:StringRes val etiqueta: Int) {
    PENDIENTE(R.string.reporte_estado_pendiente),
    EN_REVISION(R.string.reporte_estado_en_revision),
    EN_REPARACION(R.string.reporte_estado_en_reparacion),
    RESUELTO(R.string.reporte_estado_resuelto),
    RECHAZADO(R.string.reporte_estado_rechazado),
}

enum class TipoIncidencia(@param:StringRes val etiqueta: Int) {
    ELECTRICA(R.string.incidencia_electrica), CLIMA(R.string.incidencia_clima), ILUMINACION(R.string.incidencia_iluminacion),
    MOBILIARIO(R.string.incidencia_mobiliario), EQUIPO_COMPUTO(R.string.incidencia_equipo_computo), PROYECTOR(R.string.incidencia_proyector),
    SANITARIOS(R.string.incidencia_sanitarios), LIMPIEZA(R.string.incidencia_limpieza), OTRO(R.string.incidencia_otro),
}

data class SeguimientoReporte(val estado: EstadoReporte, val fecha: LocalDateTime, val nota: String?)

data class Reporte(
    val id: String,
    val autorId: String,
    val autorNombre: String,
    val tipo: TipoIncidencia,
    val edificioId: String,
    val edificioNombre: String,
    val piso: Int,
    val area: String,
    val descripcion: String,
    val fotos: List<String>,
    val estado: EstadoReporte,
    val creadoEn: LocalDateTime,
    val sincronizado: Boolean,
    val seguimiento: List<SeguimientoReporte> = emptyList(),
)

// ───────────────────────────── Resumen de asistencia ─────────────────────────────

/** Asistencia acumulada por materia (pestaña «Resumen»). */
data class ResumenMateria(
    val materia: String,
    val total: Int,
    val presentes: Int,
    val retardos: Int,
    val ausencias: Int,
    val justificadas: Int,
) {
    /** Retardos y faltas justificadas cuentan como asistencia. */
    val porcentaje: Int get() = if (total == 0) 100 else ((presentes + retardos + justificadas) * 100) / total
}

/** Porcentaje de asistencia de una semana (gráfica de tendencia). */
data class PuntoTendencia(val inicioSemana: LocalDate, val porcentaje: Int)

/** Nivel de riesgo según el porcentaje (umbral institucional del 80 %). */
enum class NivelAsistencia { BUENA, EN_RIESGO, CRITICA;
    companion object {
        fun de(porcentaje: Int) = when {
            porcentaje >= 90 -> BUENA
            porcentaje >= 80 -> EN_RIESGO
            else -> CRITICA
        }
    }
}

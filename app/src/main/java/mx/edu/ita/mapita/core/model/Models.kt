package mx.edu.ita.mapita.core.model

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
enum class Rol(val etiqueta: String) {
    INVITADO("Invitado"),
    ALUMNO("Alumno"),
    MAESTRO("Maestro"),
    ADMINISTRADOR("Administrador"),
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
enum class CategoriaUbicacion(val etiqueta: String, val clave: String) {
    AULAS("Aulas", "aulas"),
    LABORATORIOS("Laboratorios", "laboratorios"),
    OFICINAS("Oficinas", "oficinas"),
    BANOS("Baños", "banos"),
    CAFETERIA("Cafeterías", "cafeteria"),
    CARRERAS("Carreras", "carreras"),
    DEPORTES("Canchas", "deportes"),
    ESTACIONAMIENTO("Estacionamientos", "estacionamiento"),
    EXPLANADA("Explanadas", "explanada"),
    ACCESO("Accesos", "acceso"),
    SERVICIOS("Servicios", "servicios");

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

enum class EstadoClase(val etiqueta: String) {
    PROGRAMADA("Programada"), EN_CURSO("En curso"), FINALIZADA("Finalizada"), CANCELADA("Cancelada"),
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

enum class EstadoAsistencia(val etiqueta: String) {
    PRESENTE("Presente"), AUSENTE("Ausente"), RETARDO("Retardo"), JUSTIFICADO("Justificado"),
}

data class Asistencia(
    val claseId: String,
    val alumnoId: String,
    val fecha: LocalDate,
    val estado: EstadoAsistencia,
)

enum class TipoJustificante(val etiqueta: String) {
    MEDICO("Médico"), FAMILIAR("Asunto familiar"), ACADEMICO("Actividad académica"), OTRO("Otro"),
}

enum class EstadoSolicitud(val etiqueta: String) { PENDIENTE("Pendiente"), APROBADO("Aprobado"), RECHAZADO("Rechazado") }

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

enum class CategoriaEvento(val etiqueta: String) {
    ELECTRONICA("Electrónica"), TIC("TIC"), ADMINISTRACION("Administración"),
    CULTURAL("Cultural"), DEPORTIVO("Deportivo"), INSTITUCIONAL("Institucional"),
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
)

// ──────────────────────────────── Reportes ────────────────────────────────

/** Ciclo de vida del ticket (Figura 22). */
enum class EstadoReporte(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    EN_REVISION("En revisión"),
    EN_REPARACION("En reparación"),
    RESUELTO("Resuelto"),
    RECHAZADO("Rechazado"),
}

enum class TipoIncidencia(val etiqueta: String) {
    ELECTRICA("Eléctrica"), CLIMA("Aire acondicionado"), ILUMINACION("Iluminación"),
    MOBILIARIO("Mobiliario"), EQUIPO_COMPUTO("Equipo de cómputo"), PROYECTOR("Proyector / pantalla"),
    SANITARIOS("Sanitarios"), LIMPIEZA("Limpieza"), OTRO("Otro"),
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

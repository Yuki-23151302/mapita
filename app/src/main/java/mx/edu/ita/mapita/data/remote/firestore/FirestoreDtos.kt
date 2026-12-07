package mx.edu.ita.mapita.data.remote.firestore

import kotlinx.serialization.Serializable
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import java.time.LocalDateTime

/*
 * Formato JSON de cada colección de Cloud Firestore. Las fechas viajan como texto
 * ISO-8601 y los catálogos (enums) por su nombre, para que el documento se lea
 * igual en la consola de Firebase que en la app.
 */

/** `eventos/{id}`: cartelera pública que administra el rol Administrador. */
@Serializable
data class EventoDto(
    val id: String,
    val titulo: String,
    val categoria: String,
    val tipo: String,
    val descripcion: String,
    val edificioId: String,
    val lugar: String,
    val inicio: String,
    val fin: String,
    val imagen: String? = null,
    val elementoId: String? = null,
) {
    fun aEntidad() = EventoEntity(
        id = id,
        titulo = titulo,
        categoria = CategoriaEvento.entries.firstOrNull { it.name == categoria } ?: CategoriaEvento.INSTITUCIONAL,
        tipo = tipo,
        descripcion = descripcion,
        edificioId = edificioId,
        lugar = lugar,
        inicio = LocalDateTime.parse(inicio),
        fin = LocalDateTime.parse(fin),
        imagen = imagen,
        elementoId = elementoId,
    )

    companion object {
        fun de(e: EventoEntity) = EventoDto(
            e.id, e.titulo, e.categoria.name, e.tipo, e.descripcion, e.edificioId, e.lugar,
            e.inicio.toString(), e.fin.toString(), e.imagen, e.elementoId,
        )
    }
}

/**
 * `reportes/{id}`: incidencia enviada desde el teléfono. Las fotos se quedan en el
 * dispositivo (el plan gratuito no incluye Storage): [fotosEnTelefono] dice cuántas hay.
 */
@Serializable
data class ReporteDto(
    val id: String,
    val autorId: String,
    val tipo: String,
    val edificioId: String,
    val piso: Int,
    val area: String,
    val descripcion: String,
    val fotosEnTelefono: Int,
    val estado: String,
    val creadoEn: String,
    val actualizadoEn: String? = null,
    /** Datos del autor para que el panel del administrador lo muestre en otro teléfono. */
    val autorNombre: String? = null,
    val autorControl: String? = null,
    /** Correo de la sesión de Firebase Auth que creó el reporte (lo validan las reglas). */
    val autorCorreo: String? = null,
    /** Nota del último cambio de estado (seguimiento). */
    val nota: String? = null,
) {
    fun estadoReporte(): EstadoReporte? = EstadoReporte.entries.firstOrNull { it.name == estado }

    fun aEntidad() = ReporteEntity(
        id = id,
        autorId = autorId,
        tipo = TipoIncidencia.entries.firstOrNull { it.name == tipo } ?: TipoIncidencia.OTRO,
        edificioId = edificioId,
        piso = piso,
        area = area,
        descripcion = descripcion,
        fotos = emptyList(), // las fotos se quedan en el teléfono del autor
        estado = estadoReporte() ?: EstadoReporte.PENDIENTE,
        creadoEn = LocalDateTime.parse(creadoEn),
        sincronizado = true,
    )

    companion object {
        fun de(r: ReporteEntity, autor: UsuarioEntity? = null) = ReporteDto(
            r.id, r.autorId, r.tipo.name, r.edificioId, r.piso, r.area, r.descripcion,
            r.fotos.size, r.estado.name, r.creadoEn.toString(),
            autorNombre = autor?.nombre, autorControl = autor?.numControl, autorCorreo = autor?.correo,
        )
    }
}

/**
 * `clases/{claseId}`: estado y salón vigentes de una clase. Lo escribe el maestro
 * (cambio de salón, «En curso», «Finalizada»…) y lo escuchan sus alumnos en tiempo real.
 */
@Serializable
data class ClaseNubeDto(
    val claseId: String,
    val docenteId: String,
    val materia: String,
    val estado: String,
    val salonId: String,
    /** Texto «Edificio · Salón» anterior, para el aviso de cambio de salón. */
    val salonAnterior: String? = null,
    val actualizadoEn: String,
)

/**
 * `asistencias/{claseId}_{fecha}_{alumnoId}`: un registro del pase de lista. Lo escribe el
 * maestro (lista manual) o el alumno al escanear el código QR de la clase ([codigo]).
 */
@Serializable
data class AsistenciaDto(
    val claseId: String,
    val docenteId: String,
    val alumnoId: String,
    /** Fecha ISO (aaaa-mm-dd). */
    val fecha: String,
    val estado: String,
    /** "QR" (el alumno escaneó) o "LISTA" (lo marcó el maestro). */
    val via: String,
    val codigo: String? = null,
    val registradoEn: String,
    /** Correo institucional del alumno: con él las reglas saben qué registros puede leer o crear. */
    val alumnoCorreo: String? = null,
    /** Número de control del alumno: las reglas lo comparan con el correo de la sesión. */
    val alumnoControl: String? = null,
) {
    companion object {
        fun id(claseId: String, fecha: String, alumnoId: String) = "${claseId}_${fecha}_$alumnoId"
    }
}

/**
 * `sesiones_lista/{claseId}_{fecha}_{codigo}`: código del pase de lista con QR. Solo lo crea el
 * maestro. El código forma parte del id y las reglas no permiten listar la colección, así que
 * solo quien conoce el código (lo escaneó) puede comprobar que existe.
 */
@Serializable
data class SesionListaDto(
    val claseId: String,
    val docenteId: String,
    val fecha: String,
    val codigo: String,
    /** Instante ISO-8601 (UTC) en que el código deja de valer. */
    val expira: String,
    /** Lo mismo en milisegundos, para que las reglas lo comparen con `request.time`. */
    val expiraMs: Long = 0,
    /** Cuántos alumnos pueden registrarse con este código (los que el maestro contó en el salón). */
    val cupo: Int = 0,
    /** Cuántos ya se registraron; al llegar a [cupo] el código deja de funcionar. */
    val usados: Int = 0,
    /** Id de la última asistencia registrada con el código (las reglas lo usan para ligar ambas escrituras). */
    val ultimo: String? = null,
) {
    companion object {
        fun id(claseId: String, fecha: String, codigo: String) = "${claseId}_${fecha}_$codigo"
    }
}

/** `valoraciones/{uid}`: calificación de la app; un documento por cuenta (uid de Firebase Auth). */
@Serializable
data class ValoracionDto(
    val estrellas: Int,
    val comentario: String = "",
    val rol: String,
    val usuarioId: String? = null,
    val idioma: String,
    val versionApp: String,
    val actualizadoEn: String,
)

/**
 * `mapa/campus`: el GeoJSON del campus que publica el administrador (documento único; cabe en el
 * límite de 1 MiB de Firestore sin usar Storage). Todas las sesiones, incluido el invitado, lo leen.
 */
@Serializable
data class MapaCampusDto(
    val geojson: String,
    val version: Long,
    val actualizadoPor: String? = null,
    val elementos: Int = 0,
) {
    companion object {
        const val ID = "campus"
        /** Margen bajo el límite de 1 MiB por documento. */
        const val MAX_BYTES = 900_000
    }
}

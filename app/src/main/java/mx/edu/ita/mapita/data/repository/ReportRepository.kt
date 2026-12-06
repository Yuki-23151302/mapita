package mx.edu.ita.mapita.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Reporte
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.toModel
import java.time.LocalDateTime
import java.util.UUID

/** Datos capturados en el formulario «Reporte de fallas». */
data class NuevoReporte(
    val autorId: String,
    val tipo: TipoIncidencia,
    val edificioId: String,
    val piso: Int,
    val area: String,
    val descripcion: String,
    val fotos: List<String>,
)

/**
 * Destino remoto de los reportes. Con Firebase configurado se usa
 * `FirebaseReportUploader` (Cloud Firestore); sin él, [SinServidor].
 */
fun interface ReportUploader {
    /** Devuelve true si el servidor confirmó la recepción. */
    suspend fun subir(reporte: ReporteEntity): Boolean

    /** Registra en el servidor el nuevo estado de un reporte ya enviado. */
    suspend fun actualizarEstado(id: String, estado: EstadoReporte, nota: String?) = Unit
}

/** Modo local de demostración: no hay servidor; el reporte queda «pendiente de envío». */
object SinServidor : ReportUploader {
    override suspend fun subir(reporte: ReporteEntity): Boolean = false
}

/**
 * Reportes de incidencias como tickets (RF-11, RF-12, Figura 22).
 * Offline-first: se guardan primero en Room y se suben cuando hay conexión.
 */
class ReportRepository(
    private val db: MapitaDatabase,
    private val uploader: ReportUploader = SinServidor,
) {
    private val dao = db.reporteDao()

    /** Bandeja: el administrador ve todos; los demás, solo los suyos. */
    fun bandeja(usuarioId: String, verTodos: Boolean): Flow<List<Reporte>> =
        (if (verTodos) dao.todos() else dao.deAutor(usuarioId)).map { rows -> rows.map { it.toModel() } }

    fun reporte(id: String): Flow<Reporte?> =
        combine(dao.observar(id), dao.seguimiento(id)) { row, seguimiento ->
            row?.toModel(seguimiento.map { it.toModel() })
        }

    /** Valida y guarda; devuelve el id del reporte creado. */
    suspend fun crear(nuevo: NuevoReporte, ahora: LocalDateTime = LocalDateTime.now()): String {
        val id = "rep-" + UUID.randomUUID().toString().take(8)
        val entidad = ReporteEntity(
            id = id,
            autorId = nuevo.autorId,
            tipo = nuevo.tipo,
            edificioId = nuevo.edificioId,
            piso = nuevo.piso,
            area = nuevo.area.trim(),
            descripcion = nuevo.descripcion.trim(),
            fotos = nuevo.fotos,
            estado = EstadoReporte.PENDIENTE,
            creadoEn = ahora,
            sincronizado = false,
        )
        db.withTransaction {
            dao.guardar(entidad)
            dao.agregarSeguimiento(SeguimientoReporteEntity(reporteId = id, estado = EstadoReporte.PENDIENTE, fecha = ahora, nota = null))
        }
        sincronizarPendientes()
        return id
    }

    /** Cambio de estado del administrador; queda registrado en el seguimiento. */
    suspend fun cambiarEstado(id: String, estado: EstadoReporte, nota: String?) {
        db.withTransaction {
            dao.cambiarEstado(id, estado)
            dao.agregarSeguimiento(
                SeguimientoReporteEntity(reporteId = id, estado = estado, fecha = LocalDateTime.now(), nota = nota?.trim()?.ifEmpty { null }),
            )
        }
        runCatching { uploader.actualizarEstado(id, estado, nota?.trim()?.ifEmpty { null }) }
    }

    /** Intenta subir los reportes creados sin conexión. Devuelve cuántos se enviaron. */
    suspend fun sincronizarPendientes(): Int {
        var enviados = 0
        dao.pendientesDeSincronizar().forEach { r ->
            if (runCatching { uploader.subir(r) }.getOrDefault(false)) {
                dao.marcarSincronizado(r.id)
                enviados++
            }
        }
        return enviados
    }

    companion object {
        const val MIN_DESCRIPCION = 10
        const val MAX_DESCRIPCION = 500
        const val MAX_FOTOS = 5

        /** Siguiente paso del ciclo de vida que puede aplicar el administrador. */
        fun siguientesEstados(actual: EstadoReporte): List<EstadoReporte> = when (actual) {
            EstadoReporte.PENDIENTE -> listOf(EstadoReporte.EN_REVISION, EstadoReporte.RECHAZADO)
            EstadoReporte.EN_REVISION -> listOf(EstadoReporte.EN_REPARACION, EstadoReporte.RESUELTO)
            EstadoReporte.EN_REPARACION -> listOf(EstadoReporte.RESUELTO)
            EstadoReporte.RESUELTO, EstadoReporte.RECHAZADO -> emptyList()
        }
    }
}

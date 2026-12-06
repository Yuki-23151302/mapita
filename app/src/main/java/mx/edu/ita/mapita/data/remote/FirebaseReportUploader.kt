package mx.edu.ita.mapita.data.remote

import mx.edu.ita.mapita.data.local.dao.UsuarioDao
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection.Resultado
import mx.edu.ita.mapita.data.remote.firestore.FirestoreRemoto
import mx.edu.ita.mapita.data.remote.firestore.ReporteDto
import mx.edu.ita.mapita.data.repository.ReportUploader
import java.time.LocalDateTime

/**
 * Sube un reporte a Cloud Firestore (`reportes/{id}`) como JSON ([ReporteDto]).
 *
 * Las fotos se quedan en el teléfono (el plan gratuito no incluye Storage) y el
 * documento indica cuántas hay en `fotosEnTelefono`. Si no hay confirmación del
 * servidor, el reporte sigue «Pendiente de envío» y se reintenta al recuperar la red.
 */
class FirebaseReportUploader(private val usuarios: UsuarioDao) : ReportUploader {
    override suspend fun subir(reporte: ReporteEntity): Boolean =
        FirestoreRemoto.reportes.guardar(reporte.id, ReporteDto.de(reporte, usuarios.porId(reporte.autorId))) == Resultado.CONFIRMADO

    /** Modificación parcial del documento cuando el administrador atiende el reporte (el autor lo ve en tiempo real). */
    override suspend fun actualizarEstado(id: String, estado: EstadoReporte, nota: String?) {
        FirestoreRemoto.reportes.actualizar(
            id, mapOf("estado" to estado.name, "actualizadoEn" to LocalDateTime.now().toString(), "nota" to nota),
        )
    }
}

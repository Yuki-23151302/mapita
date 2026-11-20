package mx.edu.ita.mapita.data.remote

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.repository.ReportUploader
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Sube un reporte a Firebase: los datos a Firestore (`reportes/{id}`) y, si Storage
 * está activo, las fotos a `reportes/{id}/foto_n.jpg`.
 *
 * El proyecto usa el plan gratuito (Spark), que no incluye Storage: en ese caso las
 * fotos se quedan en el teléfono, el reporte se sube igual y `fotosEnTelefono` indica
 * cuántas no se subieron. Si después se activa Storage, los reportes nuevos ya
 * suben sus fotos sin cambiar la app.
 *
 * Usa una sesión anónima de Firebase Authentication para que las reglas de seguridad
 * puedan exigir usuario autenticado. Si algo falla (sin conexión, servicio no
 * habilitado, reglas) devuelve false y el reporte sigue «Pendiente de envío»
 * para reintentarse al recuperar la conexión.
 */
class FirebaseReportUploader(
    private val tiempoMaximo: Duration = 60.seconds,
    private val tiempoPorFoto: Duration = 15.seconds,
) : ReportUploader {

    override suspend fun subir(reporte: ReporteEntity): Boolean = withTimeoutOrNull(tiempoMaximo) {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) auth.signInAnonymously().await()

        val urls = subirFotos(reporte)

        val datos = mapOf(
            "autorId" to reporte.autorId,
            "tipo" to reporte.tipo.name,
            "edificioId" to reporte.edificioId,
            "piso" to reporte.piso,
            "area" to reporte.area,
            "descripcion" to reporte.descripcion,
            "fotos" to urls,
            "fotosEnTelefono" to reporte.fotos.size - urls.size,
            "estado" to reporte.estado.name,
            "creadoEn" to reporte.creadoEn.toString(),
            "recibidoEn" to FieldValue.serverTimestamp(),
        )
        FirebaseFirestore.getInstance().collection(COLECCION).document(reporte.id).set(datos).await()
        true
    } ?: false

    /**
     * Sube las fotos que se puedan. Si Storage no está disponible se deja de intentar
     * con las demás para no retrasar el envío del reporte.
     */
    private suspend fun subirFotos(reporte: ReporteEntity): List<String> {
        val carpeta = runCatching { FirebaseStorage.getInstance().reference.child("reportes/${reporte.id}") }
            .getOrNull() ?: return emptyList()
        val urls = mutableListOf<String>()
        for ((i, ruta) in reporte.fotos.withIndex()) {
            val archivo = File(ruta).takeIf { it.exists() } ?: continue
            val url = withTimeoutOrNull(tiempoPorFoto) {
                runCatching {
                    val ref = carpeta.child("foto_${i + 1}.${archivo.extension.ifEmpty { "jpg" }}")
                    ref.putFile(Uri.fromFile(archivo)).await()
                    ref.downloadUrl.await().toString()
                }.getOrNull()
            } ?: break
            urls += url
        }
        return urls
    }

    companion object {
        const val COLECCION = "reportes"
    }
}

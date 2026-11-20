package mx.edu.ita.mapita.core.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copia las fotografías de evidencia (justificantes, reportes) al almacenamiento
 * privado de la app. Así siguen disponibles sin conexión y aunque el usuario
 * borre la imagen original; al sincronizar se suben a Firebase Storage.
 */
class FotoStorage(private val context: Context) {

    private val carpeta: File get() = File(context.filesDir, "evidencias").apply { mkdirs() }

    /** Devuelve la ruta local de la copia, o null si no se pudo leer la imagen. */
    suspend fun guardar(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val destino = File(carpeta, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destino.outputStream().use { input.copyTo(it) }
            } ?: return@runCatching null
            destino.absolutePath
        }.getOrNull()
    }

    /**
     * Archivo vacío para que la app de cámara escriba la foto.
     * Devuelve la Uri compartible (FileProvider) y la ruta local.
     */
    fun nuevoArchivoCamara(): Pair<Uri, String> {
        val archivo = File(carpeta, "${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        return uri to archivo.absolutePath
    }

    suspend fun eliminar(ruta: String) = withContext(Dispatchers.IO) {
        val archivo = File(ruta)
        if (archivo.parentFile == carpeta) archivo.delete()
    }
}

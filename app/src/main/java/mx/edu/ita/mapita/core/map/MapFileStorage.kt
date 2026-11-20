package mx.edu.ita.mapita.core.map

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Mapa del campus instalado en el teléfono. */
data class MapaInstalado(val actualizado: LocalDateTime, val revision: RevisionGeoJson)

/** Resultado de «Subir mapa actualizado». */
sealed interface ImportacionMapa {
    data class Instalado(val revision: RevisionGeoJson) : ImportacionMapa
    data class Rechazado(val revision: RevisionGeoJson) : ImportacionMapa
    data object NoLegible : ImportacionMapa
}

/**
 * Guarda el GeoJSON del campus que sube el administrador. Si el archivo no
 * pasa la revisión no se instala y el mapa anterior sigue vigente.
 */
class MapFileStorage(private val context: Context) {
    private val archivo: File get() = File(File(context.filesDir, "mapa").apply { mkdirs() }, "campus_ita.geojson")

    private val _instalado = MutableStateFlow<MapaInstalado?>(null)
    val instalado: StateFlow<MapaInstalado?> = _instalado.asStateFlow()

    suspend fun cargar() = withContext(Dispatchers.IO) {
        _instalado.value = archivo.takeIf { it.exists() }?.let {
            MapaInstalado(fecha(it), CampusGeoJson.revisar(it.readText()))
        }
    }

    suspend fun importar(uri: Uri): ImportacionMapa = withContext(Dispatchers.IO) {
        val texto = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        }.getOrNull() ?: return@withContext ImportacionMapa.NoLegible
        val revision = CampusGeoJson.revisar(texto)
        if (!revision.esValido) return@withContext ImportacionMapa.Rechazado(revision)
        // Escritura atómica: primero a un temporal, luego se reemplaza.
        val tmp = File(archivo.parentFile, "campus_ita.tmp")
        tmp.writeText(texto)
        tmp.renameTo(archivo) || run { archivo.writeText(texto); tmp.delete() }
        _instalado.value = MapaInstalado(fecha(archivo), revision)
        ImportacionMapa.Instalado(revision)
    }

    private fun fecha(f: File) = LocalDateTime.ofInstant(Instant.ofEpochMilli(f.lastModified()), ZoneId.systemDefault())
}

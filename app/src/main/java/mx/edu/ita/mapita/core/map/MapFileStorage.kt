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
    /** [publicado]: true si ya está en la nube para todos; false si quedó solo en este teléfono. */
    data class Instalado(val revision: RevisionGeoJson, val publicado: Boolean) : ImportacionMapa
    data class Rechazado(val revision: RevisionGeoJson) : ImportacionMapa
    data object NoLegible : ImportacionMapa
}

/** Sube el mapa a la nube para que lo reciban todos los perfiles (Firestore `mapa/campus`). */
fun interface PublicadorMapa {
    suspend fun publicar(texto: String, version: Long, elementos: Int): Boolean
}

/**
 * Guarda el GeoJSON del campus. Orden de preferencia para dibujar:
 * 1. el último recibido de la nube o subido por el administrador (`filesDir/mapa`);
 * 2. el mapa etiquetado que viene con la app (`assets/mapa/campus_ita.geojson`).
 *
 * Si un archivo no pasa la revisión no se instala y el mapa anterior sigue vigente.
 */
class MapFileStorage(
    private val context: Context,
    private val publicador: PublicadorMapa? = null,
) {
    private companion object {
        const val MAPA_INCLUIDO = "mapa/campus_ita.geojson"
        const val MAX_BYTES_NUBE = 900_000
    }

    private val carpeta: File get() = File(context.filesDir, "mapa").apply { mkdirs() }
    private val archivo: File get() = File(carpeta, "campus_ita.geojson")
    /** Versión (ms) del mapa guardado; evita reinstalar el mismo mapa cada vez que llega de la nube. */
    private val archivoVersion: File get() = File(carpeta, "campus_ita.version")

    private val _instalado = MutableStateFlow<MapaInstalado?>(null)
    val instalado: StateFlow<MapaInstalado?> = _instalado.asStateFlow()

    val versionLocal: Long get() = runCatching { archivoVersion.readText().trim().toLong() }.getOrDefault(0L)

    suspend fun cargar() = withContext(Dispatchers.IO) {
        _instalado.value = archivo.takeIf { it.exists() }?.let {
            MapaInstalado(fecha(it), CampusGeoJson.revisar(it.readText()))
        }
    }

    /** «Subir mapa actualizado» del administrador: se instala aquí y se publica para todos. */
    suspend fun importar(uri: Uri): ImportacionMapa = withContext(Dispatchers.IO) {
        val texto = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        }.getOrNull() ?: return@withContext ImportacionMapa.NoLegible
        val revision = CampusGeoJson.revisar(texto)
        if (!revision.esValido) return@withContext ImportacionMapa.Rechazado(revision)
        val version = System.currentTimeMillis()
        guardar(texto, version, revision)
        val publicado = publicador != null && texto.toByteArray().size <= MAX_BYTES_NUBE &&
            runCatching { publicador.publicar(texto, version, revision.conteo.values.sum()) }.getOrDefault(false)
        ImportacionMapa.Instalado(revision, publicado)
    }

    /**
     * Mapa recibido de la nube. Solo se instala si es más nuevo que el guardado y pasa la revisión
     * (si alguien sube algo dañado, el teléfono conserva el mapa que ya tenía).
     */
    suspend fun recibirDeNube(texto: String, version: Long): Boolean = withContext(Dispatchers.IO) {
        if (version <= versionLocal) return@withContext false
        val revision = CampusGeoJson.revisar(texto)
        if (!revision.esValido) return@withContext false
        guardar(texto, version, revision)
        true
    }

    /** Mapa que se dibuja: el guardado o, si no hay, el que viene con la app. */
    suspend fun leerDatos(): CampusMapaDatos? = withContext(Dispatchers.IO) {
        val texto = archivo.takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrNull() }
            ?: runCatching { context.assets.open(MAPA_INCLUIDO).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()
        texto?.let(CampusMapaDatos::leer)
    }

    private fun guardar(texto: String, version: Long, revision: RevisionGeoJson) {
        // Escritura atómica: primero a un temporal, luego se reemplaza.
        val tmp = File(carpeta, "campus_ita.tmp")
        tmp.writeText(texto)
        tmp.renameTo(archivo) || run { archivo.writeText(texto); tmp.delete() }
        archivoVersion.writeText(version.toString())
        _instalado.value = MapaInstalado(fecha(archivo), revision)
    }

    private fun fecha(f: File) = LocalDateTime.ofInstant(Instant.ofEpochMilli(f.lastModified()), ZoneId.systemDefault())
}

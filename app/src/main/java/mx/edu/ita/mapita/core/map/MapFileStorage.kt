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

/** Modelos 3D listos para dibujar: GeoJSON de prismas e ids de elementos que ya tienen modelo. */
data class CapaModelos(val geojson: String, val ids: Set<String>)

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
 * 2. el mapa etiquetado que viene con la app (`assets/mapa/campus_etiquetado.geojson`).
 * El guardado solo gana si es más nuevo que el incluido ([VERSION_INCLUIDO]): así, al actualizar
 * la app, un mapa viejo descargado antes no tapa al nuevo.
 *
 * Los modelos 3D (`assets/mapa/colocacion_assets.csv` + `assets/mapa/modelos/`) siempre vienen
 * con la app y se colocan sobre los elementos del mapa que se dibuje.
 *
 * Si un archivo no pasa la revisión no se instala y el mapa anterior sigue vigente.
 */
class MapFileStorage(
    private val context: Context,
    private val publicador: PublicadorMapa? = null,
) {
    companion object {
        const val MAPA_INCLUIDO = "mapa/campus_etiquetado.geojson"
        /** Fecha (ms) del mapa incluido en la app: 6 dic 2026, etiquetado completo con rutas y pisos. */
        const val VERSION_INCLUIDO = 1_796_621_221_000L
        private const val MAX_BYTES_NUBE = 900_000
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
        if (version <= maxOf(versionLocal, VERSION_INCLUIDO)) return@withContext false
        val revision = CampusGeoJson.revisar(texto)
        if (!revision.esValido) return@withContext false
        guardar(texto, version, revision)
        true
    }

    /** Mapa que se dibuja: el guardado (si es más nuevo que el incluido) o el que viene con la app. */
    suspend fun leerDatos(): CampusMapaDatos? = withContext(Dispatchers.IO) {
        val texto = archivo.takeIf { it.exists() && versionLocal > VERSION_INCLUIDO }?.let { runCatching { it.readText() }.getOrNull() }
            ?: leerAsset(MAPA_INCLUIDO)
        texto?.let(CampusMapaDatos::leer)
    }

    /**
     * Prismas de los modelos 3D colocados según `colocacion_assets.csv` (GeoJSON para la fuente
     * «modelos») y los ids que ya tienen modelo. null si la app no trae modelos.
     */
    suspend fun leerModelos(datos: CampusMapaDatos): CapaModelos? = withContext(Dispatchers.IO) {
        val colocaciones = leerAsset(ModelosCampus.CSV)?.let(ModelosCampus::leerCsv)
            ?.filter { it.featureId in datos.elementos } ?: return@withContext null
        val modelos = colocaciones.map { it.modelo }.distinct().mapNotNull { id ->
            leerAsset("${ModelosCampus.CARPETA}/$id.json")?.let(ModelosCampus::leerModelo)?.let { id to it }
        }.toMap()
        if (modelos.isEmpty()) return@withContext null
        CapaModelos(ModelosCampus.geojson(colocaciones, modelos, datos::edificioDe), ModelosCampus.conModelo(colocaciones))
    }

    private fun leerAsset(ruta: String): String? =
        runCatching { context.assets.open(ruta).use { it.readBytes().toString(Charsets.UTF_8) } }.getOrNull()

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

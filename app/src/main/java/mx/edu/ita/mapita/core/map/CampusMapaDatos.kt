package mx.edu.ita.mapita.core.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** Actividad de prueba o real ligada a un elemento del mapa. */
data class ActividadMapa(val nombre: String, val horario: String?, val responsable: String?, val datosPrueba: Boolean)

/** Lo que muestra la ficha al tocar un elemento del mapa. */
data class ElementoMapa(
    val id: String,
    val tipo: String,
    val nombre: String?,
    val clave: String?,
    val pisos: Int?,
    val edificio: String?,
    val piso: Int?,
    val accesible: Boolean?,
    val uso: String?,
    val actividades: List<ActividadMapa>,
    /** Punto representativo (dentro del polígono, el punto mismo o el vértice central de una línea). */
    val centro: LonLat? = null,
) {
    /** Nombre en una línea (en el GeoJSON los nombres compuestos llevan «\n» para centrarse en el plano). */
    val titulo: String get() = nombre?.takeIf { it.isNotBlank() }?.replace('\n', ' ') ?: clave ?: id
}

/** Rectángulo que contiene todo el campus (grados WGS 84). */
data class LimitesMapa(val oeste: Double, val sur: Double, val este: Double, val norte: Double)

/** Edificio con su número real de pisos (los botones de piso se generan de 1 a [pisos]). */
data class EdificioMapa(val id: String, val nombre: String, val clave: String?, val pisos: Int, val centro: LonLat)

/** Salón, laboratorio, oficina, baño, pasillo o escalera dentro de un edificio y un piso. */
data class EspacioMapa(
    val id: String,
    val tipo: String,
    val nombre: String,
    val edificio: String,
    val piso: Int,
    /** Pisos donde se ve (las escaleras aparecen en todos los pisos que conectan). */
    val conectaConPisos: List<Int>,
    val anillos: List<List<LonLat>>,
    /** Punto dentro del polígono para el pin y la etiqueta. */
    val centro: LonLat,
    val numeroAula: Int?,
) {
    val titulo: String get() = nombre.replace('\n', ' ')
    fun visibleEnPiso(p: Int) = piso == p || (tipo == "escalera" && p in conectaConPisos)
}

/** Puerta exterior del plantel (`puerta`) o de un edificio/salón (`puerta_interior`). */
data class PuertaMapa(
    val id: String,
    val tipo: String,
    val nombre: String,
    /** Edificio al que pertenece (o el más cercano, si es una puerta del plantel). */
    val edificio: String?,
    val salonId: String?,
    val piso: Int,
    val punto: LonLat,
) {
    val esAccesoDelPlantel: Boolean get() = tipo == "puerta"
}

/** Tramo de la red peatonal (`tipo: ruta`): andador, pasillo interior o escalera. */
data class TramoRuta(
    val id: String,
    val subtipo: String,
    val edificio: String?,
    val piso: Int,
    val conectaConPisos: List<Int>,
    val coords: List<LonLat>,
)

/**
 * GeoJSON del campus listo para dibujar y navegar: el texto (se le pasa tal cual a MapLibre),
 * los elementos por `id` (para la ficha), los edificios con sus pisos, los espacios interiores,
 * las puertas y la red de rutas (para el grafo de [CampusRouter]).
 */
class CampusMapaDatos private constructor(
    val texto: String,
    val elementos: Map<String, ElementoMapa>,
    val limites: LimitesMapa?,
    val edificios: Map<String, EdificioMapa>,
    val espacios: List<EspacioMapa>,
    val puertas: List<PuertaMapa>,
    val tramos: List<TramoRuta>,
) {
    val espaciosPorId: Map<String, EspacioMapa> = espacios.associateBy { it.id }

    /** Edificio al que pertenece un elemento (un aula → su módulo; un edificio → él mismo). */
    fun edificioDe(id: String): String? {
        val e = elementos[id] ?: return null
        return when {
            e.tipo == "edificio" -> e.id
            e.edificio != null && e.edificio in edificios -> e.edificio
            else -> null
        }
    }

    /** Accesos del plantel ordenados por nombre (origen de las rutas). */
    val accesos: List<PuertaMapa> by lazy {
        puertas.filter { it.esAccesoDelPlantel && it.nombre.startsWith("Puerta") }
            .sortedWith(compareBy({ it.nombre.length }, { it.nombre }))
            .ifEmpty { puertas.filter { it.esAccesoDelPlantel } }
    }

    companion object {
        private val TIPOS_INTERIOR = setOf("salon", "laboratorio", "oficina", "bano", "pasillo", "escalera", "muro")

        fun leer(texto: String): CampusMapaDatos? {
            val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrNull() ?: return null
            val features = raiz["features"] as? JsonArray ?: return null
            val elementos = LinkedHashMap<String, ElementoMapa>()
            val edificios = LinkedHashMap<String, EdificioMapa>()
            val espacios = mutableListOf<EspacioMapa>()
            val puertas = mutableListOf<PuertaMapa>()
            val tramos = mutableListOf<TramoRuta>()
            val caja = Caja()
            features.forEach { f ->
                val obj = f as? JsonObject ?: return@forEach
                val geom = obj["geometry"] as? JsonObject
                geom?.get("coordinates")?.let(caja::agregar)
                val p = obj["properties"] as? JsonObject ?: return@forEach
                val id = p.texto("id") ?: return@forEach
                val tipo = p.texto("tipo")?.lowercase().orEmpty()
                elementos[id] = ElementoMapa(
                    id = id,
                    tipo = tipo,
                    nombre = p.textoCrudo("nombre"),
                    clave = p.texto("clave"),
                    pisos = p.entero("pisos"),
                    edificio = p.texto("edificio") ?: p.texto("edificio_cercano")?.takeIf { it != "pendiente" },
                    piso = p.entero("piso"),
                    accesible = (p["accesible"] as? JsonPrimitive)?.booleanOrNull,
                    uso = p.texto("uso_segun_croquis") ?: p.texto("categoria"),
                    actividades = (p["actividades"] as? JsonArray).orEmpty().mapNotNull { a ->
                        val o = a as? JsonObject ?: return@mapNotNull null
                        val nombre = o.texto("nombre") ?: return@mapNotNull null
                        ActividadMapa(nombre, o.texto("horario"), o.texto("responsable"), (o["datos_prueba"] as? JsonPrimitive)?.booleanOrNull == true)
                    },
                )
                val tipoGeom = (geom?.get("type") as? JsonPrimitive)?.contentOrNull
                val coords = geom?.get("coordinates")
                centroDe(tipoGeom, coords)?.let { c -> elementos[id] = elementos.getValue(id).copy(centro = c) }
                when {
                    tipo == "edificio" && tipoGeom == "Polygon" -> {
                        val anillos = anillos(coords) ?: return@forEach
                        edificios[id] = EdificioMapa(
                            id, p.textoCrudo("nombre") ?: id, p.texto("clave"),
                            (p.entero("pisos") ?: 1).coerceAtLeast(1), Geo.puntoInterior(anillos),
                        )
                    }
                    tipo in TIPOS_INTERIOR && tipoGeom == "Polygon" -> {
                        val anillos = anillos(coords) ?: return@forEach
                        val edificio = p.texto("edificio") ?: return@forEach
                        espacios += EspacioMapa(
                            id, tipo, p.textoCrudo("nombre") ?: id, edificio, p.entero("piso") ?: 1,
                            p.enteros("conecta_con_pisos"), anillos, Geo.puntoInterior(anillos), p.entero("numero_aula"),
                        )
                    }
                    (tipo == "puerta" || tipo == "puerta_interior") && tipoGeom == "Point" -> {
                        val punto = punto(coords) ?: return@forEach
                        puertas += PuertaMapa(
                            id, tipo, p.textoCrudo("nombre") ?: id, p.texto("edificio") ?: p.texto("edificio_cercano"),
                            p.texto("salon_id"), p.entero("piso") ?: 1, punto,
                        )
                    }
                    tipo == "ruta" && tipoGeom == "LineString" -> {
                        val linea = (coords as? JsonArray)?.mapNotNull(::punto).orEmpty()
                        if (linea.size >= 2) tramos += TramoRuta(
                            id, p.texto("subtipo") ?: "andador", p.texto("edificio"), p.entero("piso") ?: 1,
                            p.enteros("conecta_con_pisos").ifEmpty { listOf(p.entero("piso") ?: 1) }, linea,
                        )
                    }
                }
            }
            return CampusMapaDatos(texto, elementos, caja.limites(), edificios, espacios, puertas, tramos)
        }

        private fun centroDe(tipoGeom: String?, coords: JsonElement?): LonLat? = when (tipoGeom) {
            "Point" -> punto(coords)
            "LineString" -> (coords as? JsonArray)?.mapNotNull(::punto)?.let { it.getOrNull(it.size / 2) }
            "Polygon" -> anillos(coords)?.let(Geo::puntoInterior)
            "MultiPolygon" -> (coords as? JsonArray)?.firstOrNull()?.let(::anillos)?.let(Geo::puntoInterior)
            else -> null
        }

        private fun punto(e: JsonElement?): LonLat? {
            val a = e as? JsonArray ?: return null
            val lon = (a.getOrNull(0) as? JsonPrimitive)?.doubleOrNull ?: return null
            val lat = (a.getOrNull(1) as? JsonPrimitive)?.doubleOrNull ?: return null
            return LonLat(lon, lat)
        }

        private fun anillos(e: JsonElement?): List<List<LonLat>>? =
            (e as? JsonArray)?.map { anillo -> (anillo as? JsonArray)?.mapNotNull(::punto).orEmpty() }
                ?.filter { it.size >= 4 }?.takeIf { it.isNotEmpty() }

        private fun JsonObject.texto(k: String): String? = textoCrudo(k)?.trim()?.takeIf { it.isNotEmpty() }

        /** Conserva los «\n» de los nombres compuestos. */
        private fun JsonObject.textoCrudo(k: String): String? =
            (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

        private fun JsonObject.entero(k: String): Int? =
            (this[k] as? JsonPrimitive)?.let { it.intOrNull ?: it.doubleOrNull?.toInt() ?: it.contentOrNull?.trim()?.toIntOrNull() }

        private fun JsonObject.enteros(k: String): List<Int> =
            (this[k] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }.orEmpty()
    }

    /** Acumula el rectángulo de todas las coordenadas, sin importar la profundidad del arreglo. */
    private class Caja {
        var oeste = Double.POSITIVE_INFINITY; var sur = Double.POSITIVE_INFINITY
        var este = Double.NEGATIVE_INFINITY; var norte = Double.NEGATIVE_INFINITY

        fun agregar(e: JsonElement) {
            val a = e as? JsonArray ?: return
            val lon = (a.getOrNull(0) as? JsonPrimitive)?.doubleOrNull
            val lat = (a.getOrNull(1) as? JsonPrimitive)?.doubleOrNull
            if (lon != null && lat != null) {
                oeste = minOf(oeste, lon); este = maxOf(este, lon)
                sur = minOf(sur, lat); norte = maxOf(norte, lat)
            } else a.forEach(::agregar)
        }

        fun limites() = if (oeste <= este && sur <= norte) LimitesMapa(oeste, sur, este, norte) else null
    }
}

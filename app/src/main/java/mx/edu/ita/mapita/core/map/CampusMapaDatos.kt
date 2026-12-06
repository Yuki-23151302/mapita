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
) {
    val titulo: String get() = nombre?.takeIf { it.isNotBlank() } ?: clave ?: id
}

/** Rectángulo que contiene todo el campus (grados WGS 84). */
data class LimitesMapa(val oeste: Double, val sur: Double, val este: Double, val norte: Double)

/**
 * GeoJSON del campus listo para dibujar: el texto (se le pasa tal cual a MapLibre),
 * los elementos por `id` (para la ficha) y los límites (para encuadrar la cámara).
 */
class CampusMapaDatos private constructor(
    val texto: String,
    val elementos: Map<String, ElementoMapa>,
    val limites: LimitesMapa?,
) {
    companion object {
        fun leer(texto: String): CampusMapaDatos? {
            val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrNull() ?: return null
            val features = raiz["features"] as? JsonArray ?: return null
            val elementos = LinkedHashMap<String, ElementoMapa>()
            val caja = Caja()
            features.forEach { f ->
                val obj = f as? JsonObject ?: return@forEach
                (obj["geometry"] as? JsonObject)?.get("coordinates")?.let(caja::agregar)
                val p = obj["properties"] as? JsonObject ?: return@forEach
                val id = p.texto("id") ?: return@forEach
                elementos[id] = ElementoMapa(
                    id = id,
                    tipo = p.texto("tipo")?.lowercase().orEmpty(),
                    nombre = p.texto("nombre"),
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
            }
            return CampusMapaDatos(texto, elementos, caja.limites())
        }

        private fun JsonObject.texto(k: String): String? =
            (this[k] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

        private fun JsonObject.entero(k: String): Int? = (this[k] as? JsonPrimitive)?.intOrNull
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

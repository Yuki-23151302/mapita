package mx.edu.ita.mapita.core.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mx.edu.ita.mapita.core.model.CategoriaUbicacion

/** Resultado de revisar un GeoJSON contra el contrato (design-assets/mapa/GEOJSON_CONTRATO.md). */
data class RevisionGeoJson(
    val conteo: Map<String, Int>,
    val errores: List<String>,
    val advertencias: List<String>,
) {
    val esValido: Boolean get() = errores.isEmpty()
    val edificios: Int get() = conteo["edificio"] ?: 0
    val andadores: Int get() = conteo["andador"] ?: 0
}

/**
 * Valida el mapa del campus dibujado en geojson.io antes de usarlo: tipos de
 * elemento, propiedades obligatorias, claves repetidas y edificios sin
 * entrada. No dibuja nada; el renderizador 2.5D vive en la Etapa 4.
 */
object CampusGeoJson {
    private val TIPOS = setOf("campus", "edificio", "area", "andador", "entrada", "poi")
    private val GEOMETRIA = mapOf(
        "campus" to setOf("Polygon", "MultiPolygon"),
        "edificio" to setOf("Polygon", "MultiPolygon"),
        "area" to setOf("Polygon", "MultiPolygon"),
        "andador" to setOf("LineString", "MultiLineString"),
        "entrada" to setOf("Point"),
        "poi" to setOf("Point"),
    )
    private val CATEGORIAS = CategoriaUbicacion.entries.map { it.clave }.toSet() + "jardin"
    private const val MAX_MENSAJES = 20

    fun revisar(texto: String): RevisionGeoJson {
        val errores = mutableListOf<String>()
        val advertencias = mutableListOf<String>()
        val conteo = mutableMapOf<String, Int>()

        val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrElse {
            return RevisionGeoJson(emptyMap(), listOf("El archivo no es un JSON válido. Expórtalo de nuevo desde geojson.io (Save › GeoJSON)."), emptyList())
        }
        if (raiz["type"]?.jsonPrimitive?.contentOrNull != "FeatureCollection") {
            return RevisionGeoJson(emptyMap(), listOf("Se esperaba un «FeatureCollection»."), emptyList())
        }
        val features = (raiz["features"] as? JsonArray) ?: return RevisionGeoJson(emptyMap(), listOf("El archivo no tiene «features»."), emptyList())

        val idsEdificio = mutableSetOf<String>()
        val entradasDe = mutableSetOf<String>()
        features.forEachIndexed { i, f ->
            val obj = f as? JsonObject ?: return@forEachIndexed
            val props = obj["properties"] as? JsonObject ?: JsonObject(emptyMap())
            fun prop(n: String) = props[n]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim()
            val tipo = prop("tipo")?.lowercase()
            val geom = (obj["geometry"] as? JsonObject)?.get("type")?.jsonPrimitive?.contentOrNull
            val ref = prop("id") ?: prop("nombre") ?: "elemento #${i + 1}"

            if (tipo == null || tipo !in TIPOS) {
                errores += "$ref: falta «tipo» o no es válido (${TIPOS.joinToString()})."
                return@forEachIndexed
            }
            conteo[tipo] = (conteo[tipo] ?: 0) + 1
            if (geom !in GEOMETRIA.getValue(tipo)) errores += "$ref: un «$tipo» debe ser ${GEOMETRIA.getValue(tipo).joinToString(" o ")}, no $geom."

            when (tipo) {
                "edificio", "area" -> {
                    val id = prop("id")
                    if (id.isNullOrEmpty()) errores += "Un «$tipo» no tiene «id» (ej. L-2)."
                    else if (tipo == "edificio" && !idsEdificio.add(id.uppercase())) errores += "La clave «$id» está repetida."
                    if (prop("nombre").isNullOrEmpty()) advertencias += "$ref: sin «nombre»; se mostrará la clave."
                    val cat = prop("categoria")?.lowercase()
                    if (cat == null) errores += "$ref: falta «categoria»."
                    else if (cat !in CATEGORIAS) errores += "$ref: la categoría «$cat» no existe."
                    if (tipo == "edificio" && prop("pisos")?.toIntOrNull() == null) advertencias += "$ref: sin «pisos»; se usará 1."
                }
                "entrada" -> prop("edificio")?.uppercase()?.let(entradasDe::add) ?: errores.add("Una «entrada» no indica su «edificio».")
                "poi" -> if (prop("categoria").isNullOrEmpty()) advertencias += "$ref: «poi» sin categoría."
            }
        }
        (idsEdificio - entradasDe).sorted().forEach { advertencias += "El edificio $it no tiene «entrada»: no se podrán trazar rutas hacia él." }
        if ((conteo["campus"] ?: 0) == 0) advertencias += "No hay perímetro «campus»; el mapa no tendrá límites de desplazamiento."
        if ((conteo["andador"] ?: 0) == 0) advertencias += "No hay «andador»: todavía no se podrán calcular rutas."

        return RevisionGeoJson(conteo, errores.take(MAX_MENSAJES), advertencias.take(MAX_MENSAJES))
    }
}

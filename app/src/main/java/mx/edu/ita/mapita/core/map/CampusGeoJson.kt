package mx.edu.ita.mapita.core.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Resultado de revisar un GeoJSON contra el contrato (design-assets/mapa/GEOJSON_CONTRATO.md). */
data class RevisionGeoJson(
    val conteo: Map<String, Int>,
    val errores: List<String>,
    val advertencias: List<String>,
) {
    val esValido: Boolean get() = errores.isEmpty()
    val edificios: Int get() = conteo["edificio"] ?: 0
    val rutas: Int get() = conteo["ruta"] ?: 0
    val puertas: Int get() = conteo["puerta"] ?: 0
    /** Áreas sin volumen: verdes, descanso, estacionamientos, canchas, plazas y zonas de camino. */
    val areas: Int get() = CampusGeoJson.TIPOS_AREA.sumOf { conteo[it] ?: 0 }
    /** Escaleras, rampas y elevadores. */
    val conexiones: Int get() = CampusGeoJson.TIPOS_CONEXION.sumOf { conteo[it] ?: 0 }
}

/**
 * Valida el mapa del campus (formato 2: propiedades `id`, `tipo`, `nombre`, `edificio`, `piso`,
 * `conecta_con_pisos`, `accesible`, `actividades`) antes de instalarlo. No dibuja nada.
 *
 * - **Errores** (el archivo no se instala): JSON inválido, elemento sin `id` o `tipo`,
 *   `id` repetido, geometría vacía o que no corresponde al tipo, propiedades con tipo de dato
 *   incorrecto y escaleras/rampas/elevadores sin edificio o sin los pisos que conectan.
 * - **Advertencias** (se instala, pero falta información): edificios sin `pisos` o sin puerta,
 *   referencias a edificios que no existen, sin rutas o sin límite del plantel.
 */
object CampusGeoJson {
    private val POLIGONO = setOf("Polygon", "MultiPolygon")
    private val LINEA = setOf("LineString", "MultiLineString")

    val TIPOS_AREA = setOf("area_verde", "area_descanso", "estacionamiento", "cancha", "zona_camino", "plaza")
    val TIPOS_CONEXION = setOf("escalera", "rampa", "elevador")
    /** Espacios del plano de cada piso (manual maestro, Parte I). */
    val TIPOS_INTERIOR = setOf("salon", "laboratorio", "oficina", "bano", "pasillo", "muro")

    /** Geometrías permitidas por `tipo`. */
    private val GEOMETRIA: Map<String, Set<String>> = buildMap {
        put("edificio", POLIGONO)
        put("anexo", POLIGONO)
        put("caseta", POLIGONO)
        TIPOS_AREA.forEach { put(it, POLIGONO) }
        put("cuarto", POLIGONO + "Point")
        put("ventana", LINEA + "Point")
        put("puerta", setOf("Point"))
        TIPOS_CONEXION.forEach { put(it, LINEA + POLIGONO + "Point") }
        TIPOS_INTERIOR.forEach { put(it, POLIGONO) }
        put("puerta_interior", setOf("Point"))
        put("ruta", LINEA)
        put("limite", LINEA + POLIGONO)
        put("poi", setOf("Point"))
    }
    val TIPOS: Set<String> get() = GEOMETRIA.keys

    /** Tipos que siempre pertenecen a un edificio y a un piso. */
    private val DENTRO_DE_EDIFICIO = TIPOS_CONEXION + TIPOS_INTERIOR + setOf("cuarto", "ventana", "puerta_interior")
    private const val MAX_MENSAJES = 20
    private const val MAX_NOMBRES = 8

    fun revisar(texto: String): RevisionGeoJson {
        val errores = mutableListOf<String>()
        val advertencias = mutableListOf<String>()
        val conteo = mutableMapOf<String, Int>()

        val raiz = runCatching { Json.parseToJsonElement(texto).jsonObject }.getOrElse {
            return RevisionGeoJson(emptyMap(), listOf("El archivo no es un JSON válido. Expórtalo de nuevo desde geojson.io (Save › GeoJSON)."), emptyList())
        }
        if (raiz["type"]?.texto() != "FeatureCollection") {
            return RevisionGeoJson(emptyMap(), listOf("Se esperaba un «FeatureCollection»."), emptyList())
        }
        val features = (raiz["features"] as? JsonArray) ?: return RevisionGeoJson(emptyMap(), listOf("El archivo no tiene «features»."), emptyList())

        val ids = mutableSetOf<String>()
        val edificios = mutableMapOf<String, Int?>()          // id → pisos
        val referencias = mutableListOf<Pair<String, String>>() // (quién, edificio al que apunta)
        val conPuerta = mutableSetOf<String>()
        val pisosDeConexiones = mutableListOf<Triple<String, String, List<Int>>>()

        features.forEachIndexed { i, f ->
            val obj = f as? JsonObject ?: run { errores += "Elemento #${i + 1}: no es un «Feature»."; return@forEachIndexed }
            val props = obj["properties"] as? JsonObject ?: JsonObject(emptyMap())
            val id = props["id"]?.texto()?.trim().orEmpty()
            val tipo = props["tipo"]?.texto()?.trim()?.lowercase()
            val ref = id.ifEmpty { "Elemento #${i + 1}" }
            val geometria = obj["geometry"] as? JsonObject
            val geom = geometria?.get("type")?.texto()

            if (id.isEmpty()) errores += "$ref: falta «id»."
            else if (!ids.add(id)) errores += "El «id» $id está repetido."
            if (tipo == null || tipo !in GEOMETRIA) {
                errores += "$ref: falta «tipo» o no es válido."
                return@forEachIndexed
            }
            conteo[tipo] = (conteo[tipo] ?: 0) + 1

            if (geometria == null || geom == null || vacia(geometria["coordinates"])) errores += "$ref: no tiene geometría."
            else if (geom !in GEOMETRIA.getValue(tipo)) errores += "$ref: un «$tipo» debe ser ${GEOMETRIA.getValue(tipo).joinToString(" o ")}, no $geom."

            // Tipos de dato de las propiedades comunes
            val piso = props["piso"]
            if (piso != null && piso !is JsonNull && (piso as? JsonPrimitive)?.intOrNull == null) errores += "$ref: «piso» debe ser un número."
            val acc = props["accesible"]
            if (acc != null && acc !is JsonNull && (acc as? JsonPrimitive)?.booleanOrNull == null) errores += "$ref: «accesible» debe ser true, false o null."
            val conecta = props["conecta_con_pisos"]
            val pisosConecta = (conecta as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
            if (conecta != null && conecta !is JsonNull && (pisosConecta == null || pisosConecta.size != (conecta as JsonArray).size)) {
                errores += "$ref: «conecta_con_pisos» debe ser una lista de números, p. ej. [1, 2]."
            }
            val actividades = props["actividades"]
            if (actividades != null && actividades !is JsonNull && actividades !is JsonArray) errores += "$ref: «actividades» debe ser una lista."
            if (actividades is JsonArray && actividades.any { (it as? JsonObject)?.get("nombre")?.texto().isNullOrBlank() }) {
                advertencias += "$ref: hay actividades sin «nombre»."
            }

            val edificio = props["edificio"]?.texto()?.trim()?.takeIf { it.isNotEmpty() }
            val cercano = props["edificio_cercano"]?.texto()?.trim()?.takeIf { it.isNotEmpty() && it != "pendiente" }
            when (tipo) {
                "edificio" -> {
                    if (props["nombre"]?.texto().isNullOrBlank()) advertencias += "$ref: sin «nombre»; se mostrará el id."
                    val pisos = props["pisos"]
                    val n = (pisos as? JsonPrimitive)?.intOrNull
                    if (pisos != null && pisos !is JsonNull && (n == null || n < 1)) errores += "$ref: «pisos» debe ser un número desde 1."
                    if (id.isNotEmpty()) edificios[id] = n
                }
                "puerta" -> (edificio ?: cercano)?.let { conPuerta += it; referencias += ref to it }
                in DENTRO_DE_EDIFICIO -> {
                    if (tipo == "puerta_interior") edificio?.let { conPuerta += it }
                    if (edificio == null) errores += "$ref: un «$tipo» debe indicar su «edificio»."
                    if (piso == null || piso is JsonNull) errores += "$ref: un «$tipo» debe indicar su «piso»."
                    if (tipo in TIPOS_CONEXION) {
                        if (pisosConecta == null || pisosConecta.size < 2) errores += "$ref: «conecta_con_pisos» debe tener al menos dos pisos."
                        if (acc == null || acc is JsonNull) advertencias += "$ref: falta «accesible» (¿se puede usar en silla de ruedas?)."
                        if (edificio != null && pisosConecta != null) pisosDeConexiones += Triple(ref, edificio, pisosConecta)
                    }
                    edificio?.let { referencias += ref to it }
                }
                else -> edificio?.takeIf { it != id }?.let { referencias += ref to it }
            }
        }

        // Revisiones entre elementos
        referencias.filter { (_, e) -> e !in edificios }.forEach { (quien, e) -> advertencias += "$quien: el edificio «$e» no existe en el mapa." }
        pisosDeConexiones.forEach { (quien, e, pisos) ->
            val max = edificios[e] ?: return@forEach
            if (pisos.any { it > max }) advertencias += "$quien: conecta con el piso ${pisos.max()}, pero $e tiene $max piso(s)."
        }
        resumen(edificios.filterValues { it == null }.keys, "sin «pisos» (se usará 1)")?.let(advertencias::add)
        resumen(edificios.keys - conPuerta, "sin «puerta»: todavía no se podrán trazar rutas hacia ellos")?.let(advertencias::add)
        if ((conteo["limite"] ?: 0) == 0) advertencias += "No hay «limite» del plantel; el mapa no tendrá límites de desplazamiento."
        if ((conteo["ruta"] ?: 0) == 0) advertencias += "No hay líneas «ruta»: todavía no se podrán calcular rutas."

        return RevisionGeoJson(conteo, errores.take(MAX_MENSAJES), advertencias.take(MAX_MENSAJES))
    }

    /** Un solo mensaje para muchos edificios (p. ej. «45 edificios sin pisos: A1, A2…»). */
    private fun resumen(ids: Collection<String>, problema: String): String? {
        if (ids.isEmpty()) return null
        val lista = ids.sorted()
        val nombres = lista.take(MAX_NOMBRES).joinToString(", ") + if (lista.size > MAX_NOMBRES) "…" else "."
        return "${lista.size} edificio(s) $problema: $nombres"
    }

    private fun JsonElement.texto(): String? = runCatching { jsonPrimitive.contentOrNull }.getOrNull()

    /** true si no hay ninguna coordenada (geometría vacía que exportan algunos editores). */
    private fun vacia(e: JsonElement?): Boolean = when (e) {
        null, JsonNull -> true
        is JsonArray -> e.isEmpty() || (e.first() is JsonArray && e.all { vacia(it) })
        else -> false
    }
}

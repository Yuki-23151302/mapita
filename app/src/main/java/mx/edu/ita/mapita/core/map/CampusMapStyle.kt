package mx.edu.ita.mapita.core.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Colores del mapa (texto `#RRGGBB`); se derivan del tema claro u oscuro. */
data class ColoresMapa(
    val fondo: String,
    val edificio: String,
    val anexo: String,
    val borde: String,
    val seleccion: String,
    val areaVerde: String = "#7CB66B",
    val descanso: String = "#D35DB0",
    val estacionamiento: String = "#9AA0A6",
    val cancha: String = "#4A90D9",
    val camino: String = "#F2B35A",
    val plaza: String = "#E3CFA0",
    val ruta: String = "#E8590C",
    val puerta: String = "#D6336C",
    val punto: String = "#1C7ED6",
) {
    companion object {
        val CLARO = ColoresMapa(fondo = "#EEF1EC", edificio = "#F4F5F7", anexo = "#DADDE2", borde = "#6B7280", seleccion = "#1B4F9C")
        val OSCURO = ColoresMapa(fondo = "#1E2124", edificio = "#5B6470", anexo = "#454C55", borde = "#9AA3AE", seleccion = "#8DB4F2")
    }
}

/**
 * Estilo de MapLibre 100 % sin conexión: sin teselas ni fuentes descargadas, solo un fondo
 * y el GeoJSON del campus. Los edificios se levantan en 3D con `pisos` × [ALTURA_PISO] m.
 * No usa capas de texto (requieren descargar tipografías): los nombres se ven en la ficha.
 */
object CampusMapStyle {
    const val FUENTE = "campus"
    const val ALTURA_PISO = 3.5
    const val ALTURA_ANEXO = 2.5

    /** Capas que responden al tocar, de la más específica a la más general. */
    val CAPAS_TOCABLES = arrayOf("puertas", "puntos", "edificios", "areas")
    val CAPAS_SELECCION = arrayOf("sel-relleno", "sel-extrusion", "sel-borde")
    private val EDIFICACIONES = listOf("edificio", "anexo", "caseta")

    fun json(geojson: String, c: ColoresMapa): String = buildJsonObject {
        put("version", 8)
        put("name", "mapITA campus")
        put("sources", buildJsonObject {
            put(FUENTE, buildJsonObject {
                put("type", "geojson")
                put("data", Json.parseToJsonElement(geojson))
            })
        })
        put("layers", buildJsonArray {
            add(capa("fondo", "background", filtro = null, paint = mapOf("background-color" to c.fondo)))
            add(
                capa(
                    "areas", "fill", enTipos(CampusGeoJson.TIPOS_AREA),
                    paint = mapOf(
                        "fill-color" to porTipo(
                            c.plaza,
                            "area_verde" to c.areaVerde, "area_descanso" to c.descanso, "estacionamiento" to c.estacionamiento,
                            "cancha" to c.cancha, "zona_camino" to c.camino,
                        ),
                        "fill-opacity" to 0.85,
                    ),
                ),
            )
            add(capa("sel-relleno", "fill", sinSeleccion(), paint = mapOf("fill-color" to c.seleccion, "fill-opacity" to 0.35)))
            add(capa("limite", "line", esTipo("limite"), paint = mapOf("line-color" to c.borde, "line-width" to 2, "line-dasharray" to listOf(3, 2))))
            add(capa("rutas", "line", esTipo("ruta"), paint = mapOf("line-color" to c.ruta, "line-width" to 3, "line-opacity" to 0.9)))
            add(
                capa(
                    "edificios", "fill-extrusion", enTipos(EDIFICACIONES),
                    paint = mapOf(
                        "fill-extrusion-color" to porTipo(c.anexo, "edificio" to c.edificio),
                        "fill-extrusion-height" to altura(),
                        "fill-extrusion-base" to 0,
                        "fill-extrusion-opacity" to 0.92,
                    ),
                ),
            )
            add(
                capa(
                    "sel-extrusion", "fill-extrusion", sinSeleccion(),
                    paint = mapOf("fill-extrusion-color" to c.seleccion, "fill-extrusion-height" to altura(), "fill-extrusion-opacity" to 0.95),
                ),
            )
            add(capa("sel-borde", "line", sinSeleccion(), paint = mapOf("line-color" to c.seleccion, "line-width" to 3)))
            add(
                capa(
                    "puntos", "circle",
                    listOf("all", listOf("==", listOf("geometry-type"), "Point"), listOf("!=", listOf("get", "tipo"), "puerta")),
                    paint = mapOf("circle-radius" to segunZoom(2.5, 6.0), "circle-color" to c.punto, "circle-stroke-width" to 1.5, "circle-stroke-color" to "#FFFFFF"),
                ),
            )
            add(
                capa(
                    "puertas", "circle", esTipo("puerta"),
                    paint = mapOf("circle-radius" to segunZoom(3.0, 8.0), "circle-color" to c.puerta, "circle-stroke-width" to 2, "circle-stroke-color" to "#FFFFFF"),
                ),
            )
        })
    }.toString()

    /** Altura en metros: edificios por pisos (sin dato = 1 piso); anexos y casetas, una planta baja. */
    private fun altura() = listOf(
        "case", listOf("==", listOf("get", "tipo"), "edificio"),
        listOf("*", listOf("coalesce", listOf("get", "pisos"), 1), ALTURA_PISO),
        ALTURA_ANEXO,
    )

    /** Puntos chicos con el campus completo y más grandes al acercarse. */
    private fun segunZoom(lejos: Double, cerca: Double) = listOf("interpolate", listOf("linear"), listOf("zoom"), 15, lejos, 19, cerca)

    private fun esTipo(t: String) = listOf("==", listOf("get", "tipo"), t)
    private fun enTipos(t: Collection<String>) = listOf("in", listOf("get", "tipo"), listOf("literal", t.toList()))
    private fun sinSeleccion() = listOf("==", listOf("get", "id"), "")
    private fun porTipo(otro: String, vararg pares: Pair<String, String>): List<Any> =
        listOf("match", listOf("get", "tipo")) + pares.flatMap { listOf(it.first, it.second) } + otro

    private fun capa(id: String, tipo: String, filtro: Any?, paint: Map<String, Any>) = buildJsonObject {
        put("id", id)
        put("type", tipo)
        if (tipo != "background") put("source", FUENTE)
        filtro?.let { put("filter", aJson(it)) }
        put("paint", JsonObject(paint.mapValues { aJson(it.value) }))
    }

    private fun aJson(v: Any?): JsonElement = when (v) {
        is JsonElement -> v
        is String -> JsonPrimitive(v)
        is Number -> JsonPrimitive(v)
        is Boolean -> JsonPrimitive(v)
        is Collection<*> -> JsonArray(v.map(::aJson))
        else -> error("Valor no soportado en el estilo: $v")
    }
}

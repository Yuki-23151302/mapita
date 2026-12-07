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
    val red: String = "#E8590C",
    val puerta: String = "#D6336C",
    val punto: String = "#1C7ED6",
    val muroInterior: String = "#122738",
) {
    companion object {
        val CLARO = ColoresMapa(fondo = "#EEF1EC", edificio = "#F4F5F7", anexo = "#DADDE2", borde = "#6B7280", seleccion = "#1B4F9C")
        val OSCURO = ColoresMapa(fondo = "#1E2124", edificio = "#5B6470", anexo = "#454C55", borde = "#9AA3AE", seleccion = "#8DB4F2")
    }
}

/**
 * Estilo de MapLibre 100 % sin conexión: sin teselas ni fuentes descargadas, solo un fondo,
 * el GeoJSON del campus y los modelos 3D convertidos a prismas.
 *
 * - Edificios en 3D con `altura_m` o `pisos` × [ALTURA_PISO] m (manual: 4 m por piso); los que tienen
 *   modelo no se extruyen (evita pintar dos veces).
 * - Interiores (Parte III/IV del manual) ocultos hasta abrir el plano de un edificio.
 * - Paleta única de interiores: la de la Parte IV; destino resaltado en [VERDE_DESTINO].
 * - Las etiquetas de texto se dibujan en Compose encima del mapa: las capas de texto de MapLibre
 *   necesitan tipografías descargadas, y el mapa debe verse sin internet.
 */
object CampusMapStyle {
    const val FUENTE = "campus"
    const val FUENTE_MODELOS = "modelos"
    const val FUENTE_RUTA = "ruta-activa-source"
    const val FUENTE_DESTINO = "destino-source"
    const val FUENTE_UBICACION = "mi-ubicacion-source"
    const val ALTURA_PISO = 4.0
    const val ALTURA_ANEXO = 2.5
    const val VERDE_DESTINO = "#7ED4AD"
    const val ICONO_DESTINO = "marker-destino-salon"

    const val CAPA_EDIFICIOS = "capa-edificios-3d"
    const val CAPA_MODELOS = "capa-modelos-3d"
    const val CAPA_INTERIORES = "capa-interiores"
    const val CAPA_BORDES_INTERIORES = "capa-bordes-interiores"
    const val CAPA_PUERTAS_INTERIORES = "capa-puertas-interiores"
    const val CAPA_RUTA = "capa-ruta-activa"
    const val CAPA_DESTINO = "capa-destino"
    const val CAPA_DESTINO_RELLENO = "capa-destino-relleno"
    const val CAPA_UBICACION = "capa-mi-ubicacion"

    /** Filtro que no deja pasar nada. */
    val NADA: List<Any> = listOf("boolean", false)

    /** Capas que responden al tocar, de la más específica a la más general. */
    val CAPAS_TOCABLES = arrayOf(CAPA_INTERIORES, "puertas", "puntos", CAPA_MODELOS, CAPA_EDIFICIOS, "areas")
    val CAPAS_SELECCION = arrayOf("sel-relleno", "sel-borde")
    val EDIFICACIONES = listOf("edificio", "anexo", "caseta")

    fun json(geojson: String, modelos: CapaModelos?, c: ColoresMapa): String = buildJsonObject {
        put("version", 8)
        put("name", "mapITA campus")
        put("sources", buildJsonObject {
            put(FUENTE, fuente(Json.parseToJsonElement(geojson)))
            put(FUENTE_MODELOS, fuente(modelos?.geojson?.let(Json::parseToJsonElement) ?: vacia()))
            put(FUENTE_RUTA, fuente(vacia()))
            put(FUENTE_DESTINO, fuente(vacia()))
            put(FUENTE_UBICACION, fuente(vacia()))
        })
        put("layers", buildJsonArray {
            add(capa("fondo", "background", null, filtro = null, paint = mapOf("background-color" to c.fondo)))
            add(
                capa(
                    "areas", "fill", FUENTE, enTipos(CampusGeoJson.TIPOS_AREA),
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
            add(capa("sel-relleno", "fill", FUENTE, sinSeleccion(), paint = mapOf("fill-color" to c.seleccion, "fill-opacity" to 0.35)))
            add(capa("limite", "line", FUENTE, esTipo("limite"), paint = mapOf("line-color" to c.borde, "line-width" to 2, "line-dasharray" to listOf(3, 2))))
            // Red peatonal: tenue; la ruta calculada se dibuja encima en azul.
            add(
                capa(
                    "rutas", "line", FUENTE, listOf("all", esTipo("ruta"), listOf("==", listOf("get", "piso"), 1)),
                    paint = mapOf("line-color" to c.red, "line-width" to 1.2, "line-opacity" to 0.35),
                ),
            )
            // Plano del piso (Parte III): arranca oculto (filtro NADA) hasta elegir edificio.
            add(
                capa(
                    CAPA_INTERIORES, "fill", FUENTE, NADA,
                    paint = mapOf("fill-color" to colorInteriores(), "fill-opacity" to 0.95),
                ),
            )
            // Salón destino en verde: capa propia filtrada por id (cambiar el color en vivo no es fiable).
            add(capa(CAPA_DESTINO_RELLENO, "fill", FUENTE, NADA, paint = mapOf("fill-color" to VERDE_DESTINO, "fill-opacity" to 1.0)))
            add(capa(CAPA_BORDES_INTERIORES, "line", FUENTE, NADA, paint = mapOf("line-color" to c.muroInterior, "line-width" to 1.5)))
            add(
                capa(
                    CAPA_EDIFICIOS, "fill-extrusion", FUENTE, filtroEdificios(null),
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
                    CAPA_MODELOS, "fill-extrusion", FUENTE_MODELOS, filtroModelos(null),
                    paint = mapOf(
                        "fill-extrusion-color" to listOf("get", "color"),
                        "fill-extrusion-base" to listOf("get", "base"),
                        "fill-extrusion-height" to listOf("get", "altura"),
                        "fill-extrusion-opacity" to 0.95,
                    ),
                ),
            )
            add(capa("sel-borde", "line", FUENTE, sinSeleccion(), paint = mapOf("line-color" to c.seleccion, "line-width" to 3)))
            add(
                capa(
                    CAPA_RUTA, "line", FUENTE_RUTA, filtro = null,
                    paint = mapOf("line-color" to "#1D4ED8", "line-width" to 4.5, "line-dasharray" to listOf(2.0, 1.5)),
                    layout = mapOf("line-cap" to "round", "line-join" to "round"),
                ),
            )
            add(
                capa(
                    CAPA_PUERTAS_INTERIORES, "circle", FUENTE, NADA,
                    paint = mapOf("circle-radius" to 3.5, "circle-color" to c.puerta, "circle-stroke-width" to 1.5, "circle-stroke-color" to "#FFFFFF"),
                ),
            )
            add(
                capa(
                    "puntos", "circle", FUENTE,
                    listOf("all", listOf("==", listOf("geometry-type"), "Point"), enTipos(listOf("poi"))),
                    paint = mapOf("circle-radius" to segunZoom(2.5, 6.0), "circle-color" to c.punto, "circle-stroke-width" to 1.5, "circle-stroke-color" to "#FFFFFF"),
                ),
            )
            add(
                capa(
                    "puertas", "circle", FUENTE, esTipo("puerta"),
                    paint = mapOf("circle-radius" to segunZoom(3.0, 8.0), "circle-color" to c.puerta, "circle-stroke-width" to 2, "circle-stroke-color" to "#FFFFFF"),
                ),
            )
            // Tu ubicación (origen «Mi ubicación»): punto azul con halo.
            add(
                capa(
                    CAPA_UBICACION, "circle", FUENTE_UBICACION, filtro = null,
                    paint = mapOf(
                        "circle-radius" to 8, "circle-color" to "#2563EB",
                        "circle-stroke-width" to 3, "circle-stroke-color" to "#FFFFFF",
                    ),
                ),
            )
            // Pin del salón destino: solo icono (no necesita tipografías).
            add(
                capa(
                    CAPA_DESTINO, "symbol", FUENTE_DESTINO, filtro = null, paint = emptyMap(),
                    layout = mapOf(
                        "icon-image" to ICONO_DESTINO, "icon-size" to 1.25, "icon-anchor" to "bottom",
                        "icon-allow-overlap" to true, "icon-ignore-placement" to true,
                    ),
                ),
            )
        })
    }.toString()

    /** Edificios con extrusión plana: sin modelo 3D propio y sin el edificio cuyo plano está abierto. */
    fun filtroEdificios(activo: String?): List<Any> = listOf(
        "all",
        enTipos(EDIFICACIONES),
        listOf("!", listOf("has", "modelo_id")),
        listOf("!=", listOf("get", "modelo_reemplaza_extrusion"), true),
        listOf("!=", listOf("get", "id"), activo ?: ""),
    )

    /** Al abrir el plano se ocultan los modelos de ese edificio para que el plano se vea. */
    fun filtroModelos(activo: String?): List<Any> = listOf("!=", listOf("get", "edificio"), activo ?: "")

    /**
     * Espacios del edificio y piso activos. Se filtra por la lista de ids visibles (calculada con
     * [EspacioMapa.visibleEnPiso]) para que las escaleras aparezcan en todos los pisos que conectan.
     */
    fun filtroPiso(idsVisibles: Collection<String>): Any =
        if (idsVisibles.isEmpty()) NADA else listOf("in", listOf("get", "id"), listOf("literal", idsVisibles.toList()))

    fun filtroPuertasPiso(edificio: String?, piso: Int): Any = if (edificio == null) NADA else listOf(
        "all", esTipo("puerta_interior"), listOf("==", listOf("get", "edificio"), edificio), listOf("==", listOf("get", "piso"), piso),
    )

    /** Paleta de la Parte IV por tipo de espacio. */
    fun colorInteriores(): List<Any> = listOf(
        "match", listOf("get", "tipo"),
        "salon", "#E5E7EB",
        "laboratorio", "#D1FAE5",
        "oficina", "#FEF3C7",
        "bano", "#E0E7FF",
        "pasillo", "#F8FAFC",
        "escalera", "#FDE68A",
        "muro", "#122738",
        "#E5E7EB",
    )

    fun filtroDestino(destinoId: String?): List<Any> =
        if (destinoId == null) NADA else listOf("==", listOf("get", "id"), destinoId)

    /** Altura en metros: `altura_m` o pisos × 4 m (sin dato = 1 piso); anexos y casetas, una planta baja. */
    private fun altura() = listOf(
        "case", listOf("==", listOf("get", "tipo"), "edificio"),
        listOf("coalesce", listOf("get", "altura_m"), listOf("*", listOf("coalesce", listOf("get", "pisos"), 1), ALTURA_PISO)),
        ALTURA_ANEXO,
    )

    /** Puntos chicos con el campus completo y más grandes al acercarse. */
    private fun segunZoom(lejos: Double, cerca: Double) = listOf("interpolate", listOf("linear"), listOf("zoom"), 15, lejos, 19, cerca)

    private fun esTipo(t: String) = listOf("==", listOf("get", "tipo"), t)
    private fun enTipos(t: Collection<String>) = listOf("in", listOf("get", "tipo"), listOf("literal", t.toList()))
    private fun sinSeleccion() = listOf("==", listOf("get", "id"), "")
    private fun porTipo(otro: String, vararg pares: Pair<String, String>): List<Any> =
        listOf("match", listOf("get", "tipo")) + pares.flatMap { listOf(it.first, it.second) } + otro

    private fun vacia(): JsonElement = buildJsonObject { put("type", "FeatureCollection"); put("features", JsonArray(emptyList())) }
    private fun fuente(datos: JsonElement) = buildJsonObject { put("type", "geojson"); put("data", datos) }

    private fun capa(id: String, tipo: String, fuente: String?, filtro: Any?, paint: Map<String, Any>, layout: Map<String, Any> = emptyMap()) =
        buildJsonObject {
            put("id", id)
            put("type", tipo)
            if (fuente != null) put("source", fuente)
            filtro?.let { put("filter", aJson(it)) }
            if (layout.isNotEmpty()) put("layout", JsonObject(layout.mapValues { aJson(it.value) }))
            put("paint", JsonObject(paint.mapValues { aJson(it.value) }))
        }

    /** Convierte listas/números/textos de Kotlin a JSON (para filtros y expresiones). */
    fun aJson(v: Any?): JsonElement = when (v) {
        is JsonElement -> v
        is String -> JsonPrimitive(v)
        is Number -> JsonPrimitive(v)
        is Boolean -> JsonPrimitive(v)
        is Collection<*> -> JsonArray(v.map(::aJson))
        else -> error("Valor no soportado en el estilo: $v")
    }
}

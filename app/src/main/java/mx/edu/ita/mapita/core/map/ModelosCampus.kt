package mx.edu.ita.mapita.core.map

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.math.cos
import kotlin.math.sin

/** Una fila de `colocacion_assets.csv`. */
data class ColocacionModelo(
    val featureId: String,
    val modelo: String,
    val lon: Double,
    val lat: Double,
    /** Giro antihorario visto desde arriba, norte arriba (0° = eje x del modelo hacia el este). */
    val giroGrados: Double,
    val escalaX: Double,
    val escalaY: Double,
    val escalaZ: Double,
)

/** Caja o prisma de un modelo: huella en metros del modelo (x → este, y → norte), base y techo. */
data class PiezaModelo(val base: Double, val techo: Double, val anillos: List<List<Pair<Double, Double>>>)

data class ModeloPrismas(val id: String, val color: String, val piezas: List<PiezaModelo>)

/**
 * Modelos 3D del campus para MapLibre, sin internet. MapLibre Native no carga glTF (.glb) como
 * capa, así que cada modelo se convirtió (fuera de la app) en sus prismas exactos: la mayoría son
 * cajas, que una `fill-extrusion` con base y altura por elemento dibuja tal cual. Aquí se colocan
 * según el CSV: escala → giro → posición, con la misma convención de ejes que los .glb.
 */
object ModelosCampus {
    const val CSV = "mapa/colocacion_assets.csv"
    const val CARPETA = "mapa/modelos"
    private const val M_POR_GRADO_LAT = 110_574.0
    private const val M_POR_GRADO_LON_ECUADOR = 111_320.0

    fun leerCsv(texto: String): List<ColocacionModelo> {
        val lineas = texto.lineSequence().filter { it.isNotBlank() }.toList()
        if (lineas.isEmpty()) return emptyList()
        val cab = separar(lineas.first()).map { it.trim() }
        fun col(nombre: String) = cab.indexOf(nombre)
        val iId = col("feature_id"); val iMod = col("modelo"); val iLon = col("lon"); val iLat = col("lat")
        val iGiro = col("giro_antihorario_deg"); val iX = col("escala_x"); val iY = col("escala_y"); val iZ = col("escala_z")
        if (listOf(iId, iMod, iLon, iLat, iGiro, iX, iY, iZ).any { it < 0 }) return emptyList()
        return lineas.drop(1).mapNotNull { l ->
            val c = separar(l)
            runCatching {
                ColocacionModelo(
                    c[iId].trim(), c[iMod].trim(), c[iLon].toDouble(), c[iLat].toDouble(), c[iGiro].toDouble(),
                    c[iX].toDouble(), c[iY].toDouble(), c[iZ].toDouble(),
                )
            }.getOrNull()
        }
    }

    /** CSV con comillas dobles (la columna «nota» puede llevar comas). */
    internal fun separar(linea: String): List<String> {
        val out = mutableListOf<String>(); val sb = StringBuilder(); var comillas = false; var i = 0
        while (i < linea.length) {
            val ch = linea[i]
            when {
                ch == '"' && comillas && i + 1 < linea.length && linea[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> comillas = !comillas
                ch == ',' && !comillas -> { out += sb.toString(); sb.clear() }
                ch != '\r' -> sb.append(ch)
            }
            i++
        }
        out += sb.toString()
        return out
    }

    fun leerModelo(texto: String): ModeloPrismas? = runCatching {
        val o = Json.parseToJsonElement(texto).jsonObject
        val piezas = (o["piezas"] as JsonArray).map { p ->
            val po = p.jsonObject
            PiezaModelo(
                (po["base"] as JsonPrimitive).doubleOrNull ?: 0.0,
                (po["techo"] as JsonPrimitive).doubleOrNull ?: 0.0,
                (po["anillos"] as JsonArray).map { anillo ->
                    (anillo as JsonArray).map { v ->
                        val a = v as JsonArray
                        (a[0] as JsonPrimitive).doubleOrNull!! to (a[1] as JsonPrimitive).doubleOrNull!!
                    }
                },
            )
        }
        ModeloPrismas((o["id"] as JsonPrimitive).contentOrNull.orEmpty(), (o["color"] as? JsonPrimitive)?.contentOrNull ?: "#D9D6CF", piezas)
    }.getOrNull()

    /** Lleva un punto del modelo (metros) a lon/lat: escala x/z, giro antihorario y traslado al centro. */
    fun aLonLat(c: ColocacionModelo, x: Double, y: Double): LonLat {
        val ex = x * c.escalaX; val ny = y * c.escalaZ
        val g = Math.toRadians(c.giroGrados)
        val este = ex * cos(g) - ny * sin(g)
        val norte = ex * sin(g) + ny * cos(g)
        val mLon = cos(Math.toRadians(c.lat)) * M_POR_GRADO_LON_ECUADOR
        return LonLat(c.lon + este / mLon, c.lat + norte / M_POR_GRADO_LAT)
    }

    /**
     * FeatureCollection de prismas listo para la fuente «modelos». Cada prisma guarda a qué
     * elemento y edificio pertenece (para tocarlo y para ocultarlo al abrir el plano del edificio).
     */
    fun geojson(
        colocaciones: List<ColocacionModelo>,
        modelos: Map<String, ModeloPrismas>,
        edificioDe: (String) -> String?,
    ): String = buildJsonObject {
        put("type", "FeatureCollection")
        put("features", buildJsonArray {
            colocaciones.forEach { c ->
                val m = modelos[c.modelo] ?: return@forEach
                val edificio = edificioDe(c.featureId) ?: c.featureId
                m.piezas.forEach { p ->
                    add(buildJsonObject {
                        put("type", "Feature")
                        put("properties", buildJsonObject {
                            put("id", c.featureId)
                            put("edificio", edificio)
                            put("modelo", c.modelo)
                            put("base", p.base * c.escalaY)
                            put("altura", p.techo * c.escalaY)
                            put("color", m.color)
                        })
                        put("geometry", buildJsonObject {
                            put("type", "Polygon")
                            put("coordinates", buildJsonArray {
                                p.anillos.forEach { anillo ->
                                    add(buildJsonArray {
                                        anillo.forEach { (x, y) ->
                                            val ll = aLonLat(c, x, y)
                                            add(buildJsonArray { add(JsonPrimitive(ll.lon)); add(JsonPrimitive(ll.lat)) })
                                        }
                                    })
                                }
                            })
                        })
                    })
                }
            }
        })
    }.toString()

    /** Ids con modelo: su extrusión plana se oculta para no pintarlos dos veces. */
    fun conModelo(colocaciones: List<ColocacionModelo>): Set<String> = colocaciones.map { it.featureId }.toSet()
}

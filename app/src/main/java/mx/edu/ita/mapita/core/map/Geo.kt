package mx.edu.ita.mapita.core.map

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Punto geográfico en grados WGS 84. */
data class LonLat(val lon: Double, val lat: Double)

/** Geometría plana para el campus (unos cientos de metros: no hace falta una biblioteca GIS). */
object Geo {
    private const val RADIO_TIERRA_M = 6_371_008.8

    /** Distancia Haversine en metros. */
    fun distanciaMetros(a: LonLat, b: LonLat): Double {
        val f1 = Math.toRadians(a.lat); val f2 = Math.toRadians(b.lat)
        val df = f2 - f1; val dl = Math.toRadians(b.lon - a.lon)
        val h = sin(df / 2).pow(2) + cos(f1) * cos(f2) * sin(dl / 2).pow(2)
        return 2 * RADIO_TIERRA_M * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    /** Punto dentro de un anillo (regla par-impar). */
    fun dentroAnillo(p: LonLat, anillo: List<LonLat>): Boolean {
        var dentro = false
        var j = anillo.lastIndex
        for (i in anillo.indices) {
            val a = anillo[i]; val b = anillo[j]
            if ((a.lat > p.lat) != (b.lat > p.lat) &&
                p.lon < (b.lon - a.lon) * (p.lat - a.lat) / (b.lat - a.lat) + a.lon
            ) dentro = !dentro
            j = i
        }
        return dentro
    }

    /** Dentro del anillo exterior y fuera de los huecos. */
    fun dentro(p: LonLat, anillos: List<List<LonLat>>): Boolean =
        anillos.isNotEmpty() && dentroAnillo(p, anillos[0]) && anillos.drop(1).none { dentroAnillo(p, it) }

    /** Centroide de área del anillo (promedio de vértices si el área es casi cero). */
    fun centroide(anillo: List<LonLat>): LonLat {
        var a = 0.0; var cx = 0.0; var cy = 0.0
        val o = anillo.first()
        for (i in 0 until anillo.size - 1) {
            val x0 = anillo[i].lon - o.lon; val y0 = anillo[i].lat - o.lat
            val x1 = anillo[i + 1].lon - o.lon; val y1 = anillo[i + 1].lat - o.lat
            val c = x0 * y1 - x1 * y0
            a += c; cx += (x0 + x1) * c; cy += (y0 + y1) * c
        }
        if (abs(a) < 1e-14) return LonLat(anillo.map { it.lon }.average(), anillo.map { it.lat }.average())
        return LonLat(o.lon + cx / (3 * a), o.lat + cy / (3 * a))
    }

    /**
     * Punto garantizado dentro del polígono para poner el pin o la etiqueta. El promedio de vértices
     * del manual cae fuera en polígonos cóncavos (L, U); aquí, si el centroide queda fuera, se barre el
     * polígono con líneas horizontales y se toma el centro del tramo interior más ancho.
     */
    fun puntoInterior(anillos: List<List<LonLat>>): LonLat {
        val exterior = anillos.first()
        val c = centroide(exterior)
        if (dentro(c, anillos)) return c
        val minLat = exterior.minOf { it.lat }; val maxLat = exterior.maxOf { it.lat }
        var mejor: Pair<Double, LonLat>? = null
        for (k in 1 until 24) {
            val y = minLat + (maxLat - minLat) * k / 24.0
            val xs = anillos.flatMap { anillo ->
                anillo.zipWithNext().mapNotNull { (a, b) ->
                    if ((a.lat > y) != (b.lat > y)) a.lon + (y - a.lat) * (b.lon - a.lon) / (b.lat - a.lat) else null
                }
            }.sorted()
            for (i in 0 until xs.size - 1 step 2) {
                val ancho = xs[i + 1] - xs[i]
                if (mejor == null || ancho > mejor.first) mejor = ancho to LonLat((xs[i] + xs[i + 1]) / 2, y)
            }
        }
        return mejor?.second ?: c
    }
}

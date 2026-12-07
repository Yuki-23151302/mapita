package mx.edu.ita.mapita.core.map

import java.util.Locale
import java.util.PriorityQueue
import kotlin.math.cos
import kotlin.math.sqrt

/** Nodo del grafo: un vértice de la red en un piso. La clave usa 6 decimales, como el GeoJSON. */
data class NodoRuta(val lon: Double, val lat: Double, val piso: Int, val edificio: String? = null) {
    val key: String get() = clave(lon, lat, piso)
    val punto: LonLat get() = LonLat(lon, lat)

    companion object {
        fun clave(lon: Double, lat: Double, piso: Int) = String.format(Locale.US, "%.6f,%.6f,%d", lon, lat, piso)
    }
}

data class AristaRuta(val destino: NodoRuta, val distanciaMetros: Double, val esEscalera: Boolean = false)

/** Camino óptimo: nodos en orden y metros totales (cada cambio de piso cuenta [CampusRouter.COSTO_PISO_M]). */
data class RutaCalculada(val nodos: List<NodoRuta>, val distanciaMetros: Double) {
    /** Pisos a los que se sube o baja, en orden (vacío si todo es en planta baja). */
    val cambiosDePiso: List<Int>
        get() = nodos.zipWithNext().filter { (a, b) -> a.piso != b.piso }.map { it.second.piso }

    /**
     * Tramos que se ven en [piso] (un MultiLineString): la ruta se corta al cambiar de piso para que
     * en el plano del piso 2 solo se dibuje lo que se camina en el piso 2.
     */
    fun tramosEnPiso(piso: Int): List<List<LonLat>> {
        val tramos = mutableListOf<List<LonLat>>()
        var actual = mutableListOf<LonLat>()
        nodos.forEach { n ->
            if (n.piso == piso) actual += n.punto
            else { if (actual.size >= 2) tramos += actual; actual = mutableListOf() }
        }
        if (actual.size >= 2) tramos += actual
        return tramos
    }
}

/**
 * Grafo peatonal del campus (Parte II del manual), con las funciones que el manual deja sin definir:
 * distancia Haversine, nodo más cercano, A* y reconstrucción del camino. Las escaleras enlazan el
 * mismo punto físico entre TODOS los pisos de `conecta_con_pisos` (no solo 1 ↔ 2).
 */
class CampusRouter(tramos: List<TramoRuta>) {
    private val grafo = HashMap<String, MutableList<AristaRuta>>()
    private val nodos = HashMap<String, NodoRuta>()

    init {
        tramos.forEach { t ->
            for (i in 0 until t.coords.size - 1) {
                val a = NodoRuta(t.coords[i].lon, t.coords[i].lat, t.piso, t.edificio)
                val b = NodoRuta(t.coords[i + 1].lon, t.coords[i + 1].lat, t.piso, t.edificio)
                conectar(a, b, Geo.distanciaMetros(a.punto, b.punto), esEscalera = false)
            }
            if (t.subtipo == "escalera") {
                val p = t.coords.last()
                val pisos = (t.conectaConPisos + t.piso).distinct().sorted()
                pisos.zipWithNext().forEach { (abajo, arriba) ->
                    conectar(
                        NodoRuta(p.lon, p.lat, abajo, t.edificio), NodoRuta(p.lon, p.lat, arriba, t.edificio),
                        COSTO_PISO_M * (arriba - abajo), esEscalera = true,
                    )
                }
            }
        }
    }

    val totalNodos: Int get() = nodos.size

    fun contiene(lon: Double, lat: Double, piso: Int) = NodoRuta.clave(lon, lat, piso) in nodos

    private fun conectar(a: NodoRuta, b: NodoRuta, dist: Double, esEscalera: Boolean) {
        if (a.key == b.key) { nodos.putIfAbsent(a.key, a); return }
        nodos.putIfAbsent(a.key, a); nodos.putIfAbsent(b.key, b)
        grafo.getOrPut(a.key) { mutableListOf() }.add(AristaRuta(nodos.getValue(b.key), dist, esEscalera))
        grafo.getOrPut(b.key) { mutableListOf() }.add(AristaRuta(nodos.getValue(a.key), dist, esEscalera))
    }

    /** Nodo de la red más cercano a [p] en [piso]; null si ese piso no tiene red. */
    fun nodoMasCercano(p: LonLat, piso: Int, edificio: String? = null): NodoRuta? =
        nodos.values.asSequence()
            .filter { it.piso == piso && (edificio == null || piso == 1 || it.edificio == edificio) }
            .minByOrNull { Geo.distanciaMetros(it.punto, p) }

    fun nodo(p: LonLat, piso: Int): NodoRuta? = nodos[NodoRuta.clave(p.lon, p.lat, piso)]

    /**
     * Punto de la red de [piso] más cercano a [p]: la proyección sobre el tramo (arista) más cercano,
     * que puede caer a media calle y no solo en un vértice. [a] y [b] son los extremos de ese tramo.
     */
    fun proyeccionMasCercana(p: LonLat, piso: Int = 1): ProyeccionRed? {
        val mLon = METROS_POR_GRADO_LAT * cos(Math.toRadians(p.lat))
        fun xy(q: LonLat) = (q.lon - p.lon) * mLon to (q.lat - p.lat) * METROS_POR_GRADO_LAT
        var mejor: ProyeccionRed? = null
        grafo.forEach { (k, aristas) ->
            val a = nodos.getValue(k)
            if (a.piso != piso) return@forEach
            aristas.forEach { arista ->
                val b = arista.destino
                if (arista.esEscalera || b.piso != piso || b.key < a.key) return@forEach   // cada tramo una vez
                val (ax, ay) = xy(a.punto)
                val (bx, by) = xy(b.punto)
                val dx = bx - ax
                val dy = by - ay
                val largo2 = dx * dx + dy * dy
                val t = if (largo2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / largo2).coerceIn(0.0, 1.0)
                val px = ax + t * dx
                val py = ay + t * dy
                val d = sqrt(px * px + py * py)
                if (mejor == null || d < mejor!!.distanciaMetros) {
                    val punto = LonLat(p.lon + px / mLon, p.lat + py / METROS_POR_GRADO_LAT)
                    mejor = ProyeccionRed(punto, a, b, d)
                }
            }
        }
        return mejor
    }

    /** A* con heurística Haversine (+ costo mínimo de los pisos que faltan). null si no hay camino. */
    fun calcular(origen: NodoRuta, destino: NodoRuta): RutaCalculada? {
        val inicio = nodos[origen.key] ?: nodoMasCercano(origen.punto, origen.piso) ?: return null
        val meta = nodos[destino.key] ?: nodoMasCercano(destino.punto, destino.piso) ?: return null
        val g = HashMap<String, Double>().apply { put(inicio.key, 0.0) }
        val previo = HashMap<String, String>()
        val cerrados = HashSet<String>()
        fun h(n: NodoRuta) = Geo.distanciaMetros(n.punto, meta.punto) + COSTO_PISO_M * kotlin.math.abs(n.piso - meta.piso)
        val cola = PriorityQueue<Pair<String, Double>>(compareBy { it.second })
        cola.add(inicio.key to h(inicio))
        while (cola.isNotEmpty()) {
            val (actual, _) = cola.poll()!!
            if (actual == meta.key) return RutaCalculada(reconstruirCamino(previo, inicio.key, meta.key), g.getValue(actual))
            if (!cerrados.add(actual)) continue
            val gActual = g.getValue(actual)
            grafo[actual].orEmpty().forEach { arista ->
                val k = arista.destino.key
                val nuevo = gActual + arista.distanciaMetros
                if (nuevo < (g[k] ?: Double.POSITIVE_INFINITY)) {
                    g[k] = nuevo; previo[k] = actual
                    cola.add(k to nuevo + h(arista.destino))
                }
            }
        }
        return null
    }

    private fun reconstruirCamino(previo: Map<String, String>, inicio: String, meta: String): List<NodoRuta> {
        val camino = ArrayDeque<NodoRuta>()
        var k: String? = meta
        while (k != null) {
            camino.addFirst(nodos.getValue(k))
            if (k == inicio) break
            k = previo[k]
        }
        return camino.toList()
    }

    companion object {
        /** Penalización por subir o bajar un piso (equivale a caminar 6 m). */
        const val COSTO_PISO_M = 6.0
        private const val METROS_POR_GRADO_LAT = 111_320.0
    }
}

/** Dónde un punto libre (tu ubicación) se une a la red: [punto] sobre el tramo [a]–[b], a [distanciaMetros]. */
data class ProyeccionRed(val punto: LonLat, val a: NodoRuta, val b: NodoRuta, val distanciaMetros: Double)

/** Resultado de pedir una ruta hacia un salón o edificio. */
sealed interface ResultadoRuta {
    /**
     * [pisoAlcanzado]: false si el edificio no tiene escalera dibujada y hay que subir por cuenta propia.
     * [metrosHastaRed]: desde un punto libre (tu ubicación), lo que hay que caminar hasta el camino más cercano.
     */
    data class Encontrada(val ruta: RutaCalculada, val pisoDestino: Int, val pisoAlcanzado: Boolean, val metrosHastaRed: Double = 0.0) : ResultadoRuta
    data object Inalcanzable : ResultadoRuta
}

/**
 * Flujo de la Parte IV del manual: origen (un acceso del plantel o tu ubicación) → ruta exterior →
 * puerta del edificio → (escalera) → piso del salón, que después se ilumina en el plano.
 *
 * Un origen que no está sobre la red (tu ubicación) se une a ella por el punto más cercano del
 * camino más cercano (proyección sobre el tramo, no solo el vértice); desde ahí sigue A*.
 */
class PlanificadorRutas(private val datos: CampusMapaDatos) {
    val router = CampusRouter(datos.tramos)

    fun hacia(origen: PuertaMapa, edificioId: String, espacio: EspacioMapa?): ResultadoRuta = hacia(origen.punto, edificioId, espacio)

    fun hacia(origen: LonLat, edificioId: String, espacio: EspacioMapa?): ResultadoRuta {
        val piso = espacio?.piso ?: 1
        val centro = espacio?.centro ?: datos.edificios[edificioId]?.centro ?: return ResultadoRuta.Inalcanzable
        // 1) Puerta del propio salón en su piso, si está en la red.
        val puertaSalon = espacio?.let { e ->
            datos.puertas.filter { it.salonId == e.id && it.piso == e.piso }
                .mapNotNull { router.nodo(it.punto, it.piso) }
                .minByOrNull { Geo.distanciaMetros(it.punto, origen) }
        }
        // 2) En pisos altos: el nodo de la red de ese piso (llegada de la escalera) más cercano al salón.
        val enPiso = if (piso > 1) router.nodoMasCercano(centro, piso, edificioId) else null
        // 3) Si no: la puerta del edificio en planta baja más cercana al destino.
        val entrada = datos.puertas.filter { it.edificio == edificioId && it.piso == 1 }
            .mapNotNull { router.nodo(it.punto, 1) }
            .minByOrNull { Geo.distanciaMetros(it.punto, centro) }
        val meta = puertaSalon ?: enPiso ?: entrada ?: router.nodoMasCercano(centro, 1) ?: return ResultadoRuta.Inalcanzable
        return desde(origen, meta, piso)
    }

    /**
     * Ruta a cualquier elemento del mapa: un salón (sube a su piso), un edificio (hasta su puerta)
     * o un lugar al aire libre (cancha, bancas…: hasta el punto de la red más cercano).
     */
    fun haciaElemento(origen: PuertaMapa, elementoId: String): ResultadoRuta = haciaElemento(origen.punto, elementoId)

    fun haciaElemento(origen: LonLat, elementoId: String): ResultadoRuta {
        datos.espaciosPorId[elementoId]?.let { return hacia(origen, it.edificio, it) }
        datos.edificioDe(elementoId)?.takeIf { it == elementoId }?.let { return hacia(origen, it, null) }
        val centro = datos.elementos[elementoId]?.centro ?: return ResultadoRuta.Inalcanzable
        val meta = router.nodoMasCercano(centro, 1) ?: return ResultadoRuta.Inalcanzable
        return desde(origen, meta, 1)
    }

    /**
     * Ruta de [origen] a [meta]. Si el origen es un vértice de la red (un acceso), A* directo. Si no,
     * se proyecta sobre el tramo más cercano y se prueba salir hacia cada extremo de ese tramo; la
     * ruta empieza en el origen, pasa por el punto proyectado y sigue por la red.
     */
    private fun desde(origen: LonLat, meta: NodoRuta, pisoDestino: Int): ResultadoRuta {
        router.nodo(origen, 1)?.let { inicio ->
            val ruta = router.calcular(inicio, meta) ?: return ResultadoRuta.Inalcanzable
            return ResultadoRuta.Encontrada(ruta, pisoDestino, pisoAlcanzado = meta.piso == pisoDestino)
        }
        val p = router.proyeccionMasCercana(origen, 1) ?: return ResultadoRuta.Inalcanzable
        val mejor = listOf(p.a, p.b).mapNotNull { extremo ->
            router.calcular(extremo, meta)?.let { r -> r to Geo.distanciaMetros(p.punto, extremo.punto) + r.distanciaMetros }
        }.minByOrNull { it.second } ?: return ResultadoRuta.Inalcanzable
        val (ruta, total) = mejor
        val inicio = buildList {
            add(NodoRuta(origen.lon, origen.lat, 1))
            if (p.distanciaMetros > 0.5) add(NodoRuta(p.punto.lon, p.punto.lat, 1))
        }
        val completa = RutaCalculada(inicio + ruta.nodos, total + p.distanciaMetros)
        return ResultadoRuta.Encontrada(completa, pisoDestino, pisoAlcanzado = meta.piso == pisoDestino, metrosHastaRed = p.distanciaMetros)
    }
}

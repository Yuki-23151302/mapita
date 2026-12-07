package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.map.BuscadorCampus
import mx.edu.ita.mapita.core.map.CampusMapaDatos
import mx.edu.ita.mapita.core.map.CampusRouter
import mx.edu.ita.mapita.core.map.Geo
import mx.edu.ita.mapita.core.map.LonLat
import mx.edu.ita.mapita.core.map.LugaresMapa
import mx.edu.ita.mapita.core.map.LugaresEvento
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.data.repository.MotorBusqueda
import mx.edu.ita.mapita.core.map.ModelosCampus
import mx.edu.ita.mapita.core.map.NodoRuta
import mx.edu.ita.mapita.core.map.PlanificadorRutas
import mx.edu.ita.mapita.core.map.ResultadoRuta
import mx.edu.ita.mapita.core.map.TramoRuta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Router A*, buscador de salones, geometría y colocación de modelos (Parte IV). */
class CampusRutasTest {
    private fun tramo(id: String, vararg c: Pair<Double, Double>, piso: Int = 1, subtipo: String = "andador", conecta: List<Int> = listOf(piso)) =
        TramoRuta(id, subtipo, "edificio_X", piso, conecta, c.map { LonLat(it.first, it.second) })

    @Test fun `haversine da metros razonables`() {
        // 0.001° de latitud ≈ 111 m.
        val d = Geo.distanciaMetros(LonLat(-102.29, 21.88), LonLat(-102.29, 21.881))
        assertEquals(111.2, d, 0.5)
    }

    @Test fun `punto interior cae dentro de un poligono concavo`() {
        // Una «L»: el promedio de vértices cae fuera.
        val l = listOf(listOf(0.0 to 0.0, 4.0 to 0.0, 4.0 to 1.0, 1.0 to 1.0, 1.0 to 4.0, 0.0 to 4.0, 0.0 to 0.0).map { LonLat(it.first, it.second) })
        val p = Geo.puntoInterior(l)
        assertTrue(Geo.dentro(p, l))
    }

    @Test fun `A estrella elige el camino corto y sube por la escalera`() {
        val r = CampusRouter(
            listOf(
                tramo("ruta_ext_01", -102.0 to 21.0, -102.0 to 21.001, -102.001 to 21.001),
                tramo("ruta_ext_02", -102.0 to 21.0, -102.002 to 21.0, -102.002 to 21.002, -102.001 to 21.001), // rodeo
                tramo("ruta_esc_X_01", -102.001 to 21.001, -102.0011 to 21.001, subtipo = "escalera", conecta = listOf(1, 2, 3)),
                tramo("ruta_p3", -102.0011 to 21.001, -102.0011 to 21.0012, piso = 3),
            ),
        )
        val ruta = r.calcular(NodoRuta(-102.0, 21.0, 1), NodoRuta(-102.0011, 21.0012, 3))!!
        assertEquals(listOf(2, 3), ruta.cambiosDePiso)
        assertTrue("no toma el rodeo", ruta.nodos.none { it.lon == -102.002 })
        assertEquals(1, ruta.tramosEnPiso(3).size)
        assertTrue(ruta.tramosEnPiso(2).isEmpty())
    }

    @Test fun `un punto fuera de la red se une al tramo mas cercano, no solo al vertice`() {
        // Tramo largo este-oeste; el punto queda a la mitad, 0.0001° (~11 m) al norte.
        val r = CampusRouter(listOf(tramo("t", -102.0 to 21.0, -102.002 to 21.0)))
        val p = r.proyeccionMasCercana(LonLat(-102.001, 21.0001))!!
        assertEquals(-102.001, p.punto.lon, 1e-6)
        assertEquals(21.0, p.punto.lat, 1e-6)
        assertEquals(11.1, p.distanciaMetros, 0.5)
    }

    @Test fun `la ruta desde tu ubicacion empieza en ti y entra por el camino mas cercano`() {
        val d = campus() ?: return
        val pl = PlanificadorRutas(d)
        // A 20 m al sur de la puerta 1 (fuera de la red).
        val puerta = d.accesos.first().punto
        val yo = LonLat(puerta.lon, puerta.lat - 0.00018)
        val r = pl.haciaElemento(yo, "salon_A6_134") as ResultadoRuta.Encontrada
        assertEquals(yo, r.ruta.nodos.first().punto)
        assertTrue(r.metrosHastaRed > 0.0)
        // No es más larga que ir a la puerta en línea recta y seguir desde ahí.
        val desdePuerta = pl.haciaElemento(d.accesos.first(), "salon_A6_134") as ResultadoRuta.Encontrada
        assertTrue(r.ruta.distanciaMetros <= desdePuerta.ruta.distanciaMetros + Geo.distanciaMetros(yo, puerta) + 1.0)
    }

    @Test fun `sin conexion no hay ruta`() {
        val r = CampusRouter(listOf(tramo("a", -102.0 to 21.0, -102.0 to 21.001), tramo("b", -102.01 to 21.0, -102.01 to 21.001)))
        assertNull(r.calcular(NodoRuta(-102.0, 21.0, 1), NodoRuta(-102.01, 21.001, 1)))
    }

    @Test fun `lee el CSV de colocacion con comas entre comillas`() {
        val csv = """
            feature_id,modelo,lon,lat,giro_antihorario_deg,escala_x,escala_y,escala_z,confianza,nota
            edificio_A6,salon_blanco,-102.29,21.88,90,1.1,1.0,0.9,alta,"nota, con coma"
            roto,salon_blanco,x,21.88,0,1,1,1,baja,
        """.trimIndent()
        val c = ModelosCampus.leerCsv(csv)
        assertEquals(1, c.size)
        assertEquals("edificio_A6", c.single().featureId)
        // Giro de 90°: el eje x del modelo apunta al norte.
        val p = ModelosCampus.aLonLat(c.single(), 10.0, 0.0)
        assertEquals(-102.29, p.lon, 1e-9)
        assertTrue(p.lat > 21.88)
    }

    private fun campus(): CampusMapaDatos? = listOf("src/main/assets/mapa/campus_etiquetado.geojson", "app/src/main/assets/mapa/campus_etiquetado.geojson")
        .map(::File).firstOrNull { it.exists() }?.readText()?.let(CampusMapaDatos::leer)

    @Test fun `el buscador encuentra aulas por numero, nombre y clave`() {
        val d = campus() ?: return
        val b = BuscadorCampus(d)
        val aula = b.buscar("Aula 34").first()
        assertEquals("edificio_A6", aula.edificioId)
        assertNotNull(aula.espacioId)
        assertEquals(aula.id, b.buscar("aula34").first().id)
        assertTrue(b.buscar("A6").any { it.espacioId == null && it.edificioId == "edificio_A6" })
        assertTrue(b.buscar("zzzz").isEmpty())
    }

    @Test fun `la red del campus lleva de cada acceso a cada edificio`() {
        val d = campus() ?: return
        val p = PlanificadorRutas(d)
        val origen = d.accesos.first()
        val fallas = d.edificios.keys.filter { p.hacia(origen, it, null) !is ResultadoRuta.Encontrada }
        assertTrue("sin ruta: $fallas", fallas.isEmpty())
        // Un salón de planta alta en un edificio con escalera: la ruta sube.
        val alto = d.espacios.firstOrNull { it.tipo == "salon" && it.piso == 2 && d.espacios.any { e -> e.tipo == "escalera" && e.edificio == it.edificio } }
        if (alto != null) {
            val r = p.hacia(origen, alto.edificio, alto) as ResultadoRuta.Encontrada
            assertTrue(r.pisoAlcanzado)
            assertFalse(r.ruta.cambiosDePiso.isEmpty())
        }
    }

    @Test fun `el catalogo de la app se traduce al mapa`() {
        val d = campus() ?: return
        val b = BuscadorCampus(d)
        // Salón dibujado: se ubica por nombre.
        val aula = b.resolver("A-6", "Aula 34")!!
        assertEquals("edificio_A6", aula.edificioId)
        assertNotNull(aula.espacioId)
        // Salón del catálogo que no está en el mapa: queda el edificio, sin salón.
        val a10 = b.resolver("A-10", "Salón 1061")!!
        assertEquals("edificio_A10", a10.edificioId)
        assertNull(a10.espacioId)
        assertNull(b.resolver("ZZ-9", null))
        // Centro de cómputo: el catálogo lo pone en L-1, pero en el mapa está en L10.
        val ccb = b.resolver("L-1", "Centro de cómputo B (CCB)")!!
        assertEquals("salon_L10_102", ccb.espacioId)
        // Y hay ruta hasta la entrada del edificio.
        assertTrue(PlanificadorRutas(d).hacia(d.accesos.first(), a10.edificioId, null) is ResultadoRuta.Encontrada)
    }

    @Test fun `los lugares de los eventos de prueba existen y tienen ruta`() {
        val d = campus() ?: return
        val p = PlanificadorRutas(d)
        val origen = d.accesos.first()
        listOf("salon_L10_102", "lab_L9_101", "poi_bancas_tics", "cancha_D4_01", "edificio_H", "salon_A6_134").forEach { id ->
            assertNotNull(id, d.elementos[id])
            assertTrue("sin ruta a $id", p.haciaElemento(origen, id) is ResultadoRuta.Encontrada)
        }
    }

    @Test fun `el selector de lugar liga cada lugar del mapa a un edificio del catalogo`() {
        val d = campus() ?: return
        val catalogo = listOf("A-6", "L-10", "D-4", "H", "EXP")
        val ops = LugaresEvento.opciones(d, catalogo)
        fun op(id: String) = ops.single { it.elementoId == id }
        assertEquals("A-6", op("salon_A6_134").edificioCatalogo)
        assertEquals("Edificio A6 · Aula 34", op("salon_A6_134").lugar)
        assertEquals("L-10", op("salon_L10_102").edificioCatalogo)
        assertEquals("D-4", op("cancha_D4_01").edificioCatalogo)
        assertEquals("EXP", op("poi_bancas_tics").edificioCatalogo)
        assertTrue(ops.none { d.elementos[it.elementoId]?.tipo in setOf("bano", "ruta", "puerta") })
        assertTrue(LugaresEvento.filtrar(ops, "aula 34").any { it.elementoId == "salon_A6_134" })
        assertTrue(LugaresEvento.filtrar(ops, "futbol").any { it.elementoId == "cancha_D4_01" })
    }

    @Test fun `la barra principal encuentra todo lo que encuentra la barra del mapa`() {
        val d = campus() ?: return
        val catalogo = mx.edu.ita.mapita.data.seed.SeedCampus.edificios.map { it.id }
        val lugares = LugaresMapa.lugares(d) + LugaresMapa.espaciosBuscables(d, catalogo)
        fun busca(q: String) = MotorBusqueda.buscar(q, null, emptyList(), emptyList(), emptyList(), lugares, limite = 1000).map { it.id }
        // Cada salón, laboratorio, oficina y baño dibujado sale buscando su nombre.
        d.espacios.filter { it.tipo in setOf("salon", "laboratorio", "oficina", "bano") }.forEach { e ->
            assertTrue("no encuentra ${e.id} («${e.titulo}»)", e.id in busca(e.titulo))
        }
        // Y por clave corta, número de aula y nombre de edificio.
        assertTrue("salon_A6_134" in busca("A6-134"))
        assertTrue("salon_A6_134" in busca("aula 34"))
        assertTrue("lab_L9_102" in busca("LRB"))
        // Edificios del mapa que no están en el catálogo: se encuentran escribiendo.
        assertTrue("edificio_VIN" in busca("vinculacion"))
        assertTrue("edificio_X" in busca("edificio x"))
        // Con el chip Aulas salen los salones dibujados.
        val aulas = MotorBusqueda.buscar("", CategoriaUbicacion.AULAS, emptyList(), emptyList(), emptyList(), lugares)
        assertEquals(d.espacios.count { it.tipo == "salon" }, aulas.size)
    }

    @Test fun `ninguna categoria del buscador queda vacia`() {
        val d = campus() ?: return
        val lugares = LugaresMapa.lugares(d)
        LugaresMapa.CATEGORIAS.forEach { c -> assertTrue("$c vacía", lugares.any { it.categoria == c }) }
        // Todo lo que es baño (por tipo o por id «bano_…») está en Baños.
        val banos = lugares.filter { it.categoria == CategoriaUbicacion.BANOS }.map { it.id }.toSet()
        d.elementos.values.filter { it.tipo == "bano" || it.id.startsWith("bano") }.forEach { assertTrue(it.id, it.id in banos) }
        // Accesos: las puertas «Puerta …» del plantel.
        val accesos = lugares.filter { it.categoria == CategoriaUbicacion.ACCESO }
        assertEquals(d.accesos.map { it.id }.toSet(), accesos.map { it.id }.toSet())
        assertTrue(lugares.any { it.categoria == CategoriaUbicacion.CAFETERIA && it.id == "edificio_S" })
        assertTrue(lugares.any { it.categoria == CategoriaUbicacion.SERVICIOS && it.id == "edificio_H" })
        // El motor de búsqueda los lista al elegir la categoría y los encuentra por texto.
        val porCategoria = MotorBusqueda.buscar("", CategoriaUbicacion.BANOS, emptyList(), emptyList(), emptyList(), lugares)
        assertEquals(lugares.count { it.categoria == CategoriaUbicacion.BANOS }, porCategoria.size)
        assertTrue(MotorBusqueda.buscar("biblioteca", null, emptyList(), emptyList(), emptyList(), lugares).any { it.id == "edificio_H" })
        assertTrue(MotorBusqueda.buscar("baños", null, emptyList(), emptyList(), emptyList(), lugares).isNotEmpty())
    }
}

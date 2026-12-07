package mx.edu.ita.mapita

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mx.edu.ita.mapita.core.map.CampusGeoJson
import mx.edu.ita.mapita.core.map.CampusMapStyle
import mx.edu.ita.mapita.core.map.CampusMapaDatos
import mx.edu.ita.mapita.core.map.ColoresMapa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Datos y estilo del mapa 3D (lo que no depende de MapLibre). */
class CampusMapaTest {
    private val mini = """
        {"type":"FeatureCollection","features":[
          {"type":"Feature","properties":{"id":"edificio_L2","tipo":"edificio","nombre":"Edificio L2","clave":"L2","pisos":2,
            "actividades":[{"nombre":"Práctica de redes","horario":"Lun 10:00","responsable":"Ing. Pérez","datos_prueba":true},{"horario":"sin nombre"}]},
           "geometry":{"type":"Polygon","coordinates":[[[-102.30,21.90],[-102.29,21.90],[-102.29,21.91],[-102.30,21.90]]]}},
          {"type":"Feature","properties":{"id":"puerta_01","tipo":"puerta","edificio_cercano":"edificio_L2","accesible":true},
           "geometry":{"type":"Point","coordinates":[-102.31,21.89]}}
        ]}
    """.trimIndent()

    @Test fun `lee elementos, actividades y limites`() {
        val d = CampusMapaDatos.leer(mini)!!
        val l2 = d.elementos.getValue("edificio_L2")
        assertEquals("Edificio L2", l2.titulo)
        assertEquals(2, l2.pisos)
        assertEquals(1, l2.actividades.size)
        assertTrue(l2.actividades.single().datosPrueba)
        assertEquals("edificio_L2", d.elementos.getValue("puerta_01").edificio)
        assertEquals(true, d.elementos.getValue("puerta_01").accesible)
        val lim = d.limites!!
        assertEquals(-102.31, lim.oeste, 1e-9); assertEquals(-102.29, lim.este, 1e-9)
        assertEquals(21.89, lim.sur, 1e-9); assertEquals(21.91, lim.norte, 1e-9)
    }

    @Test fun `texto que no es GeoJSON no se dibuja`() {
        assertNull(CampusMapaDatos.leer("hola"))
        assertNull(CampusMapaDatos.leer("""{"type":"FeatureCollection"}"""))
    }

    @Test fun `el estilo es offline y levanta los edificios por pisos`() {
        val estilo = Json.parseToJsonElement(CampusMapStyle.json(mini, null, ColoresMapa.CLARO)).jsonObject
        val fuentes = estilo.getValue("sources").jsonObject
        assertEquals(setOf(CampusMapStyle.FUENTE, CampusMapStyle.FUENTE_MODELOS, CampusMapStyle.FUENTE_RUTA, CampusMapStyle.FUENTE_DESTINO, CampusMapStyle.FUENTE_UBICACION), fuentes.keys)
        assertEquals("geojson", fuentes.getValue(CampusMapStyle.FUENTE).jsonObject.getValue("type").jsonPrimitive.content)
        assertTrue("sin teselas, tipografías ni sprites remotos", listOf("glyphs", "sprite").none { it in estilo })
        val capas = estilo.getValue("layers").jsonArray.map { it.jsonObject }
        val ids = capas.map { it.getValue("id").jsonPrimitive.content }
        (CampusMapStyle.CAPAS_TOCABLES + CampusMapStyle.CAPAS_SELECCION).forEach { assertTrue(it, it in ids) }
        // Único symbol: el pin del destino, solo icono (sin text-field, que exigiría tipografías remotas).
        val simbolos = capas.filter { it.getValue("type").jsonPrimitive.content == "symbol" }
        assertEquals(listOf(CampusMapStyle.CAPA_DESTINO), simbolos.map { it.getValue("id").jsonPrimitive.content })
        assertTrue(simbolos.none { "text-field" in it.toString() })
        val edificios = capas.first { it.getValue("id").jsonPrimitive.content == CampusMapStyle.CAPA_EDIFICIOS }
        assertEquals("fill-extrusion", edificios.getValue("type").jsonPrimitive.content)
        assertTrue("pisos" in edificios.getValue("paint").toString())
    }

    @Test fun `el mapa etiquetado del campus se puede dibujar y es valido`() {
        val archivo = listOf("src/main/assets/mapa/campus_etiquetado.geojson", "app/src/main/assets/mapa/campus_etiquetado.geojson")
            .map(::File).firstOrNull { it.exists() } ?: return
        val texto = archivo.readText()
        val d = CampusMapaDatos.leer(texto)!!
        assertEquals(916, d.elementos.size)
        val l = d.limites!!
        assertTrue("el campus está en Aguascalientes", l.oeste in -102.4..-102.2 && l.norte in 21.8..22.0)
        val r = CampusGeoJson.revisar(texto)
        assertTrue(r.errores.joinToString(), r.esValido)
        assertTrue("hay aulas y escaleras", d.espacios.count { it.tipo == "salon" } > 50 && d.espacios.any { it.tipo == "escalera" })
        assertTrue("hay accesos para iniciar rutas", d.accesos.isNotEmpty())
        CampusMapStyle.json(texto, null, ColoresMapa.OSCURO)
    }
}

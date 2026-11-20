package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.map.CampusGeoJson
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.feature.admin.EventFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Validador del GeoJSON del campus y formulario de eventos del administrador. */
class AdminTest {

    private fun feature(props: String, geom: String, coords: String) =
        """{"type":"Feature","properties":{$props},"geometry":{"type":"$geom","coordinates":$coords}}"""

    private val poligono = "[[[-102.26,21.87],[-102.25,21.87],[-102.25,21.88],[-102.26,21.87]]]"

    private fun coleccion(vararg f: String) = """{"type":"FeatureCollection","features":[${f.joinToString(",")}]}"""

    @Test fun `un mapa minimo valido se acepta con conteos`() {
        val r = CampusGeoJson.revisar(
            coleccion(
                feature(""""tipo":"edificio","id":"L-2","nombre":"Edificio L-2","categoria":"laboratorios","pisos":2""", "Polygon", poligono),
                feature(""""tipo":"entrada","edificio":"L-2"""", "Point", "[-102.26,21.87]"),
                feature(""""tipo":"andador"""", "LineString", "[[-102.26,21.87],[-102.25,21.88]]"),
            ),
        )
        assertTrue(r.errores.toString(), r.esValido)
        assertEquals(1, r.edificios)
        assertEquals(1, r.andadores)
    }

    @Test fun `claves repetidas y categorias invalidas se rechazan`() {
        val r = CampusGeoJson.revisar(
            coleccion(
                feature(""""tipo":"edificio","id":"A-1","categoria":"aulas"""", "Polygon", poligono),
                feature(""""tipo":"edificio","id":"A-1","categoria":"cafeterias"""", "Polygon", poligono),
            ),
        )
        assertFalse(r.esValido)
        assertTrue(r.errores.any { "repetida" in it })
        assertTrue(r.errores.any { "cafeterias" in it })
    }

    @Test fun `un edificio sin entrada genera advertencia, no error`() {
        val r = CampusGeoJson.revisar(coleccion(feature(""""tipo":"edificio","id":"B","categoria":"oficinas","pisos":1""", "Polygon", poligono)))
        assertTrue(r.esValido)
        assertTrue(r.advertencias.any { "B no tiene" in it })
    }

    @Test fun `archivos que no son GeoJSON se rechazan`() {
        assertFalse(CampusGeoJson.revisar("hola").esValido)
        assertFalse(CampusGeoJson.revisar("""{"type":"Feature"}""").esValido)
    }

    @Test fun `el evento exige hora de fin posterior al inicio`() {
        val s = EventFormState(
            titulo = "Taller de Kotlin", categoria = CategoriaEvento.TIC, tipo = "Taller", descripcion = "Aprende Compose desde cero",
            edificio = null, fecha = LocalDate.now().plusDays(1), inicio = LocalTime.of(12, 0), fin = LocalTime.of(10, 0),
        )
        val errores = s.validar()
        assertTrue("fin" in errores)
        assertTrue("edificio" in errores)
    }
}

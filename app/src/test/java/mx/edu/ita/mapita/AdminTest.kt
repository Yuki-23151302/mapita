package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.map.CampusGeoJson
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.feature.admin.EventFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

/** Validador del GeoJSON del campus y formulario de eventos del administrador. */
class AdminTest {

    private fun feature(props: String, geom: String, coords: String) =
        """{"type":"Feature","properties":{$props},"geometry":{"type":"$geom","coordinates":$coords}}"""

    private val poligono = "[[[-102.26,21.87],[-102.25,21.87],[-102.25,21.88],[-102.26,21.87]]]"

    private fun coleccion(vararg f: String) = """{"type":"FeatureCollection","features":[${f.joinToString(",")}]}"""

    private val punto = "[-102.26,21.87]"
    private val linea = "[[-102.26,21.87],[-102.25,21.88]]"

    @Test fun `un mapa minimo valido se acepta con conteos`() {
        val r = CampusGeoJson.revisar(
            coleccion(
                feature(""""id":"edificio_L2","tipo":"edificio","nombre":"Edificio L2","pisos":2,"actividades":[{"nombre":"Práctica"}]""", "Polygon", poligono),
                feature(""""id":"puerta_01","tipo":"puerta","edificio":"edificio_L2","piso":1,"conecta_con_pisos":[1],"accesible":true""", "Point", punto),
                feature(""""id":"esc_L2_01","tipo":"escalera","edificio":"edificio_L2","piso":1,"conecta_con_pisos":[1,2],"accesible":false""", "Point", punto),
                feature(""""id":"ruta_01","tipo":"ruta","accesible":true""", "LineString", linea),
                feature(""""id":"limite_campus","tipo":"limite"""", "LineString", linea),
                feature(""""id":"verde_01","tipo":"area_verde"""", "Polygon", poligono),
            ),
        )
        assertTrue(r.errores.toString(), r.esValido)
        assertTrue(r.advertencias.toString(), r.advertencias.isEmpty())
        assertEquals(1, r.edificios)
        assertEquals(1, r.puertas)
        assertEquals(1, r.rutas)
        assertEquals(1, r.areas)
        assertEquals(1, r.conexiones)
    }

    @Test fun `ids repetidos, tipos invalidos y datos mal escritos se rechazan`() {
        val r = CampusGeoJson.revisar(
            coleccion(
                feature(""""id":"edificio_A1","tipo":"edificio","pisos":"dos"""", "Polygon", poligono),
                feature(""""id":"edificio_A1","tipo":"edificio"""", "Polygon", poligono),
                feature(""""id":"x","tipo":"cafeterias"""", "Polygon", poligono),
                feature(""""id":"p","tipo":"puerta","accesible":"si"""", "Polygon", poligono),
                feature(""""tipo":"ruta"""", "LineString", linea),
            ),
        )
        assertFalse(r.esValido)
        assertTrue(r.errores.any { "repetido" in it })
        assertTrue(r.errores.any { "x:" in it && "tipo" in it })
        assertTrue(r.errores.any { "«pisos»" in it })
        assertTrue(r.errores.any { "debe ser Point" in it })
        assertTrue(r.errores.any { "«accesible»" in it })
        assertTrue(r.errores.any { "falta «id»" in it })
    }

    @Test fun `una escalera necesita edificio y al menos dos pisos`() {
        val r = CampusGeoJson.revisar(
            coleccion(feature(""""id":"esc_01","tipo":"escalera","piso":1,"conecta_con_pisos":[1]""", "Point", punto)),
        )
        assertFalse(r.esValido)
        assertTrue(r.errores.any { "«edificio»" in it })
        assertTrue(r.errores.any { "dos pisos" in it })
    }

    @Test fun `faltantes generan advertencias, no errores`() {
        val r = CampusGeoJson.revisar(
            coleccion(
                feature(""""id":"edificio_B","tipo":"edificio","nombre":"B","pisos":null""", "Polygon", poligono),
                feature(""""id":"esc_B","tipo":"escalera","edificio":"edificio_Z","piso":1,"conecta_con_pisos":[1,2],"accesible":false""", "Point", punto),
            ),
        )
        assertTrue(r.errores.toString(), r.esValido)
        assertTrue(r.advertencias.any { "sin «pisos»" in it })
        assertTrue(r.advertencias.any { "sin «puerta»" in it })
        assertTrue(r.advertencias.any { "edificio_Z" in it && "no existe" in it })
        assertTrue(r.advertencias.any { "«ruta»" in it })
    }

    @Test fun `el mapa etiquetado del campus pasa la revision`() {
        val archivo = listOf("../design-assets/mapa/campus_etiquetado.geojson", "design-assets/mapa/campus_etiquetado.geojson")
            .map(::File).firstOrNull { it.exists() } ?: return
        val r = CampusGeoJson.revisar(archivo.readText())
        assertTrue(r.errores.toString(), r.esValido)
        assertEquals(56, r.edificios)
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

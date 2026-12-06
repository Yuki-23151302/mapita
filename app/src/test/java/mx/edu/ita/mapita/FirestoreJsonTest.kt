package mx.edu.ita.mapita

import mx.edu.ita.mapita.data.remote.firestore.EventoDto
import mx.edu.ita.mapita.data.remote.firestore.FirestoreJson
import mx.edu.ita.mapita.data.remote.firestore.ValoracionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Formato JSON de los documentos de Cloud Firestore (sin Firebase: solo la serialización). */
class FirestoreJsonTest {
    private val evento = EventoDto(
        id = "ev-1", titulo = "Taller de Kotlin", categoria = "TIC", tipo = "Taller",
        descripcion = "Introducción a Compose", edificioId = "L-2", lugar = "Aula 61",
        inicio = "2026-12-10T10:00", fin = "2026-12-10T12:00",
    )

    @Test
    fun `evento ida y vuelta por texto JSON`() {
        val texto = FirestoreJson.aJson(EventoDto.serializer(), evento)
        assertTrue(texto.contains("\"titulo\":\"Taller de Kotlin\""))
        assertEquals(evento, FirestoreJson.desdeJson(EventoDto.serializer(), texto))
    }

    @Test
    fun `evento ida y vuelta por mapa de Firestore`() {
        val mapa = FirestoreJson.aMapa(EventoDto.serializer(), evento)
        assertEquals("L-2", mapa["edificioId"])
        assertEquals(false, mapa.containsKey("imagen")) // los nulos no se escriben
        assertEquals(evento, FirestoreJson.desdeMapa(EventoDto.serializer(), mapa))
    }

    @Test
    fun `los numeros del SDK se leen como enteros`() {
        val mapa = mapOf<String, Any?>(
            "estrellas" to 5L, "comentario" to "Muy útil", "rol" to "ALUMNO",
            "idioma" to "fr", "versionApp" to "1.0", "actualizadoEn" to "2026-12-04T10:00:00Z",
            "campoNuevo" to "ignorado",
        )
        val v = FirestoreJson.desdeMapa(ValoracionDto.serializer(), mapa)
        assertEquals(5, v.estrellas)
        assertEquals("fr", v.idioma)
        assertEquals(mapa - "campoNuevo", FirestoreJson.aMapa(ValoracionDto.serializer(), v))
    }
}

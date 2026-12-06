package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.notifications.Recordatorios
import mx.edu.ita.mapita.data.repository.CodigoLista
import mx.edu.ita.mapita.data.repository.PaseDeListaQr
import mx.edu.ita.mapita.data.repository.RegistroAlumno
import mx.edu.ita.mapita.data.repository.ResultadoRegistro
import mx.edu.ita.mapita.data.remote.firestore.SesionListaDto
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.feature.clases.teacher.filtrarAlumnos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Pase de lista con código QR y recordatorios de clase (lógica pura). */
class PaseDeListaQrTest {

    @Test fun codigoTieneSeisCaracteresSinAmbiguos() {
        repeat(200) {
            val c = PaseDeListaQr.nuevoCodigo()
            assertEquals(PaseDeListaQr.LONGITUD, c.length)
            assertTrue(c.none { it in "01OI" })
        }
    }

    @Test fun qrIdaYVuelta() {
        val codigo = CodigoLista("cls-redes", LocalDate.of(2026, 12, 4), "AB3K9Z", Instant.now(), cupo = 20)
        val leido = PaseDeListaQr.leer(codigo.contenidoQr)
        assertEquals(Triple("cls-redes", LocalDate.of(2026, 12, 4), "AB3K9Z"), leido)
    }

    @Test fun qrAjenoOMalFormadoSeRechaza() {
        assertNull(PaseDeListaQr.leer("https://example.com"))
        assertNull(PaseDeListaQr.leer("mapita:lista:cls:no-es-fecha:ABC123"))
        assertNull(PaseDeListaQr.leer("mapita:lista:cls:2026-12-04"))
    }

    @Test fun codigoEscritoSeNormaliza() {
        assertEquals("AB3K9Z", PaseDeListaQr.normalizar("  ab3 k9z "))
    }

    @Test fun retardoDespuesDeLaTolerancia() {
        val inicio = LocalTime.of(10, 0)
        assertEquals(EstadoAsistencia.PRESENTE, PaseDeListaQr.estadoPorHora(inicio, LocalTime.of(10, 15)))
        assertEquals(EstadoAsistencia.RETARDO, PaseDeListaQr.estadoPorHora(inicio, LocalTime.of(10, 16)))
    }

    @Test fun recordatorioSoloParaClasesProximasDeHoy() {
        val viernes = LocalDateTime.of(2026, 12, 4, 9, 45) // viernes = 5
        fun clase(id: String, dia: Int, hora: LocalTime, estado: EstadoClase = EstadoClase.entries.first()) = Clase(
            id, "Materia $id", "A", "doc", "Docente", Salon("s", "e", "Aula", 1), "Edificio", dia, hora, hora.plusHours(1), estado,
        )
        val clases = listOf(
            clase("ahora", 5, LocalTime.of(10, 0)),
            clase("tarde", 5, LocalTime.of(11, 0)),
            clase("otroDia", 4, LocalTime.of(10, 0)),
            clase("cancelada", 5, LocalTime.of(10, 0), EstadoClase.CANCELADA),
            clase("yaEmpezo", 5, LocalTime.of(9, 0)),
        )
        assertEquals(listOf("ahora"), Recordatorios.proximas(clases, viernes).map { it.id })
    }

    private fun sesion(cupo: Int, usados: Int, expiraMs: Long) =
        SesionListaDto("cls", "doc", "2026-12-04", "AB3K9Z", "", expiraMs, cupo = cupo, usados = usados)

    @Test fun codigoSoloSirveConCupoYVigente() {
        assertEquals(ResultadoRegistro.CODIGO_INVALIDO, PaseDeListaQr.validarSesion(null, 1_000))
        assertEquals(ResultadoRegistro.CODIGO_VENCIDO, PaseDeListaQr.validarSesion(sesion(20, 0, expiraMs = 1_000), 1_000))
        assertEquals(ResultadoRegistro.CUPO_LLENO, PaseDeListaQr.validarSesion(sesion(18, 18, expiraMs = 5_000), 1_000))
        assertNull(PaseDeListaQr.validarSesion(sesion(18, 17, expiraMs = 5_000), 1_000))
    }

    @Test fun buscadorPorNombreSinAcentosOControl() {
        fun r(nombre: String, control: String) = RegistroAlumno(Usuario("id$control", control, nombre, "l$control@x", Rol.ALUMNO, true, null), null)
        val lista = listOf(r("José Emiliano Ruiz Lara", "20150006"), r("Elvia Yuridia Flores Dueñas", "23151302"))
        assertEquals(listOf("20150006"), filtrarAlumnos(lista, "jose ruiz").map { it.alumno.numControl })
        assertEquals(listOf("23151302"), filtrarAlumnos(lista, "2315").map { it.alumno.numControl })
        assertEquals(2, filtrarAlumnos(lista, "  ").size)
    }
}

package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.notifications.AlarmasDeClase
import mx.edu.ita.mapita.core.notifications.Recordatorios
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Recordatorio exacto: N minutos antes de cada clase, en las próximas 24 h. */
class AlarmasDeClaseTest {
    private val viernes = LocalDateTime.of(2026, 12, 4, 9, 45) // viernes = 5

    private fun clase(id: String, dia: Int, hora: LocalTime, estado: EstadoClase = EstadoClase.PROGRAMADA) = Clase(
        id, "Materia $id", "A", "doc", "Docente", Salon("s", "e", "Aula", 1), "Edificio", dia, hora, hora.plusHours(1), estado,
    )

    @Test fun `suena justo los minutos elegidos antes de la clase`() {
        val a = AlarmasDeClase.calcular(listOf(clase("redes", 5, LocalTime.of(11, 0))), viernes, 10).single()
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 50), a.disparo)
        assertEquals("redes_2026-12-04", a.clave)
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 45), AlarmasDeClase.calcular(listOf(clase("redes", 5, LocalTime.of(11, 0))), viernes, 15).single().disparo)
    }

    @Test fun `solo las proximas 24 horas y no las que ya pasaron`() {
        val clases = listOf(
            clase("yaPaso", 5, LocalTime.of(9, 50)),       // aviso 9:40 < 9:45
            clase("hoy", 5, LocalTime.of(13, 0)),
            clase("manana", 6, LocalTime.of(8, 0)),         // sábado 7:50
            clase("mananaTarde", 6, LocalTime.of(10, 0)),   // 9:50 del sábado: pasa de 24 h
            clase("lunes", 1, LocalTime.of(8, 0)),
        )
        assertEquals(listOf("hoy", "manana"), AlarmasDeClase.calcular(clases, viernes, 10).map { it.claseId })
    }

    @Test fun `una clase cancelada hoy no suena, pero la de la proxima semana si`() {
        val sabado = LocalDateTime.of(2026, 12, 5, 7, 0)
        val cancelada = clase("cancelada", 6, LocalTime.of(9, 0), EstadoClase.CANCELADA)
        assertEquals(emptyList<Any>(), AlarmasDeClase.calcular(listOf(cancelada), sabado, 10))
        val viernesNoche = LocalDateTime.of(2026, 12, 4, 20, 0)
        assertEquals(LocalDate.of(2026, 12, 5), AlarmasDeClase.calcular(listOf(cancelada), viernesNoche, 10).single().fecha)
    }

    @Test fun `el respaldo periodico respeta los minutos de Ajustes`() {
        val clases = listOf(clase("en12", 5, LocalTime.of(9, 57)), clase("en8", 5, LocalTime.of(9, 53)))
        assertEquals(listOf("en8"), Recordatorios.proximas(clases, viernes, 10).map { it.id })
        assertEquals(listOf("en12", "en8"), Recordatorios.proximas(clases, viernes, 15).map { it.id })
    }
}

package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.notifications.Diferencias
import mx.edu.ita.mapita.data.repository.Preferencias
import mx.edu.ita.mapita.data.repository.TipoAviso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Detección de cambios que generan avisos y preferencias por defecto. */
class NotificationsTest {

    @Test fun `solo avisa de estados que cambiaron, no de reportes nuevos`() {
        val antes = mapOf("r1" to "PENDIENTE", "r2" to "EN_REVISION")
        val despues = mapOf("r1" to "EN_REVISION", "r2" to "EN_REVISION", "r3" to "PENDIENTE")
        assertEquals(listOf("r1"), Diferencias.cambiados(antes, despues))
    }

    @Test fun `avisos de cambio de salon nuevos`() {
        assertEquals(setOf(3L), Diferencias.nuevos(setOf(1L, 2L), setOf(1L, 2L, 3L)))
        assertTrue(Diferencias.nuevos(setOf(1L), setOf(1L)).isEmpty())
    }

    @Test fun `todos los avisos inician activados y se pueden apagar por tipo`() {
        val p = Preferencias()
        assertTrue(TipoAviso.entries.all(p::avisoActivo))
        val sinEventos = p.copy(avisos = p.avisos + (TipoAviso.EVENTOS to false))
        assertFalse(sinEventos.avisoActivo(TipoAviso.EVENTOS))
        assertTrue(sinEventos.avisoActivo(TipoAviso.HORARIO))
    }
}

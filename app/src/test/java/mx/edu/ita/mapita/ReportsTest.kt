package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Reporte
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.data.repository.ReportRepository
import mx.edu.ita.mapita.feature.reports.AlcanceReporte
import mx.edu.ita.mapita.feature.reports.FiltroReporte
import mx.edu.ita.mapita.feature.reports.OpcionArea
import mx.edu.ita.mapita.feature.reports.ReportFormState
import mx.edu.ita.mapita.feature.reports.ReportsUiState
import mx.edu.ita.mapita.feature.reports.ReportFormState.Campo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Reportes de incidencias: validación (CP-10, CP-11), ciclo de vida y filtros. */
class ReportsTest {
    private val edificio = Edificio("L-1", "Edificio L-1", CategoriaUbicacion.LABORATORIOS, 2, null, null, null)
    private val salon = Salon("L-1-CCB", "L-1", "Centro de cómputo B", 0)

    private val completo = ReportFormState(
        tipo = TipoIncidencia.CLIMA, edificio = edificio, piso = 0, area = OpcionArea(salon),
        descripcion = "El aire acondicionado no enciende",
    )

    @Test fun `un reporte completo no tiene errores (CP-10)`() {
        assertTrue(completo.validar().isEmpty())
    }

    @Test fun `sin descripcion se marca el campo obligatorio (CP-11)`() {
        val errores = completo.copy(descripcion = "  ").validar()
        assertEquals(setOf(Campo.DESCRIPCION), errores.keys)
    }

    @Test fun `otra area exige escribirla`() {
        val s = completo.copy(area = OpcionArea(null), areaLibre = "")
        assertTrue(Campo.AREA in s.validar())
        assertTrue(s.copy(areaLibre = "Pasillo norte").validar().isEmpty())
    }

    @Test fun `formulario vacio marca todos los obligatorios`() {
        assertEquals(setOf(Campo.TIPO, Campo.EDIFICIO, Campo.AREA, Campo.DESCRIPCION), ReportFormState().validar().keys)
    }

    @Test fun `ciclo de vida del ticket (Figura 22)`() {
        assertEquals(listOf(EstadoReporte.EN_REVISION, EstadoReporte.RECHAZADO), ReportRepository.siguientesEstados(EstadoReporte.PENDIENTE))
        assertEquals(listOf(EstadoReporte.RESUELTO), ReportRepository.siguientesEstados(EstadoReporte.EN_REPARACION))
        assertTrue(ReportRepository.siguientesEstados(EstadoReporte.RESUELTO).isEmpty())
    }

    @Test fun `el filtro En revision incluye los que estan en reparacion`() {
        val r = Reporte("r", "a", "A", TipoIncidencia.OTRO, "L-1", "L-1", 0, "x", "y", emptyList(), EstadoReporte.EN_REPARACION, LocalDateTime.now(), true)
        assertTrue(FiltroReporte.EN_REVISION.incluye(r))
        assertFalse(FiltroReporte.PENDIENTES.incluye(r))
    }

    @Test fun `la bandeja muestra los reportes de todos o solo los propios`() {
        fun rep(id: String, autor: String, estado: EstadoReporte) =
            Reporte(id, autor, autor, TipoIncidencia.OTRO, "L-1", "L-1", 0, "x", "y", emptyList(), estado, LocalDateTime.now(), true)
        val lista = listOf(rep("1", "yo", EstadoReporte.PENDIENTE), rep("2", "otro", EstadoReporte.RESUELTO), rep("3", "otro", EstadoReporte.PENDIENTE))
        val todos = ReportsUiState(cargando = false, usuarioId = "yo", lista = lista)
        assertEquals(listOf("1", "2", "3"), todos.visibles.map { it.id })
        assertEquals(2, todos.conteo(FiltroReporte.PENDIENTES))

        val mios = todos.copy(alcance = AlcanceReporte.MIOS)
        assertEquals(listOf("1"), mios.visibles.map { it.id })
        assertEquals(0, mios.conteo(FiltroReporte.RESUELTOS))
    }
}

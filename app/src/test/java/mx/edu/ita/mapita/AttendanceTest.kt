package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.NivelAsistencia
import mx.edu.ita.mapita.core.model.ResumenMateria
import mx.edu.ita.mapita.core.ui.Formatos
import org.junit.Assert.assertEquals
import org.junit.Test

/** Cálculo del porcentaje de asistencia (pestaña «Resumen»). */
class AttendanceTest {

    @Test fun `retardos y justificadas cuentan como asistencia`() {
        val r = ResumenMateria("Cálculo", total = 10, presentes = 6, retardos = 2, ausencias = 1, justificadas = 1)
        assertEquals(90, r.porcentaje)
    }

    @Test fun `sin registros se considera 100 por ciento`() {
        assertEquals(100, ResumenMateria("POO", 0, 0, 0, 0, 0).porcentaje)
    }

    @Test fun `niveles de asistencia segun el umbral de 80`() {
        assertEquals(NivelAsistencia.BUENA, NivelAsistencia.de(95))
        assertEquals(NivelAsistencia.EN_RIESGO, NivelAsistencia.de(85))
        assertEquals(NivelAsistencia.CRITICA, NivelAsistencia.de(79))
    }

    @Test fun `nombre del piso en lenguaje claro`() {
        assertEquals("Planta baja", Formatos.piso(0))
        assertEquals("Piso 2", Formatos.piso(2))
    }
}

/** Contador «Registrados» del pase de lista (CP-09). */
class PaseDeListaTest {
    private fun alumno(id: String) = mx.edu.ita.mapita.data.repository.RegistroAlumno(
        mx.edu.ita.mapita.core.model.Usuario(id, id, "Alumno $id", "$id@x", mx.edu.ita.mapita.core.model.Rol.ALUMNO, true),
        null,
    )

    @Test fun `el contador suma lo guardado y lo marcado sin duplicar`() {
        val guardado = alumno("a").copy(estado = mx.edu.ita.mapita.core.model.EstadoAsistencia.PRESENTE)
        val s = mx.edu.ita.mapita.feature.clases.teacher.AttendanceUiState(
            alumnos = listOf(guardado, alumno("b"), alumno("c")),
            cambios = mapOf(
                "a" to mx.edu.ita.mapita.core.model.EstadoAsistencia.PRESENTE,
                "b" to mx.edu.ita.mapita.core.model.EstadoAsistencia.RETARDO,
            ),
        )
        assertEquals(3, s.total)
        assertEquals(2, s.registrados)
        assertEquals(1, s.faltanPorRegistrar)
        assertEquals(true, s.hayCambios)
    }

    @Test fun `marcar el mismo estado que ya estaba guardado no cuenta como cambio`() {
        val guardado = alumno("a").copy(estado = mx.edu.ita.mapita.core.model.EstadoAsistencia.AUSENTE)
        val s = mx.edu.ita.mapita.feature.clases.teacher.AttendanceUiState(
            alumnos = listOf(guardado),
            cambios = mapOf("a" to mx.edu.ita.mapita.core.model.EstadoAsistencia.AUSENTE),
        )
        assertEquals(false, s.hayCambios)
    }
}

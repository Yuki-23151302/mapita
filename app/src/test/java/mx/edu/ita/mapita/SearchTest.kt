package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.data.repository.MotorBusqueda
import mx.edu.ita.mapita.data.repository.TipoResultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Buscador tolerante (RF-04, CP-04). */
class SearchTest {
    private fun ed(id: String, cat: CategoriaUbicacion, alias: List<String> = emptyList()) =
        Edificio(id, "Edificio $id", cat, 2, null, null, null, alias)

    private val edificios = listOf(ed("L-2", CategoriaUbicacion.LABORATORIOS), ed("L-12", CategoriaUbicacion.LABORATORIOS), ed("A-1", CategoriaUbicacion.AULAS, listOf("Aulas norte")))
    private val salones = listOf(Salon("L-1-CCB", "L-1", "Centro de cómputo B", 0))

    @Test fun `ignora acentos, mayusculas y guiones`() {
        assertEquals("centrodecomputob", MotorBusqueda.normalizar("Centro de Cómputo-B"))
        val r = MotorBusqueda.buscar("computo", null, edificios, salones, emptyList())
        assertEquals(TipoResultado.SALON, r.single().tipo)
    }

    @Test fun `L2 encuentra primero el edificio L-2 (CP-04)`() {
        val r = MotorBusqueda.buscar("l2", null, edificios, salones, emptyList())
        assertEquals("L-2", r.first().id)
    }

    @Test fun `busca tambien por alias`() {
        assertEquals("A-1", MotorBusqueda.buscar("norte", null, edificios, salones, emptyList()).single().id)
    }

    @Test fun `la categoria sola lista sus edificios`() {
        val r = MotorBusqueda.buscar("", CategoriaUbicacion.AULAS, edificios, salones, emptyList())
        assertEquals(listOf("A-1"), r.map { it.id })
    }

    @Test fun `sin texto ni categoria no hay sugerencias`() {
        assertTrue(MotorBusqueda.buscar("  ", null, edificios, salones, emptyList()).isEmpty())
    }
}

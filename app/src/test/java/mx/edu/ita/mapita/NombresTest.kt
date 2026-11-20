package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.ui.Nombres
import org.junit.Assert.assertEquals
import org.junit.Test

class NombresTest {
    @Test
    fun `el saludo omite el grado academico`() {
        assertEquals("Fernando", Nombres.corto("M.C. Fernando Robles Casillas"))
        assertEquals("Ricardo", Nombres.corto("Doc. Ricardo Mendoza González"))
        assertEquals("Elvia", Nombres.corto("Elvia Yuridia Flores Dueñas"))
        assertEquals("Coordinación", Nombres.corto("Coordinación mapITA"))
    }

    @Test
    fun `las iniciales omiten el grado academico`() {
        assertEquals("HJ", Nombres.iniciales("Dr. Héctor Jesús Macías Figueroa"))
        assertEquals("NM", Nombres.iniciales("Natalia Macías Puentes"))
    }
}

package mx.edu.ita.mapita

import mx.edu.ita.mapita.feature.auth.register.CampoRegistro
import mx.edu.ita.mapita.feature.auth.register.RegisterUiState
import mx.edu.ita.mapita.feature.auth.register.ValidacionRegistro
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterTest {
    private val valido = RegisterUiState(
        numControl = "23151302",
        nombre = "Ana López",
        correo = "l23151302@aguascalientes.tecnm.mx",
        password = "prueba123",
        confirmar = "prueba123",
        aceptaTerminos = true,
    )

    @Test
    fun `un registro completo no tiene errores`() {
        assertTrue(ValidacionRegistro.validar(valido).isEmpty())
    }

    @Test
    fun `cada campo invalido marca su error`() {
        val e = ValidacionRegistro.validar(
            valido.copy(numControl = "123", nombre = "Ana", correo = "ana@gmail.com", password = "corta", confirmar = "otra", aceptaTerminos = false),
        )
        assertEquals(
            setOf(CampoRegistro.CONTROL, CampoRegistro.NOMBRE, CampoRegistro.CORREO, CampoRegistro.PASSWORD, CampoRegistro.CONFIRMAR, CampoRegistro.TERMINOS),
            e.keys,
        )
        assertEquals(R.string.login_err_control_format, e[CampoRegistro.CONTROL])
        assertEquals(R.string.rec_err_domain, e[CampoRegistro.CORREO])
    }

    @Test
    fun `la contrasena necesita letras y numeros`() {
        val e = ValidacionRegistro.validar(valido.copy(password = "soloLetras", confirmar = "soloLetras"))
        assertEquals(setOf(CampoRegistro.PASSWORD), e.keys)
    }
}

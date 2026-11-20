package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Permiso
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.tiene
import mx.edu.ita.mapita.core.security.PasswordHasher
import mx.edu.ita.mapita.feature.auth.recover.validarCorreoInstitucional
import mx.edu.ita.mapita.navigation.TopLevelDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

/** Matriz RBAC (Tabla 7), barra inferior por rol y validaciones de acceso. */
class AccessControlTest {

    @Test fun `la matriz de permisos coincide con la Tabla 7`() {
        assertTrue(Rol.entries.all { it.tiene(Permiso.VER_MAPA) && it.tiene(Permiso.VER_EVENTOS) })
        assertTrue(Rol.ALUMNO.tiene(Permiso.SOLICITAR_JUSTIFICANTE))
        assertFalse(Rol.MAESTRO.tiene(Permiso.SOLICITAR_JUSTIFICANTE))
        assertTrue(Rol.MAESTRO.tiene(Permiso.GESTIONAR_CLASES))
        assertFalse(Rol.INVITADO.tiene(Permiso.CREAR_REPORTE))
        assertTrue(Rol.ADMINISTRADOR.tiene(Permiso.ATENDER_REPORTES))
        assertFalse(Rol.ALUMNO.tiene(Permiso.ATENDER_REPORTES))
    }

    @Test fun `cada rol tiene entre 3 y 5 destinos y siempre Inicio y Perfil`() {
        Rol.entries.forEach { rol ->
            val destinos = TopLevelDestination.para(rol)
            assertTrue(destinos.size in 3..5)
            assertEquals(TopLevelDestination.INICIO, destinos.first())
            assertEquals(TopLevelDestination.PERFIL, destinos.last())
        }
        assertTrue(TopLevelDestination.PANEL in TopLevelDestination.para(Rol.ADMINISTRADOR))
        assertFalse(TopLevelDestination.PANEL in TopLevelDestination.para(Rol.ALUMNO))
    }

    @Test fun `el invitado ve Clases y Reportes bloqueadas (CP-03)`() {
        assertTrue(TopLevelDestination.CLASES.bloqueadaPara(Rol.INVITADO))
        assertTrue(TopLevelDestination.REPORTES.bloqueadaPara(Rol.INVITADO))
        assertFalse(TopLevelDestination.EVENTOS.bloqueadaPara(Rol.INVITADO))
        assertFalse(TopLevelDestination.CLASES.bloqueadaPara(Rol.ALUMNO))
    }

    @Test fun `el hash verifica la contraseña correcta y rechaza la incorrecta`() {
        val sal = PasswordHasher.nuevaSal()
        val hash = PasswordHasher.hash("secreta", sal)
        assertTrue(PasswordHasher.verificar("secreta", sal, hash))
        assertFalse(PasswordHasher.verificar("Secreta", sal, hash))
    }

    @Test fun `solo se acepta el correo institucional`() {
        assertNull(validarCorreoInstitucional("l20150001@aguascalientes.tecnm.mx"))
        assertNotNull(validarCorreoInstitucional(""))
        assertNotNull(validarCorreoInstitucional("alumno@gmail.com"))
        assertNotNull(validarCorreoInstitucional("@aguascalientes.tecnm.mx"))
    }

    @Test fun `abierto o cerrado se calcula por horario salvo que el admin lo fuerce`() {
        val e = Edificio("L-2", "Edificio L-2", CategoriaUbicacion.LABORATORIOS, 2, LocalTime.of(7, 0), LocalTime.of(21, 0), null)
        assertTrue(e.estaAbierto(LocalTime.of(9, 0)))
        assertFalse(e.estaAbierto(LocalTime.of(22, 0)))
        assertFalse(e.copy(abiertoManual = false).estaAbierto(LocalTime.of(9, 0)))
    }
}

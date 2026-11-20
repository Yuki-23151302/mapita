package mx.edu.ita.mapita.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.ui.graphics.vector.ImageVector
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.model.Rol

/** Secciones principales de la barra inferior (Material: 3–5 destinos). */
enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    INICIO(InicioRoute, R.string.nav_inicio, Icons.Outlined.Map, Icons.Filled.Map),
    PANEL(PanelRoute, R.string.nav_panel, Icons.Outlined.Dashboard, Icons.Filled.Dashboard),
    REPORTES(ReportesRoute, R.string.nav_reportes, Icons.Outlined.ReportProblem, Icons.Filled.ReportProblem),
    CLASES(ClasesRoute, R.string.nav_clases, Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    EVENTOS(EventosRoute, R.string.nav_eventos, Icons.Outlined.Event, Icons.Filled.Event),
    PERFIL(PerfilRoute, R.string.nav_perfil, Icons.Outlined.Person, Icons.Filled.Person),
    ;

    /** El invitado ve la sección pero debe iniciar sesión para usarla (CP-03). */
    fun bloqueadaPara(rol: Rol): Boolean = rol == Rol.INVITADO && (this == CLASES || this == REPORTES)

    companion object {
        /**
         * Barra inferior por rol. Alumno, maestro e invitado comparten la del
         * prototipo; el administrador cambia «Clases» por «Panel».
         */
        fun para(rol: Rol): List<TopLevelDestination> = when (rol) {
            Rol.ADMINISTRADOR -> listOf(INICIO, PANEL, REPORTES, EVENTOS, PERFIL)
            else -> listOf(INICIO, REPORTES, CLASES, EVENTOS, PERFIL)
        }
    }
}

package mx.edu.ita.mapita.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.TeacherRepository
import java.time.LocalDate
import java.time.LocalDateTime

/** Próximas clases para el carrusel de Inicio y el día al que corresponden. */
data class ProximasClases(val dia: LocalDate?, val clases: List<Clase>)

class HomeViewModel(
    repository: AcademicRepository,
    teacherRepository: TeacherRepository,
    usuarioId: String?,
    rol: Rol,
    private val ahora: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {

    val proximas: StateFlow<ProximasClases> = run {
        val fuente: Flow<List<Clase>> = when {
            usuarioId == null -> flowOf(emptyList())
            rol == Rol.ALUMNO -> repository.clasesDeAlumno(usuarioId)
            rol == Rol.MAESTRO -> teacherRepository.clasesDeDocente(usuarioId)
            else -> flowOf(emptyList())
        }
        fuente.map(::calcularProximas)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProximasClases(null, emptyList()))

    /** Clases que faltan hoy; si ya no hay, las del siguiente día con clases (máx. 7 días). */
    private fun calcularProximas(clases: List<Clase>): ProximasClases {
        if (clases.isEmpty()) return ProximasClases(null, emptyList())
        val now = ahora()
        for (offset in 0L..7L) {
            val dia = now.toLocalDate().plusDays(offset)
            val delDia = clases
                .filter { it.diaSemana == dia.dayOfWeek.value }
                .filter { offset > 0 || it.horaFin.isAfter(now.toLocalTime()) }
                .sortedBy { it.horaInicio }
            if (delDia.isNotEmpty()) return ProximasClases(dia, delDia)
        }
        return ProximasClases(null, emptyList())
    }
}

package mx.edu.ita.mapita.feature.clases.student

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.model.PuntoTendencia
import mx.edu.ita.mapita.core.model.ResumenMateria
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.feature.clases.common.diaInicial
import mx.edu.ita.mapita.feature.clases.common.semanaEscolar
import java.time.LocalDate

/** Pestañas de la sección «Clases» del alumno. */
enum class ClasesTab(val titulo: String) { HORARIO("Horario"), RESUMEN("Resumen"), JUSTIFICANTES("Justificantes") }

data class StudentClassesUiState(
    val cargando: Boolean = true,
    val semana: List<LocalDate> = emptyList(),
    val diaSeleccionado: LocalDate = LocalDate.now(),
    val clasesDelDia: List<Clase> = emptyList(),
    val resumen: List<ResumenMateria> = emptyList(),
    val tendencia: List<PuntoTendencia> = emptyList(),
    val justificantes: List<Justificante> = emptyList(),
    /** Materia de cada clase, para mostrar a qué clase pertenece un justificante. */
    val materiaPorClase: Map<String, String> = emptyMap(),
) {
    val asistenciaGeneral: Int?
        get() = resumen.sumOf { it.total }.takeIf { it > 0 }?.let { total ->
            resumen.sumOf { it.presentes + it.retardos + it.justificadas } * 100 / total
        }
}

class StudentClassesViewModel(
    repository: AcademicRepository,
    alumnoId: String,
    hoy: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val semana: List<LocalDate> = semanaEscolar(hoy)
    private val dia = MutableStateFlow(diaInicial(hoy))

    val state: StateFlow<StudentClassesUiState> = combine(
        repository.clasesDeAlumno(alumnoId),
        repository.resumenAsistencia(alumnoId),
        repository.tendenciaSemanal(alumnoId),
        repository.justificantes(alumnoId),
        dia,
    ) { clases, resumen, tendencia, justificantes, diaSel ->
        StudentClassesUiState(
            cargando = false,
            semana = semana,
            diaSeleccionado = diaSel,
            clasesDelDia = clases.filter { it.diaSemana == diaSel.dayOfWeek.value }.sortedBy { it.horaInicio },
            resumen = resumen,
            tendencia = tendencia,
            justificantes = justificantes,
            materiaPorClase = clases.associate { it.id to it.materia },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudentClassesUiState(semana = semana))

    fun seleccionarDia(fecha: LocalDate) { dia.value = fecha }
}

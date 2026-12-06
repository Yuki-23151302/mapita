package mx.edu.ita.mapita.feature.clases.teacher

import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Justificante
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.data.repository.CampusRepository
import mx.edu.ita.mapita.data.repository.TeacherRepository
import mx.edu.ita.mapita.feature.clases.common.diaInicial
import mx.edu.ita.mapita.feature.clases.common.semanaEscolar
import java.time.LocalDate

/** Salón elegible para cambiar una clase, con su edificio para mostrarlo claro. */
data class OpcionSalon(val salon: Salon, val edificio: String) {
    val etiqueta: String get() = "$edificio · ${salon.nombre}"
}

data class TeacherClassesUiState(
    val cargando: Boolean = true,
    val semana: List<LocalDate> = emptyList(),
    val diaSeleccionado: LocalDate = LocalDate.now(),
    val clasesDelDia: List<Clase> = emptyList(),
    val justificantes: List<Pair<Justificante, String?>> = emptyList(),
    val salones: List<OpcionSalon> = emptyList(),
) {
    val justificantesPendientes: Int get() = justificantes.count { it.first.estado == EstadoSolicitud.PENDIENTE }
}

/** Mensajes de confirmación de una sola vez (snackbar). */
data class AvisoUi(val id: Long = System.nanoTime(), val texto: Texto)

class TeacherClassesViewModel(
    private val repository: TeacherRepository,
    campusRepository: CampusRepository,
    docenteId: String,
    hoy: LocalDate = LocalDate.now(),
) : ViewModel() {

    private val semana = semanaEscolar(hoy)
    private val dia = MutableStateFlow(diaInicial(hoy))
    private val _aviso = MutableStateFlow<AvisoUi?>(null)
    val aviso: StateFlow<AvisoUi?> = _aviso.asStateFlow()

    private val salones = combine(campusRepository.edificios(), campusRepository.todosLosSalones()) { edificios, salones ->
        val nombres: Map<String, String> = edificios.associate { e: Edificio -> e.id to e.nombre }
        salones.map { OpcionSalon(it, nombres[it.edificioId] ?: it.edificioId) }.sortedBy { it.etiqueta }
    }

    val state: StateFlow<TeacherClassesUiState> = combine(
        repository.clasesDeDocente(docenteId),
        repository.justificantes(docenteId),
        salones,
        dia,
    ) { clases, justificantes, opciones, diaSel ->
        TeacherClassesUiState(
            cargando = false,
            semana = semana,
            diaSeleccionado = diaSel,
            clasesDelDia = clases.filter { it.diaSemana == diaSel.dayOfWeek.value }.sortedBy { it.horaInicio },
            justificantes = justificantes,
            salones = opciones,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TeacherClassesUiState(semana = semana))

    fun seleccionarDia(fecha: LocalDate) { dia.value = fecha }

    fun cambiarEstado(clase: Clase, estado: EstadoClase) = viewModelScope.launch {
        if (clase.estado == estado) return@launch
        repository.cambiarEstado(clase.id, estado)
        _aviso.value = AvisoUi(texto = texto(R.string.teach_class_state, clase.materia, texto(estado.etiqueta)))
    }

    fun cambiarSalon(clase: Clase, nuevo: OpcionSalon) = viewModelScope.launch {
        val cambio = repository.cambiarSalon(clase.id, nuevo.salon.id)
        _aviso.value = AvisoUi(
            texto = if (cambio) texto(R.string.teach_room_updated, nuevo.etiqueta)
            else texto(R.string.teach_room_same),
        )
    }

    fun resolver(justificante: Justificante, aprobar: Boolean) = viewModelScope.launch {
        repository.resolverJustificante(justificante, aprobar)
        _aviso.value = AvisoUi(texto = texto(if (aprobar) R.string.teach_excuse_approved else R.string.teach_excuse_rejected))
    }

    fun avisoMostrado() = _aviso.update { null }
}

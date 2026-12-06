package mx.edu.ita.mapita.feature.clases.student

import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import mx.edu.ita.mapita.data.repository.PaseDeListaQr
import mx.edu.ita.mapita.data.repository.ResultadoRegistro
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import mx.edu.ita.mapita.R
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
enum class ClasesTab(@param:StringRes val titulo: Int) {
    HORARIO(R.string.classes_tab_schedule), RESUMEN(R.string.classes_tab_summary), JUSTIFICANTES(R.string.classes_tab_excuses),
}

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
    private val repository: AcademicRepository,
    private val alumnoId: String,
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

    private val _aviso = MutableStateFlow<Texto?>(null)
    val aviso: StateFlow<Texto?> = _aviso.asStateFlow()
    fun avisoMostrado() { _aviso.value = null }

    /** Pase de lista escribiendo el código que dicta o muestra el maestro. */
    fun registrarConCodigo(claseId: String, codigo: String) = viewModelScope.launch {
        _aviso.value = mensaje(repository.registrarConCodigo(alumnoId, claseId, codigo))
    }

    /** Pase de lista escaneando el QR del maestro (Google Code Scanner). */
    fun registrarConQr(contenido: String) = viewModelScope.launch {
        val leido = PaseDeListaQr.leer(contenido)
        _aviso.value = if (leido == null) texto(R.string.qr_err_not_mapita)
        else mensaje(repository.registrarConCodigo(alumnoId, leido.first, leido.third, fecha = leido.second))
    }

    private fun mensaje(r: ResultadoRegistro): Texto = texto(
        when (r) {
            ResultadoRegistro.REGISTRADO -> R.string.qr_ok
            ResultadoRegistro.YA_REGISTRADO -> R.string.qr_err_already
            ResultadoRegistro.CODIGO_INVALIDO -> R.string.qr_err_invalid
            ResultadoRegistro.CODIGO_VENCIDO -> R.string.qr_err_expired
            ResultadoRegistro.CUPO_LLENO -> R.string.qr_err_full
            ResultadoRegistro.SIN_CONEXION -> R.string.qr_err_offline
            ResultadoRegistro.OTRA_CLASE -> R.string.qr_err_other_class
            ResultadoRegistro.CLASE_NO_ES_HOY -> R.string.qr_err_not_today
        },
    )
}

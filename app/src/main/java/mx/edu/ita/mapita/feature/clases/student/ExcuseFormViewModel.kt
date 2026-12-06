package mx.edu.ita.mapita.feature.clases.student

import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.TipoJustificante
import mx.edu.ita.mapita.core.storage.FotoStorage
import mx.edu.ita.mapita.data.repository.AcademicRepository
import java.time.LocalDate

/** Materia elegible en el formulario (una entrada por materia, no por día). */
data class MateriaOpcion(val claseId: String?, val nombre: String)

data class ExcuseFormState(
    val fecha: LocalDate? = null,
    val tipo: TipoJustificante? = null,
    val materia: MateriaOpcion? = null,
    val descripcion: String = "",
    val fotos: List<String> = emptyList(),
    val errorFecha: Texto? = null,
    val errorTipo: Texto? = null,
    val errorDescripcion: Texto? = null,
    val procesandoFotos: Boolean = false,
    val enviando: Boolean = false,
    val enviado: Boolean = false,
) {
    val tieneCambios: Boolean get() = fecha != null || tipo != null || descripcion.isNotBlank() || fotos.isNotEmpty()
}

class ExcuseFormViewModel(
    private val repository: AcademicRepository,
    private val fotoStorage: FotoStorage,
    private val alumnoId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ExcuseFormState())
    val state: StateFlow<ExcuseFormState> = _state.asStateFlow()

    val materias: StateFlow<List<MateriaOpcion>> = repository.clasesDeAlumno(alumnoId)
        .map { clases ->
            listOf(MateriaOpcion(null, "")) +
                clases.groupBy { it.materia }.map { (nombre, l) -> MateriaOpcion(l.first().id, nombre) }.sortedBy { it.nombre }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onFecha(fecha: LocalDate) = _state.update { it.copy(fecha = fecha, errorFecha = null) }
    fun onTipo(tipo: TipoJustificante) = _state.update { it.copy(tipo = tipo, errorTipo = null) }
    fun onMateria(m: MateriaOpcion) = _state.update { it.copy(materia = m) }
    fun onDescripcion(t: String) = _state.update { it.copy(descripcion = t, errorDescripcion = null) }

    fun agregarFotos(uris: List<Uri>) {
        _state.update { it.copy(procesandoFotos = true) }
        viewModelScope.launch {
            val rutas = uris.mapNotNull { fotoStorage.guardar(it) }
            _state.update { it.copy(fotos = (it.fotos + rutas).take(MAX_FOTOS), procesandoFotos = false) }
        }
    }

    fun agregarFotoCamara(ruta: String) = _state.update { it.copy(fotos = (it.fotos + ruta).take(MAX_FOTOS)) }

    fun quitarFoto(ruta: String) {
        _state.update { it.copy(fotos = it.fotos - ruta) }
        viewModelScope.launch { fotoStorage.eliminar(ruta) }
    }

    fun enviar() {
        val s = _state.value
        if (s.enviando) return
        val errorFecha = if (s.fecha == null) texto(R.string.exc_err_date) else null
        val errorTipo = if (s.tipo == null) texto(R.string.exc_err_type) else null
        val errorDesc = when {
            s.descripcion.isBlank() -> texto(R.string.exc_err_reason)
            s.descripcion.trim().length < MIN_DESCRIPCION -> texto(R.string.exc_err_short, MIN_DESCRIPCION)
            else -> null
        }
        if (errorFecha != null || errorTipo != null || errorDesc != null) {
            _state.update { it.copy(errorFecha = errorFecha, errorTipo = errorTipo, errorDescripcion = errorDesc) }
            return
        }
        _state.update { it.copy(enviando = true) }
        viewModelScope.launch {
            // Offline-first: se guarda localmente y se sincroniza cuando haya conexión.
            repository.solicitarJustificante(alumnoId, s.materia?.claseId, s.fecha!!, s.tipo!!, s.descripcion, s.fotos)
            _state.update { it.copy(enviando = false, enviado = true) }
        }
    }

    companion object {
        const val MAX_FOTOS = 5
        const val MIN_DESCRIPCION = 15
        const val MAX_DESCRIPCION = 500
    }
}

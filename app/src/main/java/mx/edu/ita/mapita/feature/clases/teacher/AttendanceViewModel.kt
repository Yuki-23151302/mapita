package mx.edu.ita.mapita.feature.clases.teacher

import mx.edu.ita.mapita.data.repository.CodigoLista
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.data.repository.MotorBusqueda
import mx.edu.ita.mapita.data.repository.RegistroAlumno
import mx.edu.ita.mapita.data.repository.TeacherRepository
import java.time.LocalDate

/**
 * Estado del pase de lista. [guardado] es lo que está en la base; [cambios]
 * lo que el maestro marcó y aún no guarda.
 */
data class AttendanceUiState(
    val cargando: Boolean = true,
    val clase: Clase? = null,
    val fecha: LocalDate = LocalDate.now(),
    val alumnos: List<RegistroAlumno> = emptyList(),
    val cambios: Map<String, EstadoAsistencia> = emptyMap(),
    val guardando: Boolean = false,
) {
    /** Estado visible de cada alumno: el cambio pendiente o lo ya guardado. */
    fun estadoDe(alumnoId: String): EstadoAsistencia? =
        cambios[alumnoId] ?: alumnos.firstOrNull { it.alumno.id == alumnoId }?.estado

    val total: Int get() = alumnos.size
    val registrados: Int get() = alumnos.count { estadoDe(it.alumno.id) != null }
    val faltanPorRegistrar: Int get() = total - registrados
    val hayCambios: Boolean get() = cambios.any { (id, e) -> alumnos.firstOrNull { it.alumno.id == id }?.estado != e }

    fun conteo(estado: EstadoAsistencia): Int = alumnos.count { estadoDe(it.alumno.id) == estado }
}

class AttendanceViewModel(
    private val repository: TeacherRepository,
    private val claseId: String,
    private val fecha: LocalDate,
) : ViewModel() {

    private val local = MutableStateFlow(AttendanceUiState(fecha = fecha))
    private val _guardadoOk = MutableStateFlow<Int?>(null)
    /** Número de registrados al guardar (dispara la confirmación). */
    val guardadoOk: StateFlow<Int?> = _guardadoOk.asStateFlow()

    val state: StateFlow<AttendanceUiState> = combine(
        repository.clase(claseId),
        repository.listaDelDia(claseId, fecha),
        local,
    ) { clase, lista, l ->
        l.copy(cargando = false, clase = clase, alumnos = lista)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AttendanceUiState(fecha = fecha))

    fun marcar(alumnoId: String, estado: EstadoAsistencia) =
        local.update { it.copy(cambios = it.cambios + (alumnoId to estado)) }

    /** Marca como «Presente» a quienes aún no tienen registro. */
    fun marcarRestantesPresentes() {
        val s = state.value
        val pendientes = s.alumnos.filter { s.estadoDe(it.alumno.id) == null }.associate { it.alumno.id to EstadoAsistencia.PRESENTE }
        local.update { it.copy(cambios = it.cambios + pendientes) }
    }

    /** Guarda los cambios; [alTerminar] se llama cuando ya quedaron en la base. */
    fun guardar(alTerminar: (() -> Unit)? = null) {
        val s = state.value
        if (s.guardando || !s.hayCambios) { alTerminar?.invoke(); return }
        // Se cuenta antes de guardar: la lista de la base se actualiza de forma asíncrona.
        val registrados = s.registrados
        local.update { it.copy(guardando = true) }
        viewModelScope.launch {
            repository.guardarPaseDeLista(claseId, fecha, s.cambios)
            // Los cambios se conservan: al llegar la lista guardada coinciden y `hayCambios` vuelve a false.
            local.update { it.copy(guardando = false) }
            _guardadoOk.value = registrados
            alTerminar?.invoke()
        }
    }

    fun confirmacionMostrada() { _guardadoOk.value = null }

    // ── Pase de lista con código QR ──

    private val _pidiendoCupo = MutableStateFlow(false)
    /** true mientras el maestro indica cuántos alumnos hay en el salón. */
    val pidiendoCupo: StateFlow<Boolean> = _pidiendoCupo.asStateFlow()

    private val _generando = MutableStateFlow(false)
    val generando: StateFlow<Boolean> = _generando.asStateFlow()

    private val _sinConexion = MutableStateFlow(false)
    /** El código no se pudo abrir (sin internet): se avisa una vez. */
    val sinConexion: StateFlow<Boolean> = _sinConexion.asStateFlow()

    private val _codigo = MutableStateFlow<CodigoLista?>(null)
    /** Código QR vigente del pase de lista (solo lo ve el maestro). */
    val codigo: StateFlow<CodigoLista?> = _codigo.asStateFlow()

    /** Alumnos que ya escanearon el código vigente (tiempo real desde Firestore). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val usados: StateFlow<Int> = _codigo
        .flatMapLatest { c -> if (c == null) flowOf(0) else repository.usosDeCodigo(c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Primero se pregunta el cupo (cuántos alumnos están en el salón). */
    fun pedirCupo() {
        _codigo.value?.let(repository::cerrarCodigoLista)
        _codigo.value = null
        _pidiendoCupo.value = true
    }

    fun cancelarCupo() { _pidiendoCupo.value = false }

    /** Abre un código para [cupo] alumnos; los que lo escanean aparecen en la lista en tiempo real. */
    fun generarCodigo(cupo: Int) {
        if (_generando.value) return
        _generando.value = true
        viewModelScope.launch {
            val nuevo = repository.generarCodigoLista(claseId, cupo, fecha)
            _generando.value = false
            _pidiendoCupo.value = false
            if (nuevo == null) _sinConexion.value = true else _codigo.value = nuevo
        }
    }

    fun avisoSinConexionMostrado() { _sinConexion.value = false }

    /** Cerrar el QR también lo invalida en la nube: ya nadie puede usarlo (ni con una foto). */
    fun cerrarCodigo() {
        _codigo.value?.let(repository::cerrarCodigoLista)
        _codigo.value = null
    }

    override fun onCleared() {
        _codigo.value?.let(repository::cerrarCodigoLista)
    }
}

/** Filtra la lista por nombre o número de control; cada palabra debe aparecer (sin acentos ni mayúsculas). */
fun filtrarAlumnos(alumnos: List<RegistroAlumno>, consulta: String): List<RegistroAlumno> {
    val palabras = consulta.split(' ').map(MotorBusqueda::normalizar).filter { it.isNotEmpty() }
    if (palabras.isEmpty()) return alumnos
    return alumnos.filter { r ->
        val nombre = MotorBusqueda.normalizar(r.alumno.nombre)
        palabras.all { nombre.contains(it) || r.alumno.numControl.contains(it) }
    }
}

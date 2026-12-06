package mx.edu.ita.mapita.feature.reports

import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.core.storage.FotoStorage
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.CampusRepository
import mx.edu.ita.mapita.data.repository.NuevoReporte
import mx.edu.ita.mapita.data.repository.ReportRepository
import mx.edu.ita.mapita.data.repository.ReportRepository.Companion.MAX_FOTOS
import mx.edu.ita.mapita.data.repository.ReportRepository.Companion.MIN_DESCRIPCION

/** Opción del campo «Aula o área»: un salón registrado o «Otra área». */
data class OpcionArea(val salon: Salon?)

data class ReportFormState(
    val tipo: TipoIncidencia? = null,
    val edificio: Edificio? = null,
    val piso: Int? = null,
    val area: OpcionArea? = null,
    val areaLibre: String = "",
    val descripcion: String = "",
    val fotos: List<String> = emptyList(),
    /** Campo → mensaje de error (recurso de texto, con argumentos). */
    val errores: Map<Campo, Texto> = emptyMap(),
    val procesandoFotos: Boolean = false,
    val enviando: Boolean = false,
    val creadoId: String? = null,
) {
    enum class Campo { TIPO, EDIFICIO, PISO, AREA, DESCRIPCION }

    val tieneCambios: Boolean get() = tipo != null || edificio != null || descripcion.isNotBlank() || fotos.isNotEmpty()
    val pisosDisponibles: List<Int> get() = (0 until (edificio?.pisos ?: 0).coerceAtLeast(1)).toList()
    val areaFinal: String get() = area?.salon?.nombre ?: areaLibre.trim()

    /** Validación del formulario (CP-11): devuelve los campos con error. */
    fun validar(): Map<Campo, Texto> = buildMap {
        if (tipo == null) put(Campo.TIPO, texto(R.string.rep_err_type))
        if (edificio == null) put(Campo.EDIFICIO, texto(R.string.rep_err_building))
        if (edificio != null && piso == null) put(Campo.PISO, texto(R.string.rep_err_floor))
        if (area == null || areaFinal.isEmpty()) put(Campo.AREA, texto(R.string.rep_err_area))
        when {
            descripcion.isBlank() -> put(Campo.DESCRIPCION, texto(R.string.rep_err_desc_required))
            descripcion.trim().length < MIN_DESCRIPCION -> put(Campo.DESCRIPCION, texto(R.string.rep_err_desc_short, MIN_DESCRIPCION))
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportFormViewModel(
    private val repository: ReportRepository,
    campusRepository: CampusRepository,
    authRepository: AuthRepository,
    private val fotoStorage: FotoStorage,
    private val usuarioId: String,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportFormState())
    val state: StateFlow<ReportFormState> = _state.asStateFlow()

    val autor: StateFlow<Usuario?> = authRepository.observarUsuario(usuarioId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Edificios donde puede haber fallas (se excluyen estacionamientos). */
    val edificios: StateFlow<List<Edificio>> = campusRepository.edificios()
        .map { l -> l.filter { it.categoria != CategoriaUbicacion.ESTACIONAMIENTO }.sortedWith(compareBy({ it.nombre.length }, { it.nombre })) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Salones del edificio y piso elegidos, más «Otra área». */
    val areas: StateFlow<List<OpcionArea>> = _state
        .map { it.edificio?.id to it.piso }
        .flatMapLatest { (edificioId, piso) ->
            if (edificioId == null) flowOf(emptyList())
            else campusRepository.salonesDe(edificioId).map { salones ->
                salones.filter { piso == null || it.piso == piso }.map { OpcionArea(it) } + OpcionArea(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun limpiar(campo: ReportFormState.Campo) = _state.update { it.copy(errores = it.errores - campo) }

    fun onTipo(t: TipoIncidencia) { _state.update { it.copy(tipo = t) }; limpiar(ReportFormState.Campo.TIPO) }
    fun onEdificio(e: Edificio) {
        // Al cambiar de edificio se reinician piso y área (dependen de él).
        _state.update { it.copy(edificio = e, piso = if (e.pisos <= 1) 0 else null, area = null) }
        limpiar(ReportFormState.Campo.EDIFICIO)
    }
    fun onPiso(p: Int) { _state.update { it.copy(piso = p, area = null) }; limpiar(ReportFormState.Campo.PISO) }
    fun onArea(a: OpcionArea) { _state.update { it.copy(area = a) }; limpiar(ReportFormState.Campo.AREA) }
    fun onAreaLibre(t: String) { _state.update { it.copy(areaLibre = t) }; limpiar(ReportFormState.Campo.AREA) }
    fun onDescripcion(t: String) { _state.update { it.copy(descripcion = t) }; limpiar(ReportFormState.Campo.DESCRIPCION) }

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
        val errores = s.validar()
        if (errores.isNotEmpty()) {
            _state.update { it.copy(errores = errores) }
            return
        }
        _state.update { it.copy(enviando = true) }
        viewModelScope.launch {
            val id = repository.crear(
                NuevoReporte(usuarioId, s.tipo!!, s.edificio!!.id, s.piso ?: 0, s.areaFinal, s.descripcion, s.fotos),
            )
            _state.update { it.copy(enviando = false, creadoId = id) }
        }
    }
}

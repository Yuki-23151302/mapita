package mx.edu.ita.mapita.feature.admin

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaDateField
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaDropdownField
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.component.MapitaTimeField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Evento
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.data.repository.CampusRepository
import mx.edu.ita.mapita.data.repository.EventoEditable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// ─────────────────────────────── Lista ───────────────────────────────

class AdminEventsViewModel(private val repository: AdminRepository) : ViewModel() {
    val eventos: StateFlow<List<Evento>?> = repository.eventos().map<List<Evento>, List<Evento>?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _aviso = MutableStateFlow<Texto?>(null)
    val aviso: StateFlow<Texto?> = _aviso.asStateFlow()

    fun eliminar(e: Evento) = viewModelScope.launch {
        repository.eliminarEvento(e.id)
        _aviso.value = texto(R.string.evadm_deleted, e.titulo)
    }

    fun avisoMostrado() { _aviso.value = null }
}

/** «Eventos Admin»: publicar (+), editar y eliminar eventos de la cartelera. */
@Composable
fun AdminEventsScreen(onBack: () -> Unit, onNuevo: () -> Unit, onEditar: (String) -> Unit) {
    val vm = mapitaViewModel { c, _ -> AdminEventsViewModel(c.adminRepository) }
    val eventos by vm.eventos.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var eliminar by remember { mutableStateOf<Evento?>(null) }

    val avisoTexto = aviso?.resolver()
    LaunchedEffect(avisoTexto) { avisoTexto?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }

    MapitaScreen(
        title = stringResource(R.string.evadm_title),
        onBack = onBack,
        snackbarHostState = snackbar,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.evadm_new)) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) {
        val lista = eventos
        when {
            lista == null -> MapitaLoadingState()
            lista.isEmpty() -> MapitaEmptyState(Icons.Outlined.EventBusy, stringResource(R.string.evadm_empty), stringResource(R.string.evadm_empty_body), actionLabel = stringResource(R.string.evadm_new), onAction = onNuevo)
            else -> LazyColumn(
                contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(lista, key = { it.id }) { e ->
                    val pasado = e.fin.isBefore(LocalDateTime.now())
                    MapitaCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            MapitaStatusBadge(stringResource(e.categoria.etiqueta), BadgeTone.Brand)
                            if (pasado) MapitaStatusBadge(stringResource(R.string.evadm_finished), BadgeTone.Neutral)
                        }
                        Text(e.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${Formatos.fechaLarga(e.inicio.toLocalDate())} · ${Formatos.rangoHoras(e.inicio.toLocalTime(), e.fin.toLocalTime())}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                        Text(e.lugar, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            MapitaButton(stringResource(R.string.action_edit), onClick = { onEditar(e.id) }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Edit, modifier = Modifier.weight(1f))
                            MapitaButton(stringResource(R.string.action_delete), onClick = { eliminar = e }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Delete, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    eliminar?.let { e ->
        MapitaDialog(
            icon = Icons.Outlined.Delete,
            iconTint = MapitaTheme.colors.danger,
            title = stringResource(R.string.evadm_delete_title),
            message = stringResource(R.string.evadm_delete_body, e.titulo),
            confirmLabel = stringResource(R.string.action_delete),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { vm.eliminar(e); eliminar = null },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { eliminar = null },
        )
    }
}

// ─────────────────────────────── Formulario ───────────────────────────────

data class EventFormState(
    val cargando: Boolean = true,
    val id: String? = null,
    val titulo: String = "",
    val categoria: CategoriaEvento? = null,
    val tipo: String = "",
    val descripcion: String = "",
    val edificio: Edificio? = null,
    val lugar: String = "",
    val fecha: LocalDate? = null,
    val inicio: LocalTime? = null,
    val fin: LocalTime? = null,
    /** Campo → mensaje de error (recurso de texto). */
    val errores: Map<String, Int> = emptyMap(),
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    /** Valores al abrir el formulario, para saber si hay cambios sin guardar. */
    val firmaInicial: String = "",
) {
    fun firma(): String = listOf(titulo, categoria, tipo, descripcion, edificio?.id, lugar, fecha, inicio, fin).joinToString("|")
    val hayCambios: Boolean get() = !cargando && !guardado && firma() != firmaInicial

    /** Validación del formulario; claves = nombre del campo. */
    fun validar(hoy: LocalDate = LocalDate.now()): Map<String, Int> = buildMap {
        if (titulo.trim().length < 5) put("titulo", R.string.evadm_err_title)
        if (categoria == null) put("categoria", R.string.mapadm_err_category)
        if (tipo.isBlank()) put("tipo", R.string.evadm_err_type)
        if (edificio == null) put("edificio", R.string.evadm_err_building)
        if (fecha == null) put("fecha", R.string.evadm_err_date) else if (fecha.isBefore(hoy) && id == null) put("fecha", R.string.evadm_err_past)
        if (inicio == null) put("inicio", R.string.evadm_err_start)
        if (fin == null) put("fin", R.string.evadm_err_end)
        if (inicio != null && fin != null && !fin.isAfter(inicio)) put("fin", R.string.evadm_err_end_after)
        if (descripcion.trim().length < 10) put("descripcion", R.string.evadm_err_desc)
    }
}

class EventFormViewModel(
    private val repository: AdminRepository,
    campus: CampusRepository,
    private val eventoId: String?,
) : ViewModel() {
    private val _state = MutableStateFlow(EventFormState())
    val state: StateFlow<EventFormState> = _state.asStateFlow()
    val edificios: StateFlow<List<Edificio>> = campus.edificios().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val e = eventoId?.let { repository.evento(it).first() }
            val edificio = e?.let { ev -> campus.edificio(ev.edificioId).first() }
            val inicial = if (e == null) EventFormState(cargando = false)
            else EventFormState(false, e.id, e.titulo, e.categoria, e.tipo, e.descripcion, edificio, e.lugar, e.inicio.toLocalDate(), e.inicio.toLocalTime(), e.fin.toLocalTime())
            _state.value = inicial.copy(firmaInicial = inicial.firma())
        }
    }

    private fun upd(campo: String, f: (EventFormState) -> EventFormState) = _state.update { f(it).copy(errores = it.errores - campo) }
    fun onTitulo(t: String) = upd("titulo") { it.copy(titulo = t) }
    fun onCategoria(c: CategoriaEvento) = upd("categoria") { it.copy(categoria = c) }
    fun onTipo(t: String) = upd("tipo") { it.copy(tipo = t) }
    fun onDescripcion(t: String) = upd("descripcion") { it.copy(descripcion = t) }
    fun onEdificio(e: Edificio) = upd("edificio") { it.copy(edificio = e, lugar = it.lugar.ifBlank { e.nombre }) }
    fun onLugar(t: String) = upd("lugar") { it.copy(lugar = t) }
    fun onFecha(d: LocalDate) = upd("fecha") { it.copy(fecha = d) }
    fun onInicio(t: LocalTime) = upd("inicio") { it.copy(inicio = t) }
    fun onFin(t: LocalTime) = upd("fin") { it.copy(fin = t) }

    fun guardar() {
        val s = _state.value
        val errores = s.validar()
        if (errores.isNotEmpty()) { _state.update { it.copy(errores = errores) }; return }
        _state.update { it.copy(guardando = true) }
        viewModelScope.launch {
            repository.guardarEvento(
                EventoEditable(s.id, s.titulo, s.categoria!!, s.tipo, s.descripcion, s.edificio!!.id, s.lugar.ifBlank { s.edificio.nombre },
                    s.fecha!!.atTime(s.inicio!!), s.fecha.atTime(s.fin!!)),
            )
            _state.update { it.copy(guardando = false, guardado = true) }
        }
    }
}

/** «Eventos Admin Crear/Editar». */
@Composable
fun EventFormScreen(eventoId: String?, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "evento-form-$eventoId") { c, _ -> EventFormViewModel(c.adminRepository, c.campusRepository, eventoId) }
    val s by vm.state.collectAsStateWithLifecycle()
    val edificios by vm.edificios.collectAsStateWithLifecycle()
    var descartar by rememberSaveable { mutableStateOf(false) }
    val editando = eventoId != null
    val err: @Composable (String) -> String? = { campo -> s.errores[campo]?.let { stringResource(it) } }

    LaunchedEffect(s.guardado) { if (s.guardado) onBack() }
    BackHandler(enabled = s.hayCambios) { descartar = true }

    MapitaScreen(
        title = stringResource(if (editando) R.string.evadm_edit else R.string.evadm_new),
        onBack = { if (s.hayCambios) descartar = true else onBack() },
        contentWindowInsets = WindowInsets.statusBars,
    ) {
        if (s.cargando) { MapitaLoadingState(); return@MapitaScreen }
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MapitaTextField(s.titulo, vm::onTitulo, stringResource(R.string.evadm_field_title), leadingIcon = Icons.Outlined.Title, errorMessage = err("titulo"), maxLength = 80)
                MapitaDropdownField(stringResource(R.string.mapadm_category), CategoriaEvento.entries, s.categoria, vm::onCategoria, { stringResource(it.etiqueta) }, errorMessage = err("categoria"))
                MapitaTextField(s.tipo, vm::onTipo, stringResource(R.string.evadm_field_type), placeholder = stringResource(R.string.evadm_field_type_ph), errorMessage = err("tipo"), maxLength = 30)
                MapitaDropdownField(stringResource(R.string.evadm_field_building), edificios, s.edificio, vm::onEdificio, { it.nombre }, errorMessage = err("edificio"))
                MapitaTextField(s.lugar, vm::onLugar, stringResource(R.string.evadm_field_place), leadingIcon = Icons.Outlined.Place, placeholder = stringResource(R.string.evadm_field_place_ph), maxLength = 80)
                MapitaDateField(stringResource(R.string.evadm_field_date), s.fecha, vm::onFecha, errorMessage = err("fecha"), minDate = minOf(LocalDate.now(), s.fecha ?: LocalDate.now()), maxDate = LocalDate.now().plusYears(1))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaTimeField(stringResource(R.string.evadm_field_start), s.inicio, vm::onInicio, Modifier.weight(1f), err("inicio"))
                    MapitaTimeField(stringResource(R.string.evadm_field_end), s.fin, vm::onFin, Modifier.weight(1f), err("fin"))
                }
                MapitaTextField(s.descripcion, vm::onDescripcion, stringResource(R.string.evadm_field_desc), leadingIcon = Icons.Outlined.EditNote, singleLine = false, minLines = 4, maxLength = 500, errorMessage = err("descripcion"), imeAction = ImeAction.Default)
                MapitaButton(stringResource(if (editando) R.string.action_save_changes else R.string.evadm_publish), onClick = vm::guardar, loading = s.guardando)
            }
        }
    }

    if (descartar) {
        MapitaDialog(
            title = stringResource(R.string.discard_title),
            message = stringResource(R.string.evadm_discard_body),
            confirmLabel = stringResource(R.string.discard_confirm),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { descartar = false; onBack() },
            dismissLabel = stringResource(R.string.discard_keep),
            onDismiss = { descartar = false },
        )
    }
}

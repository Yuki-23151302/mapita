package mx.edu.ita.mapita.feature.admin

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
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    fun eliminar(e: Evento) = viewModelScope.launch {
        repository.eliminarEvento(e.id)
        _aviso.value = "Se eliminó «${e.titulo}»"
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

    LaunchedEffect(aviso) { aviso?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }

    MapitaScreen(
        title = "Gestión de Eventos",
        onBack = onBack,
        snackbarHostState = snackbar,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Nuevo evento") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) {
        val lista = eventos
        when {
            lista == null -> MapitaLoadingState()
            lista.isEmpty() -> MapitaEmptyState(Icons.Outlined.EventBusy, "Sin eventos publicados", "Publica el primero con «Nuevo evento».", actionLabel = "Nuevo evento", onAction = onNuevo)
            else -> LazyColumn(
                contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(lista, key = { it.id }) { e ->
                    val pasado = e.fin.isBefore(LocalDateTime.now())
                    MapitaCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            MapitaStatusBadge(e.categoria.etiqueta, BadgeTone.Brand)
                            if (pasado) MapitaStatusBadge("Finalizado", BadgeTone.Neutral)
                        }
                        Text(e.titulo, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${Formatos.fechaLarga(e.inicio.toLocalDate())} · ${Formatos.rangoHoras(e.inicio.toLocalTime(), e.fin.toLocalTime())}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                        Text(e.lugar, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            MapitaButton("Editar", onClick = { onEditar(e.id) }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Edit, modifier = Modifier.weight(1f))
                            MapitaButton("Eliminar", onClick = { eliminar = e }, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Delete, modifier = Modifier.weight(1f))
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
            title = "¿Eliminar el evento?",
            message = "«${e.titulo}» dejará de aparecer en la cartelera. Esta acción no se puede deshacer.",
            confirmLabel = "Eliminar",
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { vm.eliminar(e); eliminar = null },
            dismissLabel = "Cancelar",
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
    val errores: Map<String, String> = emptyMap(),
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    /** Valores al abrir el formulario, para saber si hay cambios sin guardar. */
    val firmaInicial: String = "",
) {
    fun firma(): String = listOf(titulo, categoria, tipo, descripcion, edificio?.id, lugar, fecha, inicio, fin).joinToString("|")
    val hayCambios: Boolean get() = !cargando && !guardado && firma() != firmaInicial

    /** Validación del formulario; claves = nombre del campo. */
    fun validar(hoy: LocalDate = LocalDate.now()): Map<String, String> = buildMap {
        if (titulo.trim().length < 5) put("titulo", "Escribe un título de al menos 5 caracteres")
        if (categoria == null) put("categoria", "Elige la categoría")
        if (tipo.isBlank()) put("tipo", "Ej. Taller, Conferencia, Torneo")
        if (edificio == null) put("edificio", "Elige el edificio para «Cómo Llegar»")
        if (fecha == null) put("fecha", "Elige la fecha") else if (fecha.isBefore(hoy) && id == null) put("fecha", "La fecha ya pasó")
        if (inicio == null) put("inicio", "Elige la hora de inicio")
        if (fin == null) put("fin", "Elige la hora de fin")
        if (inicio != null && fin != null && !fin.isAfter(inicio)) put("fin", "Debe ser después de la hora de inicio")
        if (descripcion.trim().length < 10) put("descripcion", "Describe el evento (mínimo 10 caracteres)")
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

    LaunchedEffect(s.guardado) { if (s.guardado) onBack() }
    BackHandler(enabled = s.hayCambios) { descartar = true }

    MapitaScreen(
        title = if (editando) "Editar evento" else "Nuevo evento",
        onBack = { if (s.hayCambios) descartar = true else onBack() },
        contentWindowInsets = WindowInsets.statusBars,
    ) {
        if (s.cargando) { MapitaLoadingState(); return@MapitaScreen }
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MapitaTextField(s.titulo, vm::onTitulo, "Título *", leadingIcon = Icons.Outlined.Title, errorMessage = s.errores["titulo"], maxLength = 80)
                MapitaDropdownField("Categoría *", CategoriaEvento.entries, s.categoria, vm::onCategoria, { it.etiqueta }, errorMessage = s.errores["categoria"])
                MapitaTextField(s.tipo, vm::onTipo, "Tipo de evento *", placeholder = "Taller, Conferencia, Torneo…", errorMessage = s.errores["tipo"], maxLength = 30)
                MapitaDropdownField("Edificio *", edificios, s.edificio, vm::onEdificio, { it.nombre }, errorMessage = s.errores["edificio"])
                MapitaTextField(s.lugar, vm::onLugar, "Lugar (detalle)", leadingIcon = Icons.Outlined.Place, placeholder = "Ej. Aula 61, planta alta", maxLength = 80)
                MapitaDateField("Fecha *", s.fecha, vm::onFecha, errorMessage = s.errores["fecha"], minDate = minOf(LocalDate.now(), s.fecha ?: LocalDate.now()), maxDate = LocalDate.now().plusYears(1))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaTimeField("Inicio *", s.inicio, vm::onInicio, Modifier.weight(1f), s.errores["inicio"])
                    MapitaTimeField("Fin *", s.fin, vm::onFin, Modifier.weight(1f), s.errores["fin"])
                }
                MapitaTextField(s.descripcion, vm::onDescripcion, "Descripción *", leadingIcon = Icons.Outlined.EditNote, singleLine = false, minLines = 4, maxLength = 500, errorMessage = s.errores["descripcion"], imeAction = ImeAction.Default)
                MapitaButton(if (editando) "Guardar cambios" else "Publicar evento", onClick = vm::guardar, loading = s.guardando)
            }
        }
    }

    if (descartar) {
        MapitaDialog(
            title = "¿Salir sin guardar?",
            message = "Los cambios del evento se perderán.",
            confirmLabel = "Salir sin guardar",
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { descartar = false; onBack() },
            dismissLabel = "Seguir editando",
            onDismiss = { descartar = false },
        )
    }
}

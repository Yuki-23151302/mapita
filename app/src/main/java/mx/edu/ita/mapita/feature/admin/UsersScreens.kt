package mx.edu.ita.mapita.feature.admin

import mx.edu.ita.mapita.core.ui.Nombres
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
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ToggleOn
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSearchBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.feature.auth.recover.validarCorreoInstitucional

// ─────────────────────────────── Lista ───────────────────────────────

enum class FiltroUsuario(val etiqueta: String, val incluye: (Usuario) -> Boolean) {
    TODOS("Todos", { true }),
    ALUMNOS("Alumnos", { it.rol == Rol.ALUMNO }),
    DOCENTES("Docentes", { it.rol == Rol.MAESTRO }),
    INACTIVOS("Inactivos", { !it.activo }),
}

data class UsersUiState(
    val cargando: Boolean = true,
    val texto: String = "",
    val filtro: FiltroUsuario = FiltroUsuario.TODOS,
    val usuarios: List<Usuario> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class UsersViewModel(private val repository: AdminRepository) : ViewModel() {
    private val texto = MutableStateFlow("")
    private val filtro = MutableStateFlow(FiltroUsuario.TODOS)
    private val _aviso = MutableStateFlow<String?>(null)
    val aviso: StateFlow<String?> = _aviso.asStateFlow()

    private val resultados = texto.debounce(250).flatMapLatest { repository.buscarUsuarios(it) }

    val state: StateFlow<UsersUiState> = combine(texto, filtro, resultados) { t, f, lista ->
        UsersUiState(false, t, f, lista.filter(f.incluye))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsersUiState())

    fun buscar(t: String) { texto.value = t }
    fun filtrar(f: FiltroUsuario) { filtro.value = f }

    fun cambiarActivo(u: Usuario) = viewModelScope.launch {
        repository.cambiarActivo(u.id, !u.activo)
        _aviso.value = if (u.activo) "${u.nombre} ya no podrá iniciar sesión" else "${u.nombre} puede volver a iniciar sesión"
    }

    fun avisoMostrado() { _aviso.value = null }
}

/** «Gestión de Usuarios Admin»: buscar por nombre o número de control, editar y activar/desactivar. */
@Composable
fun UsersScreen(onBack: () -> Unit, onEditar: (String) -> Unit) {
    val vm = mapitaViewModel { c, _ -> UsersViewModel(c.adminRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var desactivar by remember { mutableStateOf<Usuario?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(aviso) { aviso?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }

    MapitaScreen(title = "Gestión de Usuarios", onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        MapitaSearchBar(
            query = query,
            onQueryChange = { query = it; vm.buscar(it) },
            placeholder = "Buscar por nombre o número de control",
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        MapitaFilterChipRow(
            options = FiltroUsuario.entries,
            selected = state.filtro,
            onSelect = vm::filtrar,
            label = { it.etiqueta },
            contentPadding = PaddingValues(horizontal = Spacing.lg),
        )
        when {
            state.cargando -> MapitaLoadingState()
            state.usuarios.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.PersonSearch,
                title = "Sin coincidencias",
                message = if (state.texto.isBlank()) "No hay usuarios en este filtro." else "No encontramos «${state.texto}». Revisa el nombre o el número de control.",
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
                modifier = Modifier.fillMaxSize().imePadding(),
            ) {
                items(state.usuarios, key = { it.id }) { u ->
                    UserCard(u, onEditar = { onEditar(u.id) }, onActivo = { if (u.activo) desactivar = u else vm.cambiarActivo(u) })
                }
            }
        }
    }

    desactivar?.let { u ->
        MapitaDialog(
            icon = Icons.Outlined.Block,
            iconTint = MapitaTheme.colors.danger,
            title = "¿Desactivar a ${Nombres.corto(u.nombre)}?",
            message = "No podrá iniciar sesión y, si tiene una sesión abierta, se cerrará. Puedes volver a activarlo cuando quieras.",
            confirmLabel = "Desactivar",
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { vm.cambiarActivo(u); desactivar = null },
            dismissLabel = "Cancelar",
            onDismiss = { desactivar = null },
        )
    }
}

@Composable
private fun UserCard(u: Usuario, onEditar: () -> Unit, onActivo: () -> Unit) {
    MapitaCard {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Column(Modifier.weight(1f)) {
                Text(u.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(u.numControl, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                MapitaStatusBadge(u.rol.etiqueta, if (u.rol == Rol.MAESTRO) BadgeTone.Gold else BadgeTone.Brand)
                MapitaStatusBadge(if (u.activo) "Activo" else "Inactivo", if (u.activo) BadgeTone.Success else BadgeTone.Danger)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            MapitaButton("Editar", onClick = onEditar, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Edit, modifier = Modifier.weight(1f))
            MapitaButton(
                if (u.activo) "Desactivar" else "Activar",
                onClick = onActivo,
                style = if (u.activo) MapitaButtonStyle.Outlined else MapitaButtonStyle.Secondary,
                leadingIcon = if (u.activo) Icons.Outlined.Block else Icons.Outlined.ToggleOn,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ─────────────────────────────── Edición ───────────────────────────────

data class UserEditState(
    val cargando: Boolean = true,
    val usuario: Usuario? = null,
    val nombre: String = "",
    val correo: String = "",
    val carrera: String = "",
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
)

class UserEditViewModel(private val repository: AdminRepository, private val id: String) : ViewModel() {
    private val _state = MutableStateFlow(UserEditState())
    val state: StateFlow<UserEditState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val u = repository.usuario(id).first()
            _state.value = UserEditState(false, u, u?.nombre.orEmpty(), u?.correo.orEmpty(), u?.carrera.orEmpty())
        }
    }

    fun onNombre(t: String) = _state.update { it.copy(nombre = t, errorNombre = null) }
    fun onCorreo(t: String) = _state.update { it.copy(correo = t.trim(), errorCorreo = null) }
    fun onCarrera(t: String) = _state.update { it.copy(carrera = t) }

    fun guardar() {
        val s = _state.value
        val errNombre = if (s.nombre.trim().length < 3) "Escribe el nombre completo" else null
        val errCorreo = validarCorreoInstitucional(s.correo)?.let { "Usa un correo @aguascalientes.tecnm.mx" }
        if (errNombre != null || errCorreo != null) {
            _state.update { it.copy(errorNombre = errNombre, errorCorreo = errCorreo) }
            return
        }
        _state.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val error = repository.actualizarUsuario(id, s.nombre, s.correo, s.carrera)
            _state.update { it.copy(guardando = false, errorCorreo = error, guardado = error == null) }
        }
    }
}

@Composable
fun UserEditScreen(usuarioId: String, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "editar-$usuarioId") { c, _ -> UserEditViewModel(c.adminRepository, usuarioId) }
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.guardado) { if (state.guardado) onBack() }

    MapitaScreen(title = "Editar usuario", onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        val u = state.usuario
        when {
            state.cargando -> MapitaLoadingState()
            u == null -> MapitaEmptyState(Icons.Outlined.PersonSearch, "Usuario no encontrado", "Es posible que la cuenta se haya eliminado.", actionLabel = "Regresar", onAction = onBack)
            else -> Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MapitaStatusBadge(u.rol.etiqueta, BadgeTone.Brand)
                        MapitaStatusBadge("No. de control ${u.numControl}", BadgeTone.Neutral)
                    }
                    Text("El número de control y el rol los asigna Servicios Escolares y no se editan aquí.", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    MapitaTextField(state.nombre, vm::onNombre, "Nombre completo *", leadingIcon = Icons.Outlined.Badge, errorMessage = state.errorNombre, maxLength = 80)
                    MapitaTextField(state.correo, vm::onCorreo, "Correo institucional *", leadingIcon = Icons.Outlined.AlternateEmail, errorMessage = state.errorCorreo, keyboardType = KeyboardType.Email)
                    if (u.rol == Rol.ALUMNO) {
                        MapitaTextField(state.carrera, vm::onCarrera, "Carrera", leadingIcon = Icons.Outlined.School, maxLength = 80)
                    }
                    MapitaButton("Guardar cambios", onClick = vm::guardar, loading = state.guardando, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

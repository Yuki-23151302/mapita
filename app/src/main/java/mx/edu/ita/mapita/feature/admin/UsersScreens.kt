package mx.edu.ita.mapita.feature.admin

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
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

enum class FiltroUsuario(@param:StringRes val etiqueta: Int, val incluye: (Usuario) -> Boolean) {
    TODOS(R.string.users_filter_all, { true }),
    ALUMNOS(R.string.stats_students, { it.rol == Rol.ALUMNO }),
    DOCENTES(R.string.stats_teachers, { it.rol == Rol.MAESTRO }),
    INACTIVOS(R.string.users_filter_inactive, { !it.activo }),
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
    private val _aviso = MutableStateFlow<Texto?>(null)
    val aviso: StateFlow<Texto?> = _aviso.asStateFlow()

    private val resultados = texto.debounce(250).flatMapLatest { repository.buscarUsuarios(it) }

    val state: StateFlow<UsersUiState> = combine(texto, filtro, resultados) { t, f, lista ->
        UsersUiState(false, t, f, lista.filter(f.incluye))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UsersUiState())

    fun buscar(t: String) { texto.value = t }
    fun filtrar(f: FiltroUsuario) { filtro.value = f }

    fun cambiarActivo(u: Usuario) = viewModelScope.launch {
        repository.cambiarActivo(u.id, !u.activo)
        _aviso.value = texto(if (u.activo) R.string.users_disabled_msg else R.string.users_enabled_msg, u.nombre)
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

    val avisoTexto = aviso?.resolver()
    LaunchedEffect(avisoTexto) { avisoTexto?.let { snackbar.showSnackbar(it); vm.avisoMostrado() } }

    MapitaScreen(title = stringResource(R.string.users_title), onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        MapitaSearchBar(
            query = query,
            onQueryChange = { query = it; vm.buscar(it) },
            placeholder = stringResource(R.string.users_search),
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        MapitaFilterChipRow(
            options = FiltroUsuario.entries,
            selected = state.filtro,
            onSelect = vm::filtrar,
            label = { stringResource(it.etiqueta) },
            contentPadding = PaddingValues(horizontal = Spacing.lg),
        )
        when {
            state.cargando -> MapitaLoadingState()
            state.usuarios.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.PersonSearch,
                title = stringResource(R.string.users_no_match),
                message = if (state.texto.isBlank()) stringResource(R.string.users_no_match_filter) else stringResource(R.string.users_no_match_text, state.texto),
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
            title = stringResource(R.string.users_disable_title, Nombres.corto(u.nombre)),
            message = stringResource(R.string.users_disable_body),
            confirmLabel = stringResource(R.string.users_disable),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { vm.cambiarActivo(u); desactivar = null },
            dismissLabel = stringResource(R.string.action_cancel),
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
                MapitaStatusBadge(stringResource(u.rol.etiqueta), if (u.rol == Rol.MAESTRO) BadgeTone.Gold else BadgeTone.Brand)
                MapitaStatusBadge(stringResource(if (u.activo) R.string.users_active else R.string.users_inactive), if (u.activo) BadgeTone.Success else BadgeTone.Danger)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            MapitaButton(stringResource(R.string.action_edit), onClick = onEditar, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.Outlined.Edit, modifier = Modifier.weight(1f))
            MapitaButton(
                stringResource(if (u.activo) R.string.users_disable else R.string.users_enable),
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
    @param:StringRes val errorNombre: Int? = null,
    @param:StringRes val errorCorreo: Int? = null,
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
        val errNombre = if (s.nombre.trim().length < 3) R.string.users_err_name else null
        val errCorreo = validarCorreoInstitucional(s.correo)?.let { R.string.rec_err_domain }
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

    MapitaScreen(title = stringResource(R.string.users_edit_title), onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        val u = state.usuario
        when {
            state.cargando -> MapitaLoadingState()
            u == null -> MapitaEmptyState(Icons.Outlined.PersonSearch, stringResource(R.string.users_not_found), stringResource(R.string.users_not_found_body), actionLabel = stringResource(R.string.action_back), onAction = onBack)
            else -> Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        MapitaStatusBadge(stringResource(u.rol.etiqueta), BadgeTone.Brand)
                        MapitaStatusBadge(stringResource(R.string.users_control_badge, u.numControl), BadgeTone.Neutral)
                    }
                    Text(stringResource(R.string.users_fixed_fields), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    MapitaTextField(state.nombre, vm::onNombre, stringResource(R.string.users_name_req), leadingIcon = Icons.Outlined.Badge, errorMessage = state.errorNombre?.let { stringResource(it) }, maxLength = 80)
                    MapitaTextField(state.correo, vm::onCorreo, stringResource(R.string.users_email_req), leadingIcon = Icons.Outlined.AlternateEmail, errorMessage = state.errorCorreo?.let { stringResource(it) }, keyboardType = KeyboardType.Email)
                    if (u.rol == Rol.ALUMNO) {
                        MapitaTextField(state.carrera, vm::onCarrera, stringResource(R.string.users_career), leadingIcon = Icons.Outlined.School, maxLength = 80)
                    }
                    MapitaButton(stringResource(R.string.action_save_changes), onClick = vm::guardar, loading = state.guardando, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

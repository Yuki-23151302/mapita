package mx.edu.ita.mapita.feature.rate

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.BuildConfig
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.ui.Idioma
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection.Resultado
import mx.edu.ita.mapita.data.remote.firestore.FirestoreRemoto
import mx.edu.ita.mapita.data.remote.firestore.ValoracionDto
import java.time.LocalDateTime

data class RateUiState(
    val cargando: Boolean = true,
    val estrellas: Int = 0,
    val comentario: String = "",
    /** Hay una valoración guardada en la nube (se puede modificar o eliminar). */
    val existe: Boolean = false,
    val guardando: Boolean = false,
    @param:StringRes val aviso: Int? = null,
)

/**
 * Valoración de la app en Cloud Firestore (`valoraciones/{uid}`), con las cuatro
 * operaciones: consultar al abrir, registrar, modificar y eliminar.
 */
class RateViewModel(
    private val remoto: FirestoreCollection<ValoracionDto>,
    private val rol: Rol,
    private val usuarioId: String?,
) : ViewModel() {
    private val _state = MutableStateFlow(RateUiState())
    val state: StateFlow<RateUiState> = _state.asStateFlow()
    private var uid: String? = null

    init {
        viewModelScope.launch {
            uid = remoto.uid()
            val guardada = uid?.let { remoto.obtener(it) }                       // Consultar
            _state.update {
                if (guardada == null) it.copy(cargando = false, aviso = if (uid == null) R.string.rate_offline else null)
                else it.copy(cargando = false, estrellas = guardada.estrellas, comentario = guardada.comentario, existe = true)
            }
        }
    }

    fun onEstrellas(n: Int) = _state.update { it.copy(estrellas = n, aviso = null) }
    fun onComentario(t: String) = _state.update { it.copy(comentario = t.take(MAX_COMENTARIO), aviso = null) }
    fun avisoMostrado() = _state.update { it.copy(aviso = null) }

    fun guardar() {
        val s = _state.value
        if (s.estrellas == 0 || s.guardando) return
        _state.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val id = uid ?: remoto.uid().also { uid = it }
            val r = if (id == null) Resultado.ERROR else remoto.guardar(                // Registrar / modificar
                id,
                ValoracionDto(
                    estrellas = s.estrellas,
                    comentario = s.comentario.trim(),
                    rol = rol.name,
                    usuarioId = usuarioId,
                    idioma = Idioma.actual().etiqueta,
                    versionApp = BuildConfig.VERSION_NAME,
                    actualizadoEn = LocalDateTime.now().toString(),
                ),
            )
            _state.update {
                it.copy(
                    guardando = false,
                    existe = r != Resultado.ERROR || it.existe,
                    aviso = when (r) {
                        Resultado.CONFIRMADO -> if (s.existe) R.string.rate_updated else R.string.rate_saved
                        Resultado.EN_COLA -> R.string.rate_queued
                        Resultado.ERROR -> R.string.rate_offline
                    },
                )
            }
        }
    }

    fun eliminar() {
        val id = uid ?: return
        _state.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val r = remoto.eliminar(id)                                                 // Eliminar
            _state.update {
                if (r == Resultado.ERROR) it.copy(guardando = false, aviso = R.string.rate_offline)
                else RateUiState(cargando = false, aviso = R.string.rate_deleted)
            }
        }
    }

    companion object {
        const val MAX_COMENTARIO = 300
    }
}

/** «Valoración de la app»: estrellas, comentario y acciones guardar/eliminar. */
@Composable
fun RateAppScreen(rol: Rol, usuarioId: String?, onBack: () -> Unit) {
    val vm = mapitaViewModel { _, _ -> RateViewModel(FirestoreRemoto.valoraciones, rol, usuarioId) }
    val s by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarBorrar by rememberSaveable { mutableStateOf(false) }
    val aviso = s.aviso?.let { stringResource(it) }
    LaunchedEffect(aviso) { if (aviso != null) { snackbar.showSnackbar(aviso); vm.avisoMostrado() } }
    val horizontal = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    MapitaScreen(title = stringResource(R.string.rate_title), onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        if (s.cargando || s.guardando) LinearProgressIndicator(Modifier.fillMaxWidth())
        Box(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MapitaCard {
                    Text(stringResource(R.string.rate_question), style = MaterialTheme.typography.titleMedium)
                    Estrellas(s.estrellas, vm::onEstrellas, enabled = !s.cargando)
                    Text(
                        stringResource(etiquetaEstrellas(s.estrellas)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MapitaTheme.colors.textSecondary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                MapitaTextField(
                    s.comentario, vm::onComentario, stringResource(R.string.rate_comment),
                    supportingText = "${s.comentario.length}/${RateViewModel.MAX_COMENTARIO}",
                    singleLine = false, minLines = if (horizontal) 2 else 4, enabled = !s.cargando,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Icon(if (s.existe) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff, contentDescription = null, tint = MapitaTheme.colors.textSecondary)
                    Text(
                        stringResource(if (s.existe) R.string.rate_status_saved else R.string.rate_status_new),
                        style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary,
                    )
                }
                MapitaButton(
                    text = stringResource(if (s.existe) R.string.rate_update else R.string.rate_send),
                    onClick = vm::guardar,
                    enabled = s.estrellas > 0 && !s.cargando,
                    loading = s.guardando,
                    leadingIcon = Icons.Outlined.CloudUpload,
                )
                if (s.existe) {
                    MapitaButton(
                        text = stringResource(R.string.rate_delete),
                        onClick = { confirmarBorrar = true },
                        style = MapitaButtonStyle.Outlined,
                        enabled = !s.guardando,
                        leadingIcon = Icons.Outlined.DeleteOutline,
                    )
                }
                Text(stringResource(R.string.rate_privacy), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
        }
    }

    if (confirmarBorrar) {
        MapitaDialog(
            icon = Icons.Outlined.DeleteOutline,
            iconTint = MapitaTheme.colors.danger,
            title = stringResource(R.string.rate_delete_title),
            message = stringResource(R.string.rate_delete_body),
            confirmLabel = stringResource(R.string.rate_delete),
            confirmStyle = MapitaButtonStyle.Danger,
            onConfirm = { confirmarBorrar = false; vm.eliminar() },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { confirmarBorrar = false },
        )
    }
}

@StringRes
private fun etiquetaEstrellas(n: Int) = when (n) {
    1 -> R.string.rate_1; 2 -> R.string.rate_2; 3 -> R.string.rate_3; 4 -> R.string.rate_4; 5 -> R.string.rate_5
    else -> R.string.rate_0
}

@Composable
private fun Estrellas(valor: Int, onChange: (Int) -> Unit, enabled: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        (1..5).forEach { n ->
            val desc = stringResource(R.string.rate_star_cd, n)
            Box(
                Modifier.size(Sizing.MinTouchTarget + 8.dp)
                    .selectable(selected = n == valor, enabled = enabled, role = Role.RadioButton) { onChange(n) }
                    .semantics { contentDescription = desc },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (n <= valor) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = if (n <= valor) MapitaTheme.colors.gold else MapitaTheme.colors.textSecondary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
    }
}

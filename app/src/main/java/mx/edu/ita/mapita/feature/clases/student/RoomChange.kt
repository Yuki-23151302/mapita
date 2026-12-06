package mx.edu.ita.mapita.feature.clases.student

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.AvisoCambioSalon
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AcademicRepository

class RoomChangeViewModel(private val repository: AcademicRepository, alumnoId: String) : ViewModel() {
    /** El aviso más reciente sin atender (se muestran de uno en uno). */
    val aviso: StateFlow<AvisoCambioSalon?> = repository.avisosPendientes(alumnoId)
        .map { it.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun marcarVisto(id: Long) = viewModelScope.launch { repository.marcarAvisoVisto(id) }
}

/**
 * Aviso emergente «Cambio de Salón» (RF-07, Figura A.8). Se muestra sobre
 * cualquier sección del alumno; «Trazar nueva ruta» lleva al salón nuevo.
 */
@Composable
fun RoomChangeOverlay(alumnoId: String, onTrazarRuta: (edificioId: String, salonId: String) -> Unit) {
    val vm = mapitaViewModel(key = "avisos-$alumnoId") { c, _ -> RoomChangeViewModel(c.academicRepository, alumnoId) }
    val aviso by vm.aviso.collectAsStateWithLifecycle()
    val a = aviso ?: return

    MapitaDialog(
        icon = Icons.Outlined.SwapHoriz,
        iconTint = MapitaTheme.colors.gold,
        title = stringResource(R.string.room_title),
        message = stringResource(R.string.room_body, a.materia),
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaStatusBadge(stringResource(R.string.room_before, a.salonAnterior), BadgeTone.Neutral)
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = stringResource(R.string.room_changed_to))
                }
                MapitaStatusBadge(stringResource(R.string.room_now, a.edificioNuevo, a.salonNuevo.nombre), BadgeTone.Gold)
                Text(
                    stringResource(R.string.room_notice_of, Formatos.piso(a.salonNuevo.piso), Formatos.fechaHora(a.fecha)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MapitaTheme.colors.textSecondary,
                )
            }
        },
        confirmLabel = stringResource(R.string.room_route),
        confirmIcon = Icons.Outlined.Directions,
        onConfirm = {
            vm.marcarVisto(a.id)
            onTrazarRuta(a.salonNuevo.edificioId, a.salonNuevo.id)
        },
        dismissLabel = stringResource(R.string.action_understood),
        onDismiss = { vm.marcarVisto(a.id) },
    )
}

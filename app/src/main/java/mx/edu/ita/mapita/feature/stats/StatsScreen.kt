package mx.edu.ita.mapita.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaMetricTile
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.ResumenMateria
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.data.repository.EventRepository
import mx.edu.ita.mapita.data.repository.Indicadores
import java.time.YearMonth

data class Estadisticas(
    val indicadores: Indicadores = Indicadores(),
    val eventosPorCategoria: Map<CategoriaEvento, Int> = emptyMap(),
    /** Solo para el alumno: asistencia por materia. */
    val asistencia: List<ResumenMateria> = emptyList(),
)

class StatsViewModel(admin: AdminRepository, eventos: EventRepository, academico: AcademicRepository, alumnoId: String?) : ViewModel() {
    private val asistencia: Flow<List<ResumenMateria>> = alumnoId?.let { academico.resumenAsistencia(it) } ?: flowOf(emptyList())
    val estado: StateFlow<Estadisticas> = combine(admin.indicadores(), eventos.proximos(), asistencia) { ind, ev, asis ->
        Estadisticas(ind, ev.groupingBy { it.categoria }.eachCount(), asis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Estadisticas())
}

/**
 * «Estadísticas»: cifras del campus, reportes por estado y por mes, eventos por
 * categoría y, para el alumno, su asistencia por materia. Gráficas de barras
 * dibujadas con Compose; en horizontal se acomodan en dos columnas.
 */
@Composable
fun StatsScreen(alumnoId: String?, onBack: () -> Unit) {
    val vm = mapitaViewModel(key = "stats-$alumnoId") { c, _ -> StatsViewModel(c.adminRepository, c.eventRepository, c.academicRepository, alumnoId) }
    val e by vm.estado.collectAsStateWithLifecycle()
    val horizontal = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val ind = e.indicadores

    MapitaScreen(title = stringResource(R.string.stats_title), onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (horizontal) Sizing.ContentMaxWidth * 2 else Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                MapitaSectionHeader(stringResource(R.string.stats_campus))
                val tiles = listOf(
                    Triple(R.string.stats_buildings, ind.edificios, Icons.Outlined.Apartment),
                    Triple(R.string.stats_rooms, ind.salones, Icons.Outlined.MeetingRoom),
                    Triple(R.string.stats_teachers, ind.docentes, Icons.Outlined.Groups),
                    Triple(R.string.stats_students, ind.alumnos, Icons.Outlined.School),
                )
                tiles.chunked(if (horizontal) 4 else 2).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        fila.forEach { (l, v, i) -> MapitaMetricTile(stringResource(l), "$v", i, Modifier.weight(1f), style = MapitaCardStyle.Surface) }
                    }
                }

                val reportes: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        MapitaSectionHeader(stringResource(R.string.stats_reports_by_state, ind.totalReportes))
                        MapitaCard {
                            val max = ind.porEstado.values.maxOrNull() ?: 0
                            EstadoReporte.entries.forEach { est ->
                                BarraHorizontal(stringResource(est.etiqueta), ind.porEstado[est] ?: 0, max, colorEstado(est))
                            }
                        }
                        MapitaSectionHeader(stringResource(R.string.stats_reports_by_month))
                        MapitaCard { Columnas(ind.tendencia) }
                    }
                }
                val eventos: @Composable (Modifier) -> Unit = { m ->
                    Column(m, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        MapitaSectionHeader(stringResource(R.string.stats_events_by_category))
                        MapitaCard {
                            val max = e.eventosPorCategoria.values.maxOrNull() ?: 0
                            if (max == 0) Text(stringResource(R.string.stats_no_events), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary)
                            else CategoriaEvento.entries.filter { (e.eventosPorCategoria[it] ?: 0) > 0 }.forEach { c ->
                                BarraHorizontal(stringResource(c.etiqueta), e.eventosPorCategoria[c] ?: 0, max, MaterialTheme.colorScheme.secondary)
                            }
                        }
                        if (e.asistencia.isNotEmpty()) {
                            MapitaSectionHeader(stringResource(R.string.stats_attendance))
                            MapitaCard {
                                e.asistencia.forEach { r ->
                                    BarraHorizontal(r.materia, r.porcentaje, 100, if (r.porcentaje >= 80) MapitaTheme.colors.success else MapitaTheme.colors.danger, sufijo = "%")
                                }
                            }
                        }
                    }
                }
                if (horizontal) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) { reportes(Modifier.weight(1f)); eventos(Modifier.weight(1f)) }
                } else { reportes(Modifier); eventos(Modifier) }
            }
        }
    }
}

@Composable
private fun colorEstado(e: EstadoReporte): Color = when (e) {
    EstadoReporte.PENDIENTE -> MapitaTheme.colors.warning
    EstadoReporte.EN_REVISION, EstadoReporte.EN_REPARACION -> MapitaTheme.colors.info
    EstadoReporte.RESUELTO -> MapitaTheme.colors.success
    EstadoReporte.RECHAZADO -> MapitaTheme.colors.danger
}

@Composable
private fun BarraHorizontal(etiqueta: String, valor: Int, max: Int, color: Color, sufijo: String = "") {
    Column(Modifier.clearAndSetSemantics { contentDescription = "$etiqueta: $valor$sufijo" }) {
        Row {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$valor$sufijo", style = MaterialTheme.typography.labelLarge)
        }
        Box(Modifier.fillMaxWidth().height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)) {
            if (max > 0 && valor > 0) {
                Box(Modifier.fillMaxWidth(valor.toFloat() / max).fillMaxHeight().background(color, MaterialTheme.shapes.small))
            }
        }
    }
}

@Composable
private fun Columnas(puntos: List<Pair<YearMonth, Int>>) {
    val max = (puntos.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        puntos.forEach { (mes, n) ->
            val nombre = Formatos.mesCorto(mes)
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$nombre: $n" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text("$n", style = MaterialTheme.typography.labelMedium)
                Box(Modifier.width(22.dp).height((90 * n / max).coerceAtLeast(2).dp).background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
                Text(nombre, style = MaterialTheme.typography.labelSmall, color = MapitaTheme.colors.textSecondary, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

package mx.edu.ita.mapita.feature.admin

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaMetricTile
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.data.repository.Indicadores
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class AdminDashboardViewModel(repository: AdminRepository) : ViewModel() {
    val indicadores: StateFlow<Indicadores?> = repository.indicadores()
        .map<Indicadores, Indicadores?> { it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/**
 * «Panel, Administrador» (RF-13, Figura A.14): indicadores generales arriba,
 * tendencia de reportes y accesos a la gestión de usuarios, eventos y mapa.
 */
@Composable
fun AdminDashboardScreen(
    onVerReportes: () -> Unit,
    onUsuarios: () -> Unit,
    onEventos: () -> Unit,
    onMapa: () -> Unit,
) {
    val vm = mapitaViewModel { c, _ -> AdminDashboardViewModel(c.adminRepository) }
    val ind by vm.indicadores.collectAsStateWithLifecycle()

    MapitaScreen(title = stringResource(R.string.admin_panel_title), contentWindowInsets = WindowInsets.statusBars) {
        val i = ind ?: run { MapitaLoadingState(); return@MapitaScreen }
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                MapitaSectionHeader(stringResource(R.string.admin_map), icon = Icons.Outlined.Map)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaMetricTile(stringResource(R.string.admin_buildings_areas), "${i.edificios}", Icons.Outlined.Apartment, Modifier.weight(1f), MapitaCardStyle.Highlighted)
                    MapitaMetricTile(stringResource(R.string.stats_rooms), "${i.salones}", Icons.Outlined.MeetingRoom, Modifier.weight(1f), MapitaCardStyle.Highlighted)
                }
                MapitaSectionHeader(stringResource(R.string.admin_users), icon = Icons.Outlined.Groups)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaMetricTile(stringResource(R.string.stats_teachers), "%,d".format(Formatos.locale, i.docentes), Icons.Outlined.School, Modifier.weight(1f), onClick = onUsuarios)
                    MapitaMetricTile(stringResource(R.string.stats_students), "%,d".format(Formatos.locale, i.alumnos), Icons.Outlined.Groups, Modifier.weight(1f), onClick = onUsuarios)
                }

                MapitaSectionHeader(stringResource(R.string.admin_recent_incidents), actionLabel = stringResource(R.string.admin_attend), onAction = onVerReportes)
                MapitaCard(style = MapitaCardStyle.Brand, onClick = onVerReportes) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Contador(stringResource(R.string.admin_pending), i.pendientes)
                        Contador(stringResource(R.string.admin_in_progress), i.enAtencion)
                        Contador(stringResource(R.string.admin_resolved), i.resueltos)
                    }
                    Text(stringResource(R.string.admin_total, i.totalReportes), style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.End))
                }

                MapitaSectionHeader(stringResource(R.string.admin_trend))
                TrendLine(i.tendencia)

                MapitaSectionHeader(stringResource(R.string.admin_management))
                MapitaCard {
                    AccesoGestion(Icons.Outlined.ManageAccounts, stringResource(R.string.admin_users_title), stringResource(R.string.admin_users_desc), onUsuarios)
                    HorizontalDivider()
                    AccesoGestion(Icons.Outlined.Event, stringResource(R.string.admin_events_title), stringResource(R.string.admin_events_desc), onEventos)
                    HorizontalDivider()
                    AccesoGestion(Icons.Outlined.Map, stringResource(R.string.admin_map_title), stringResource(R.string.admin_map_desc), onMapa)
                }
            }
        }
    }
}

@Composable
private fun Contador(label: String, valor: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$valor", style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AccesoGestion(icon: ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget + Spacing.sm).padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
        }
    }
}

/** Gráfica de línea con área (Figma: «Tendencia de Reportes (Mes)»). */
@Composable
private fun TrendLine(puntos: List<Pair<YearMonth, Int>>) {
    val linea = MaterialTheme.colorScheme.secondary
    val relleno = MapitaTheme.colors.brandMint
    val guia = MaterialTheme.colorScheme.outlineVariant
    val max = (puntos.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val mes = { ym: YearMonth -> Formatos.mesCorto(ym) }
    val descripcion = puntos.joinToString { "${mes(it.first)}: ${it.second}" }

    val cd = stringResource(R.string.admin_trend_cd, descripcion)
    MapitaCard(modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = cd }) {
        Row(Modifier.fillMaxWidth()) {
            puntos.forEach { (_, n) -> Text("$n", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            if (puntos.isEmpty()) return@Canvas
            val paso = size.width / puntos.size
            val pts = puntos.mapIndexed { idx, (_, n) -> Offset(paso * idx + paso / 2, size.height - size.height * n / max * 0.9f) }
            listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                drawLine(guia, Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f)
            }
            val area = Path().apply {
                moveTo(pts.first().x, size.height)
                pts.forEach { lineTo(it.x, it.y) }
                lineTo(pts.last().x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(relleno.copy(alpha = 0.45f), relleno.copy(alpha = 0.05f))))
            val trazo = Path().apply { pts.forEachIndexed { k, p -> if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
            drawPath(trazo, linea, style = Stroke(width = 6f, cap = StrokeCap.Round))
            pts.forEach { drawCircle(linea, radius = 8f, center = it) }
        }
        Row(Modifier.fillMaxWidth()) {
            puntos.forEach { (ym, _) -> Text(mes(ym), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }
}

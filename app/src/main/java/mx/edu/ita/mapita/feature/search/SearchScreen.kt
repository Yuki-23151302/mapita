package mx.edu.ita.mapita.feature.search

import mx.edu.ita.mapita.core.ui.Formatos
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.mapLatest
import androidx.compose.material.icons.outlined.Place
import mx.edu.ita.mapita.core.map.LugarMapa
import mx.edu.ita.mapita.core.map.LugaresMapa
import mx.edu.ita.mapita.core.map.BuscadorCampus
import mx.edu.ita.mapita.core.map.MapFileStorage
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Salon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaEmptyState
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaOfflineBanner
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.component.MapitaSearchBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.CampusRepository
import mx.edu.ita.mapita.data.repository.MotorBusqueda
import mx.edu.ita.mapita.data.repository.ResultadoBusqueda
import mx.edu.ita.mapita.data.repository.SearchRepository
import mx.edu.ita.mapita.data.repository.TeacherRepository
import mx.edu.ita.mapita.data.repository.TipoResultado

data class SearchUiState(
    val texto: String = "",
    val categoria: CategoriaUbicacion? = null,
    val resultados: List<ResultadoBusqueda> = emptyList(),
    val recientes: List<ResultadoBusqueda> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    campus: CampusRepository,
    academico: AcademicRepository,
    docente: TeacherRepository,
    private val busquedas: SearchRepository,
    mapa: MapFileStorage,
    usuarioId: String?,
    rol: Rol,
) : ViewModel() {
    private val texto = MutableStateFlow("")
    private val categoria = MutableStateFlow<CategoriaUbicacion?>(null)
    private val clases = when {
        usuarioId != null && rol == Rol.ALUMNO -> academico.clasesDeAlumno(usuarioId)
        usuarioId != null && rol == Rol.MAESTRO -> docente.clasesDeDocente(usuarioId)
        else -> flowOf(emptyList<Clase>())
    }
    /** Mapa instalado (o el incluido en la app): de él salen los lugares y los salones dibujados. */
    private val mapaDatos = mapa.instalado.mapLatest { mapa.leerDatos() }
    private val datos = combine(campus.edificios(), campus.todosLosSalones(), clases, mapaDatos) { e, s, c, m ->
        if (m == null) return@combine Datos(e, s, c, emptyList())
        // Misma búsqueda que la barra del mapa: salones, laboratorios, oficinas y edificios dibujados,
        // además de baños, accesos, cafeterías, servicios y carreras.
        val lugares = LugaresMapa.lugares(m) + LugaresMapa.espaciosBuscables(m, e.map(Edificio::id))
        // Un salón del catálogo que ya está dibujado (CCB, Aula 12…) sale una vez: el del mapa, que abre su ubicación exacta.
        val buscador = BuscadorCampus(m)
        val salones = s.filter { salon -> buscador.resolver(salon.edificioId, salon.nombre)?.espacioId == null }
        Datos(e, salones, c, lugares)
    }

    private data class Datos(val edificios: List<Edificio>, val salones: List<Salon>, val clases: List<Clase>, val lugares: List<LugarMapa>)

    val state: StateFlow<SearchUiState> = combine(texto, categoria, datos, busquedas.recientes) { t, cat, d, rec ->
        SearchUiState(t, cat, MotorBusqueda.buscar(t, cat, d.edificios, d.salones, d.clases, d.lugares), rec)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onTexto(t: String) { texto.value = t }
    fun onCategoria(c: CategoriaUbicacion?) { categoria.value = c }
    fun elegir(r: ResultadoBusqueda) = viewModelScope.launch { busquedas.recordar(r) }
    fun borrarRecientes() = viewModelScope.launch { busquedas.borrar() }
}

/**
 * «Barra de Búsqueda» y «Categorías» (RF-04, CP-04): sugerencias mientras se
 * escribe, búsquedas recientes, filtro por categoría y estado sin resultados.
 * Funciona sin conexión con los datos guardados.
 */
@Composable
fun SearchScreen(
    usuarioId: String?,
    rol: Rol,
    onBack: () -> Unit,
    onElegir: (edificioId: String, salonId: String?) -> Unit,
    onElegirLugar: (elementoId: String) -> Unit,
) {
    val vm = mapitaViewModel(key = "buscar-$usuarioId") { c, _ ->
        SearchViewModel(c.campusRepository, c.academicRepository, c.teacherRepository, c.searchRepository, c.mapFileStorage, usuarioId, rol)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }

    val elegir: (ResultadoBusqueda) -> Unit = {
        vm.elegir(it)
        if (it.tipo == TipoResultado.LUGAR) onElegirLugar(it.id) else onElegir(it.edificioId, it.salonId)
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).imePadding()) {
        MapitaOfflineBanner(visible = !LocalEnLinea.current)
        MapitaSearchBar(
            query = state.texto,
            onQueryChange = vm::onTexto,
            onBack = onBack,
            focusRequester = foco,
            onSearch = { state.resultados.firstOrNull()?.let(elegir) },
            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        MapitaFilterChipRow(
            options = listOf<CategoriaUbicacion?>(null) + CategoriaUbicacion.entries,
            selected = state.categoria,
            onSelect = vm::onCategoria,
            label = { if (it == null) stringResource(R.string.search_all) else stringResource(it.etiqueta) },
            contentPadding = PaddingValues(horizontal = Spacing.lg),
        )
        val sinConsulta = state.texto.isBlank() && state.categoria == null
        when {
            sinConsulta && state.recientes.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.TravelExplore,
                title = stringResource(R.string.search_where),
                message = stringResource(R.string.search_where_body),
            )
            sinConsulta -> LazyColumn(contentPadding = PaddingValues(Spacing.lg)) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MapitaSectionHeader(stringResource(R.string.search_recent), modifier = Modifier.weight(1f))
                        MapitaTextButton(stringResource(R.string.action_clear), onClick = vm::borrarRecientes)
                    }
                }
                items(state.recientes, key = { "r-" + it.id }) { ResultRow(it, reciente = true, onClick = { elegir(it) }) }
            }
            state.resultados.isEmpty() -> MapitaEmptyState(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(R.string.search_no_results, state.texto.ifBlank { state.categoria?.let { stringResource(it.etiqueta) }.orEmpty() }),
                message = stringResource(R.string.search_no_results_hint),
            )
            else -> LazyColumn(contentPadding = PaddingValues(Spacing.lg)) {
                item { MapitaSectionHeader(stringResource(R.string.search_suggestions, state.resultados.size)) }
                items(state.resultados, key = { it.tipo.name + it.id }) { ResultRow(it, reciente = false, onClick = { elegir(it) }) }
            }
        }
    }
}

@Composable
private fun ResultRow(r: ResultadoBusqueda, reciente: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.background) {
        Column {
            Row(
                Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget + Spacing.md).padding(vertical = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Icon(
                    when {
                        reciente -> Icons.Outlined.History
                        r.tipo == TipoResultado.CLASE -> Icons.Outlined.CalendarMonth
                        r.tipo == TipoResultado.SALON -> Icons.Outlined.MeetingRoom
                        r.tipo == TipoResultado.LUGAR && r.categoria in ESPACIOS_INTERIORES -> Icons.Outlined.MeetingRoom
                        r.tipo == TipoResultado.LUGAR && r.categoria == null -> Icons.Outlined.Apartment
                        r.tipo == TipoResultado.LUGAR -> Icons.Outlined.Place
                        else -> Icons.Outlined.Apartment
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Column(Modifier.weight(1f)) {
                    Text(r.titulo, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        when (r.tipo) {
                            TipoResultado.CLASE -> stringResource(R.string.search_your_class, r.subtitulo)
                            TipoResultado.SALON -> stringResource(R.string.search_room, r.subtitulo, Formatos.piso(r.numero ?: 0))
                            TipoResultado.EDIFICIO -> stringResource(R.string.search_building, r.categoria?.let { stringResource(it.etiqueta) }.orEmpty(), r.numero ?: 1)
                            TipoResultado.LUGAR -> listOfNotNull(
                                r.categoria?.let { stringResource(it.etiqueta) },
                                r.subtitulo.takeIf { it.isNotBlank() },
                                r.numero?.let { stringResource(R.string.map_floor, it) },
                            ).joinToString(" · ")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MapitaTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider()
        }
    }
}

/** Lugares del mapa que son un cuarto (se muestran con el icono de salón). */
private val ESPACIOS_INTERIORES = setOf(CategoriaUbicacion.AULAS, CategoriaUbicacion.LABORATORIOS, CategoriaUbicacion.OFICINAS)

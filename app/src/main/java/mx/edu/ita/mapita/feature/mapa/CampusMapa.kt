package mx.edu.ita.mapita.feature.mapa

import android.annotation.SuppressLint
import android.graphics.RectF
import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterCenterFocus
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.map.CampusMapStyle
import mx.edu.ita.mapita.core.map.CampusMapaDatos
import mx.edu.ita.mapita.core.map.ColoresMapa
import mx.edu.ita.mapita.core.map.ElementoMapa
import mx.edu.ita.mapita.core.map.LimitesMapa
import mx.edu.ita.mapita.core.map.MapFileStorage
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer

/** Estado del mapa que se dibuja (el instalado por el administrador o el incluido en la app). */
sealed interface EstadoMapa {
    data object Cargando : EstadoMapa
    data object SinMapa : EstadoMapa
    data class Listo(val datos: CampusMapaDatos) : EstadoMapa
}

@OptIn(ExperimentalCoroutinesApi::class)
class CampusMapViewModel(storage: MapFileStorage) : ViewModel() {
    /** Se vuelve a leer cada vez que el administrador instala un mapa nuevo. */
    val estado: StateFlow<EstadoMapa> = storage.instalado
        .mapLatest { storage.leerDatos()?.let(EstadoMapa::Listo) ?: EstadoMapa.SinMapa }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoMapa.Cargando)
}

private const val INCLINACION_3D = 55.0
private val EDIFICACIONES = setOf("edificio", "anexo", "caseta")

/**
 * Mapa 3D del campus con MapLibre, sin conexión. Tocar un elemento lo resalta y abre su ficha
 * (nombre, clave, pisos, uso y actividades). [sinMapa] se muestra si no hay GeoJSON.
 * [onAmpliar] agrega un botón para abrir el mapa a pantalla completa (se usa en Inicio).
 */
@Composable
fun CampusMapa(
    modifier: Modifier = Modifier,
    onAmpliar: (() -> Unit)? = null,
    sinMapa: @Composable () -> Unit,
) {
    val vm = mapitaViewModel { c, _ -> CampusMapViewModel(c.mapFileStorage) }
    when (val e = vm.estado.collectAsStateWithLifecycle().value) {
        EstadoMapa.Cargando -> Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        EstadoMapa.SinMapa -> Box(modifier) { sinMapa() }
        is EstadoMapa.Listo -> MapaCampus3D(e.datos, modifier, onAmpliar)
    }
}

@Composable
private fun MapaCampus3D(datos: CampusMapaDatos, modifier: Modifier, onAmpliar: (() -> Unit)?) {
    val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colores = if (oscuro) ColoresMapa.OSCURO else ColoresMapa.CLARO
    var seleccionId by rememberSaveable { mutableStateOf<String?>(null) }
    var vista3d by rememberSaveable { mutableStateOf(true) }
    var mapa by remember { mutableStateOf<MapLibreMap?>(null) }
    var estilo by remember { mutableStateOf<Style?>(null) }
    val datosActuales by rememberUpdatedState(datos)
    val margen = with(LocalDensity.current) { 24.dp.roundToPx() }

    val mapView = rememberMapViewConCiclo()
    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            m.uiSettings.apply {
                isAttributionEnabled = false
                isLogoEnabled = false
                isRotateGesturesEnabled = true
                compassGravity = Gravity.TOP or Gravity.START
                setCompassMargins(margen / 2, margen / 2, 0, 0)
            }
            m.addOnMapClickListener { punto ->
                val p = m.projection.toScreenLocation(punto)
                val r = margen / 2f
                val tocados = m.queryRenderedFeatures(RectF(p.x - r, p.y - r, p.x + r, p.y + r), *CampusMapStyle.CAPAS_TOCABLES)
                    .mapNotNull { f -> runCatching { f.getStringProperty("id") }.getOrNull() }
                    .mapNotNull { datosActuales.elementos[it] }
                seleccionId = tocados.minByOrNull { prioridad(it.tipo) }?.id
                true
            }
            mapa = m
        }
    }
    // Estilo nuevo cuando cambia el mapa instalado o el tema.
    LaunchedEffect(mapa, datos, colores) {
        val m = mapa ?: return@LaunchedEffect
        estilo = null
        m.setStyle(Style.Builder().fromJson(CampusMapStyle.json(datos.texto, colores))) { s ->
            estilo = s
            datos.limites?.let { mapView.post { encuadrar(m, it, if (vista3d) INCLINACION_3D else 0.0, margen, animar = false) } }
        }
    }
    LaunchedEffect(estilo, seleccionId) {
        val s = estilo ?: return@LaunchedEffect
        val elegido = seleccionId?.let(datos.elementos::get)
        val esEdificacion = elegido?.tipo in EDIFICACIONES
        fun filtro(activo: Boolean) = Expression.eq(Expression.get("id"), Expression.literal(if (activo) elegido!!.id else ""))
        (s.getLayer("sel-extrusion") as? FillExtrusionLayer)?.setFilter(filtro(elegido != null && esEdificacion))
        (s.getLayer("sel-relleno") as? FillLayer)?.setFilter(filtro(elegido != null && !esEdificacion))
        (s.getLayer("sel-borde") as? LineLayer)?.setFilter(filtro(elegido != null))
    }
    LaunchedEffect(mapa, vista3d) {
        mapa?.animateCamera(CameraUpdateFactory.tiltTo(if (vista3d) INCLINACION_3D else 0.0), 600)
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.TopEnd).padding(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            onAmpliar?.let {
                SmallFloatingActionButton(onClick = it) {
                    Icon(Icons.Outlined.OpenInFull, contentDescription = stringResource(R.string.map_open_full))
                }
            }
            SmallFloatingActionButton(onClick = { vista3d = !vista3d }) {
                Icon(
                    if (vista3d) Icons.Outlined.Map else Icons.Outlined.ViewInAr,
                    contentDescription = stringResource(if (vista3d) R.string.map_view_2d else R.string.map_view_3d),
                )
            }
            SmallFloatingActionButton(onClick = {
                val m = mapa ?: return@SmallFloatingActionButton
                datos.limites?.let { encuadrar(m, it, if (vista3d) INCLINACION_3D else 0.0, margen, animar = true) }
            }) {
                Icon(Icons.Outlined.FilterCenterFocus, contentDescription = stringResource(R.string.map_recenter))
            }
        }
        val elegido = seleccionId?.let(datos.elementos::get)
        AnimatedVisibility(
            visible = elegido != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            // Se conserva el último elemento durante la animación de salida.
            val ultimo = remember { mutableStateOf<ElementoMapa?>(null) }
            if (elegido != null) ultimo.value = elegido
            ultimo.value?.let { FichaElemento(it, datos, onCerrar = { seleccionId = null }) }
        }
    }
}

/** Puertas y puntos ganan a edificios, y edificios a las áreas que tienen debajo. */
private fun prioridad(tipo: String) = when (tipo) {
    "puerta" -> 0
    "escalera", "rampa", "elevador", "cuarto", "ventana", "poi" -> 1
    in EDIFICACIONES -> 2
    else -> 3
}

private fun encuadrar(m: MapLibreMap, l: LimitesMapa, inclinacion: Double, margen: Int, animar: Boolean) {
    val caja = LatLngBounds.from(l.norte, l.este, l.sur, l.oeste)
    val base = m.getCameraForLatLngBounds(caja, intArrayOf(margen, margen, margen, margen)) ?: return
    val camara = CameraPosition.Builder(base).tilt(inclinacion).bearing(0.0).build()
    // No dejar que el usuario se pierda lejos del plantel.
    m.setLatLngBoundsForCameraTarget(caja)
    m.setMinZoomPreference(base.zoom - 1)
    if (animar) m.animateCamera(CameraUpdateFactory.newCameraPosition(camara), 600)
    else m.moveCamera(CameraUpdateFactory.newCameraPosition(camara))
}

/** MapView que sigue el ciclo de vida de la pantalla (MapLibre lo exige para liberar OpenGL). */
@SuppressLint("ComposableNaming")
@Composable
private fun rememberMapViewConCiclo(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(null) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        var iniciado = false
        var reanudado = false
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_START -> { mapView.onStart(); iniciado = true }
                Lifecycle.Event.ON_RESUME -> { mapView.onResume(); reanudado = true }
                Lifecycle.Event.ON_PAUSE -> { mapView.onPause(); reanudado = false }
                Lifecycle.Event.ON_STOP -> { mapView.onStop(); iniciado = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observador)
        onDispose {
            lifecycle.removeObserver(observador)
            if (reanudado) mapView.onPause()
            if (iniciado) mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}

@Composable
private fun FichaElemento(e: ElementoMapa, datos: CampusMapaDatos, onCerrar: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(Spacing.sm).heightIn(max = 280.dp),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(e.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        listOfNotNull(
                            stringResource(etiquetaTipo(e.tipo)),
                            e.clave?.takeIf { !it.equals(e.titulo, ignoreCase = true) }?.let { stringResource(R.string.map_key, it) },
                            e.takeIf { it.tipo == "edificio" }?.let {
                                it.pisos?.let { n -> pluralPisos(n) } ?: stringResource(R.string.map_floors_unknown)
                            },
                            e.piso?.takeIf { e.tipo != "edificio" }?.let { stringResource(R.string.map_floor, it) },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onCerrar) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.map_close_card)) }
            }
            e.uso?.let { Text(stringResource(R.string.map_use, it), style = MaterialTheme.typography.bodyMedium) }
            if (e.tipo != "edificio") {
                e.edificio?.let(datos.elementos::get)?.takeIf { it.id != e.id }?.let {
                    Text(stringResource(R.string.map_belongs_to, it.titulo), style = MaterialTheme.typography.bodyMedium)
                }
            }
            when (e.accesible) {
                true -> Text(stringResource(R.string.map_accessible_yes), style = MaterialTheme.typography.bodySmall)
                false -> Text(stringResource(R.string.map_accessible_no), style = MaterialTheme.typography.bodySmall)
                null -> Unit
            }
            if (e.actividades.isNotEmpty()) {
                Text(
                    stringResource(R.string.map_activities) +
                        if (e.actividades.any { it.datosPrueba }) " · " + stringResource(R.string.map_test_data) else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                e.actividades.forEach { a ->
                    Column {
                        Text(a.nombre, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        listOfNotNull(a.horario, a.responsable).takeIf { it.isNotEmpty() }?.let {
                            Text(it.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun pluralPisos(n: Int): String = stringResource(R.string.map_floors, n)

private fun etiquetaTipo(tipo: String): Int = when (tipo) {
    "edificio" -> R.string.map_type_building
    "anexo" -> R.string.map_type_annex
    "caseta" -> R.string.map_type_booth
    "area_verde" -> R.string.map_type_green
    "area_descanso" -> R.string.map_type_rest
    "estacionamiento" -> R.string.map_type_parking
    "cancha" -> R.string.map_type_court
    "zona_camino" -> R.string.map_type_path
    "plaza" -> R.string.map_type_plaza
    "puerta" -> R.string.map_type_door
    "ruta" -> R.string.map_type_route
    "limite" -> R.string.map_type_boundary
    "escalera" -> R.string.map_type_stairs
    "rampa" -> R.string.map_type_ramp
    "elevador" -> R.string.map_type_elevator
    "cuarto" -> R.string.map_type_room
    "ventana" -> R.string.map_type_window
    else -> R.string.map_type_poi
}

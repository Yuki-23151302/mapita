package mx.edu.ita.mapita.feature.mapa

import mx.edu.ita.mapita.core.location.UbicacionActual
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.MyLocation
import androidx.annotation.StringRes
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.FilterCenterFocus
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import mx.edu.ita.mapita.core.map.BuscadorCampus
import mx.edu.ita.mapita.core.map.CampusMapStyle
import mx.edu.ita.mapita.core.map.CampusMapaDatos
import mx.edu.ita.mapita.core.map.CapaModelos
import mx.edu.ita.mapita.core.map.ColoresMapa
import mx.edu.ita.mapita.core.map.EdificioMapa
import mx.edu.ita.mapita.core.map.ElementoMapa
import mx.edu.ita.mapita.core.map.EspacioMapa
import mx.edu.ita.mapita.core.map.LimitesMapa
import mx.edu.ita.mapita.core.map.LonLat
import mx.edu.ita.mapita.core.map.MapFileStorage
import mx.edu.ita.mapita.core.map.PlanificadorRutas
import mx.edu.ita.mapita.core.map.PuertaMapa
import mx.edu.ita.mapita.core.map.ResultadoBusquedaMapa
import mx.edu.ita.mapita.core.map.ResultadoRuta
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.sources.GeoJsonSource
import kotlin.math.roundToInt

/** Estado del mapa que se dibuja (el instalado por el administrador o el incluido en la app). */
sealed interface EstadoMapa {
    data object Cargando : EstadoMapa
    data object SinMapa : EstadoMapa
    data class Listo(val datos: CampusMapaDatos, val modelos: CapaModelos?) : EstadoMapa
}

@OptIn(ExperimentalCoroutinesApi::class)
class CampusMapViewModel(storage: MapFileStorage) : ViewModel() {
    /** Se vuelve a leer cada vez que el administrador instala un mapa nuevo. */
    val estado: StateFlow<EstadoMapa> = storage.instalado
        .mapLatest {
            val datos = storage.leerDatos() ?: return@mapLatest EstadoMapa.SinMapa
            EstadoMapa.Listo(datos, storage.leerModelos(datos))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoMapa.Cargando)
}

private const val INCLINACION_3D = 55.0
private const val ZOOM_EDIFICIO = 18.7
private const val ZOOM_SALON = 19.3
private const val ZOOM_ETIQUETAS_PLANO = 17.6
private const val ZOOM_ETIQUETAS_EDIFICIOS = 16.9
/** Velocidad a pie para estimar minutos (1.2 m/s ≈ 72 m/min). */
private const val METROS_POR_MINUTO = 72.0

/**
 * Mapa 3D del campus con MapLibre, sin conexión.
 * - Tocar un edificio (o su modelo 3D) abre su plano: botones Piso 1..N, salones con nombre.
 * - Buscar un salón («Aula 34», «CCA», «A6-134») cambia al edificio y piso, lo pinta de verde y pone un pin.
 * - «Cómo llegar» calcula la ruta desde un acceso del plantel con A* sobre la red de andadores.
 * [sinMapa] se muestra si no hay GeoJSON. [onAmpliar] agrega un botón para abrir el mapa completo.
 */
/**
 * Destino con el que se abre el mapa:
 * - desde la ficha de ubicación, el edificio del catálogo («A-10») y el salón, y se traza la ruta;
 * - desde el buscador, el id de un elemento del mapa (un baño, un acceso, la biblioteca…).
 */
/** @param conRuta con [elementoId]: además de mostrar el lugar, traza la ruta desde el acceso elegido. */
data class DestinoMapa(val edificioId: String? = null, val salonNombre: String? = null, val elementoId: String? = null, val conRuta: Boolean = false)

@Composable
fun CampusMapa(
    modifier: Modifier = Modifier,
    onAmpliar: (() -> Unit)? = null,
    destino: DestinoMapa? = null,
    sinMapa: @Composable () -> Unit,
) {
    val vm = mapitaViewModel { c, _ -> CampusMapViewModel(c.mapFileStorage) }
    when (val e = vm.estado.collectAsStateWithLifecycle().value) {
        EstadoMapa.Cargando -> Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        EstadoMapa.SinMapa -> Box(modifier) { sinMapa() }
        is EstadoMapa.Listo -> MapaCampus3D(e.datos, e.modelos, modifier, onAmpliar, destino)
    }
}

@Composable
private fun MapaCampus3D(datos: CampusMapaDatos, modelos: CapaModelos?, modifier: Modifier, onAmpliar: (() -> Unit)?, destinoInicial: DestinoMapa?) {
    val oscuro = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val colores = if (oscuro) ColoresMapa.OSCURO else ColoresMapa.CLARO
    val completo = onAmpliar == null
    var seleccionId by rememberSaveable { mutableStateOf<String?>(null) }
    var edificioActivo by rememberSaveable { mutableStateOf<String?>(null) }
    var pisoActivo by rememberSaveable { mutableIntStateOf(1) }
    var destinoId by rememberSaveable { mutableStateOf<String?>(null) }
    var origenId by rememberSaveable { mutableStateOf(datos.accesos.firstOrNull()?.id) }
    var consulta by rememberSaveable { mutableStateOf("") }
    var vista3d by rememberSaveable { mutableStateOf(true) }
    var resultado by remember { mutableStateOf<ResultadoRuta?>(null) }
    var mapa by remember { mutableStateOf<MapLibreMap?>(null) }
    var estilo by remember { mutableStateOf<Style?>(null) }
    var camara by remember { mutableIntStateOf(0) }
    var destinoAplicado by rememberSaveable { mutableStateOf(destinoInicial == null) }
    val planificador = remember(datos) { PlanificadorRutas(datos) }
    val buscador = remember(datos) { BuscadorCampus(datos) }
    val densidad = LocalDensity.current
    val margen = with(densidad) { 24.dp.roundToPx() }
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    /** Tu ubicación (origen «Mi ubicación»); null hasta que se pide. */
    var miUbicacion by remember { mutableStateOf<LonLat?>(null) }
    var buscandoUbicacion by remember { mutableStateOf(false) }
    var avisoUbicacion by remember { mutableStateOf<Int?>(null) }

    fun irA(p: LonLat, zoom: Double) {
        mapa?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat, p.lon), zoom), 700)
    }
    fun abrirEdificio(id: String, piso: Int = 1, mover: Boolean = true) {
        if (edificioActivo != id) { destinoId = null; resultado = null }
        edificioActivo = id
        pisoActivo = piso.coerceIn(1, datos.edificios[id]?.pisos ?: 1)
        seleccionId = null
        if (mover) datos.edificios[id]?.let { irA(it.centro, ZOOM_EDIFICIO) }
    }
    /** Punto de partida: tu ubicación o el acceso elegido. */
    fun origenPunto(): LonLat? =
        if (origenId == MI_UBICACION) miUbicacion
        else (datos.accesos.firstOrNull { it.id == origenId } ?: datos.accesos.firstOrNull())?.punto

    /** Traza la ruta al destino abierto: el salón/edificio del plano o el lugar de la ficha. */
    fun trazar() {
        val o = origenPunto() ?: return
        val ed = edificioActivo
        val sel = seleccionId
        val r = when {
            ed != null -> planificador.hacia(o, ed, destinoId?.let(datos.espaciosPorId::get))
            sel != null -> planificador.haciaElemento(o, sel)
            else -> return
        }
        resultado = r
        if (r is ResultadoRuta.Encontrada) {
            pisoActivo = 1
            mapa?.let { m -> enmarcar(m, r.ruta.nodos.map { it.punto }, margen * 3) }
        }
    }

    fun usarMiUbicacion() {
        scope.launch {
            buscandoUbicacion = true
            avisoUbicacion = null
            val p = UbicacionActual.obtener(context)
            buscandoUbicacion = false
            if (p == null) {
                avisoUbicacion = if (UbicacionActual.activada(context)) R.string.map_location_failed else R.string.map_location_off
                return@launch
            }
            miUbicacion = p
            origenId = MI_UBICACION
            trazar()
        }
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) usarMiUbicacion() else avisoUbicacion = R.string.map_location_denied
    }
    val selector = SelectorOrigen(
        nombre = if (origenId == MI_UBICACION && miUbicacion != null) stringResource(R.string.map_my_location)
        else (datos.accesos.firstOrNull { it.id == origenId } ?: datos.accesos.firstOrNull())?.nombre,
        accesos = datos.accesos,
        buscando = buscandoUbicacion,
        aviso = avisoUbicacion,
        onAcceso = { origenId = it.id; avisoUbicacion = null; resultado = null },
        onMiUbicacion = {
            if (UbicacionActual.tienePermiso(context)) usarMiUbicacion()
            else pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onRuta = ::trazar,
    )

    fun elegirResultado(r: ResultadoBusquedaMapa) {
        consulta = ""
        focus.clearFocus()
        abrirEdificio(r.edificioId, r.piso, mover = r.espacioId == null)
        destinoId = r.espacioId
        resultado = null
        r.espacioId?.let(datos.espaciosPorId::get)?.let { irA(it.centro, ZOOM_SALON) }
    }

    // Lo que pasa al tocar el mapa (se lee siempre el estado más reciente).
    val alTocar by rememberUpdatedState { ids: List<String> ->
        val espacio = ids.firstNotNullOfOrNull(datos.espaciosPorId::get)?.takeIf { it.edificio == edificioActivo }
        val elemento = ids.firstNotNullOfOrNull(datos.elementos::get)
        val edificio = ids.firstNotNullOfOrNull { id -> datos.edificioDe(id)?.takeIf { datos.elementos[id]?.tipo !in TIPOS_FICHA } }
        when {
            espacio != null && espacio.tipo != "muro" -> { destinoId = espacio.id; resultado = null }
            elemento != null && elemento.tipo in TIPOS_FICHA && edificioActivo == null -> seleccionId = elemento.id
            edificio != null -> abrirEdificio(edificio, if (edificio == edificioActivo) pisoActivo else 1, mover = edificio != edificioActivo)
            elemento != null && edificioActivo == null -> seleccionId = elemento.id
            else -> seleccionId = null
        }
    }

    val mapView = rememberMapViewConCiclo()
    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            m.uiSettings.apply {
                isAttributionEnabled = false
                isLogoEnabled = false
                isRotateGesturesEnabled = true
                compassGravity = Gravity.TOP or Gravity.START
                setCompassMargins(margen / 2, margen / 2 + if (completo) margen * 3 else 0, 0, 0)
            }
            m.addOnMapClickListener { punto ->
                val p = m.projection.toScreenLocation(punto)
                val r = margen / 2f
                val ids = m.queryRenderedFeatures(RectF(p.x - r, p.y - r, p.x + r, p.y + r), *CampusMapStyle.CAPAS_TOCABLES)
                    .mapNotNull { f -> runCatching { f.getStringProperty("id") }.getOrNull() }
                alTocar(ids)
                true
            }
            m.addOnCameraMoveListener { camara++ }
            m.addOnCameraIdleListener { camara++ }
            mapa = m
        }
    }
    // Estilo nuevo cuando cambia el mapa instalado o el tema.
    LaunchedEffect(mapa, datos, modelos, colores) {
        val m = mapa ?: return@LaunchedEffect
        estilo = null
        m.setStyle(Style.Builder().fromJson(CampusMapStyle.json(datos.texto, modelos, colores))) { s ->
            s.addImage(CampusMapStyle.ICONO_DESTINO, pinDestino(densidad.density))
            estilo = s
            datos.limites?.let { mapView.post { encuadrar(m, it, if (vista3d) INCLINACION_3D else 0.0, margen, animar = false) } }
        }
    }
    // «Cómo Llegar» desde la ficha de ubicación: abre el plano, marca el salón y traza la ruta.
    LaunchedEffect(estilo) {
        val m = mapa ?: return@LaunchedEffect
        if (estilo == null || destinoAplicado || destinoInicial == null) return@LaunchedEffect
        destinoAplicado = true
        destinoInicial.elementoId?.let { id ->
            // Desde el buscador se muestra el lugar; desde un evento («Cómo Llegar») también la ruta.
            val espacio = datos.espaciosPorId[id]
            val edificio = espacio?.edificio ?: id.takeIf { it in datos.edificios }
            if (destinoInicial.conRuta) {
                val ruta = origenPunto()?.let { planificador.haciaElemento(it, id) }
                val nodos = (ruta as? ResultadoRuta.Encontrada)?.ruta?.nodos?.map { it.punto }
                if (nodos != null) {
                    mapView.post {
                        // abrirEdificio limpia la ruta anterior: la nueva se asigna después.
                        when {
                            espacio != null -> { abrirEdificio(espacio.edificio, 1, mover = false); destinoId = espacio.id }
                            edificio != null -> abrirEdificio(edificio, 1, mover = false)
                            else -> seleccionId = id
                        }
                        resultado = ruta
                        pisoActivo = 1
                        enmarcar(m, nodos, margen * 3)
                    }
                    return@LaunchedEffect
                }
            }
            mapView.post {
                when {
                    espacio != null -> {
                        abrirEdificio(espacio.edificio, espacio.piso, mover = false)
                        destinoId = espacio.id
                        irA(espacio.centro, ZOOM_SALON)
                    }
                    edificio != null -> abrirEdificio(edificio)
                    else -> {
                        seleccionId = id
                        datos.elementos[id]?.centro?.let { irA(it, ZOOM_SALON) }
                    }
                }
            }
            return@LaunchedEffect
        }
        val r = buscador.resolver(destinoInicial.edificioId.orEmpty(), destinoInicial.salonNombre) ?: return@LaunchedEffect
        abrirEdificio(r.edificioId, r.piso, mover = false)
        destinoId = r.espacioId
        val ruta = origenPunto()?.let { planificador.hacia(it, r.edificioId, r.espacioId?.let(datos.espaciosPorId::get)) }
        resultado = ruta
        pisoActivo = 1
        // Después del encuadre inicial del estilo (que también se programa con post).
        mapView.post {
            val nodos = (ruta as? ResultadoRuta.Encontrada)?.ruta?.nodos?.map { it.punto }
            if (nodos != null) enmarcar(m, nodos, margen * 3)
            else datos.edificios[r.edificioId]?.let { irA(it.centro, ZOOM_EDIFICIO) }
        }
    }
    // Plano del piso: interiores del edificio activo; extrusión y modelos de ese edificio ocultos.
    LaunchedEffect(estilo, edificioActivo, pisoActivo, destinoId) {
        val s = estilo ?: return@LaunchedEffect
        val visibles = datos.espacios.filter { it.edificio == edificioActivo && it.visibleEnPiso(pisoActivo) }.map { it.id }
        val filtroPiso = expr(CampusMapStyle.filtroPiso(visibles))
        (s.getLayer(CampusMapStyle.CAPA_INTERIORES) as? FillLayer)?.setFilter(filtroPiso)
        val destinoVisible = destinoId?.takeIf { it in visibles }
        (s.getLayer(CampusMapStyle.CAPA_DESTINO_RELLENO) as? FillLayer)?.setFilter(expr(CampusMapStyle.filtroDestino(destinoVisible)))
        (s.getLayer(CampusMapStyle.CAPA_BORDES_INTERIORES) as? LineLayer)?.setFilter(filtroPiso)
        (s.getLayer(CampusMapStyle.CAPA_PUERTAS_INTERIORES) as? CircleLayer)?.setFilter(expr(CampusMapStyle.filtroPuertasPiso(edificioActivo, pisoActivo)))
        (s.getLayer(CampusMapStyle.CAPA_EDIFICIOS) as? FillExtrusionLayer)?.setFilter(expr(CampusMapStyle.filtroEdificios(edificioActivo)))
        (s.getLayer(CampusMapStyle.CAPA_MODELOS) as? FillExtrusionLayer)?.setFilter(expr(CampusMapStyle.filtroModelos(edificioActivo)))
    }
    // Pin del destino (solo en su piso) y tramo de la ruta del piso visible.
    LaunchedEffect(estilo, edificioActivo, pisoActivo, destinoId, resultado) {
        val s = estilo ?: return@LaunchedEffect
        val destino = destinoId?.let(datos.espaciosPorId::get)?.takeIf { it.edificio == edificioActivo && it.piso == pisoActivo }
        (s.getSource(CampusMapStyle.FUENTE_DESTINO) as? GeoJsonSource)?.setGeoJson(
            destino?.let { puntoJson(it.centro) } ?: COLECCION_VACIA,
        )
        val ruta = (resultado as? ResultadoRuta.Encontrada)?.ruta
        val tramos = ruta?.tramosEnPiso(if (edificioActivo == null) 1 else pisoActivo).orEmpty()
        (s.getSource(CampusMapStyle.FUENTE_RUTA) as? GeoJsonSource)?.setGeoJson(
            if (tramos.isEmpty()) COLECCION_VACIA else multiLineaJson(tramos),
        )
    }
    // Tu ubicación (punto azul) cuando es el origen de la ruta.
    LaunchedEffect(estilo, miUbicacion, origenId) {
        val s = estilo ?: return@LaunchedEffect
        val p = miUbicacion?.takeIf { origenId == MI_UBICACION }
        (s.getSource(CampusMapStyle.FUENTE_UBICACION) as? GeoJsonSource)?.setGeoJson(p?.let(::puntoJson) ?: COLECCION_VACIA)
    }
    // Resaltado de áreas y puntos tocados (ficha).
    LaunchedEffect(estilo, seleccionId) {
        val s = estilo ?: return@LaunchedEffect
        val filtro = Expression.eq(Expression.get("id"), Expression.literal(seleccionId.orEmpty()))
        (s.getLayer("sel-relleno") as? FillLayer)?.setFilter(filtro)
        (s.getLayer("sel-borde") as? LineLayer)?.setFilter(filtro)
    }
    LaunchedEffect(mapa, vista3d) {
        mapa?.animateCamera(CameraUpdateFactory.tiltTo(if (vista3d) INCLINACION_3D else 0.0), 600)
    }

    Box(modifier) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())
        EtiquetasMapa(mapa, datos, edificioActivo, pisoActivo, camara)

        if (completo) {
            BuscadorMapa(
                consulta = consulta,
                onConsulta = { consulta = it },
                resultados = remember(consulta, buscador) { buscador.buscar(consulta) },
                onElegir = ::elegirResultado,
                modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = Spacing.sm, end = 64.dp, top = Spacing.sm),
            )
        }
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

        val edificio = edificioActivo?.let(datos.edificios::get)
        if (edificio != null) {
            PanelPlano(
                edificio = edificio,
                piso = pisoActivo,
                hayEspacios = datos.espacios.any { it.edificio == edificio.id && it.visibleEnPiso(pisoActivo) && it.tipo != "escalera" },
                destino = destinoId?.let(datos.espaciosPorId::get),
                origen = selector,
                resultado = resultado,
                onPiso = { pisoActivo = it },
                onQuitarRuta = { resultado = null },
                onCerrar = { edificioActivo = null; destinoId = null; resultado = null; pisoActivo = 1 },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        val elegido = seleccionId?.let(datos.elementos::get)
        AnimatedVisibility(
            visible = edificio == null && elegido != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            // Se conserva el último elemento durante la animación de salida.
            val ultimo = remember { mutableStateOf<ElementoMapa?>(null) }
            if (elegido != null) ultimo.value = elegido
            ultimo.value?.let { FichaElemento(it, datos, ruta = resultado, origen = selector, onCerrar = { seleccionId = null; resultado = null }) }
        }
    }
}

/** Tipos que abren la ficha en vez del plano de un edificio. */
private val TIPOS_FICHA = setOf(
    "puerta", "poi", "area_verde", "area_descanso", "estacionamiento", "cancha", "zona_camino", "plaza", "limite", "ruta",
)

private const val COLECCION_VACIA = """{"type":"FeatureCollection","features":[]}"""

private fun expr(filtro: Any): Expression = Expression.raw(CampusMapStyle.aJson(filtro).toString())

private fun puntoJson(p: LonLat) =
    """{"type":"Feature","properties":{},"geometry":{"type":"Point","coordinates":[${p.lon},${p.lat}]}}"""

private fun multiLineaJson(tramos: List<List<LonLat>>): String =
    tramos.joinToString(
        ",",
        prefix = """{"type":"Feature","properties":{},"geometry":{"type":"MultiLineString","coordinates":[""",
        postfix = "]}}",
    ) { t -> t.joinToString(",", "[", "]") { "[${it.lon},${it.lat}]" } }

/** Pin del salón destino (verde azulado con centro blanco), registrado como «marker-destino-salon». */
private fun pinDestino(densidad: Float): Bitmap {
    val w = (26 * densidad).roundToInt()
    val h = (36 * densidad).roundToInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val r = w / 2f - densidad
    val relleno = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0F766E.toInt() }
    val borde = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 2 * densidad }
    val forma = Path().apply {
        addCircle(w / 2f, r + densidad, r, Path.Direction.CW)
        moveTo(w * 0.2f, r * 1.45f); lineTo(w / 2f, h.toFloat() - densidad); lineTo(w * 0.8f, r * 1.45f); close()
    }
    c.drawPath(forma, relleno)
    c.drawCircle(w / 2f, r + densidad, r, borde)
    c.drawCircle(w / 2f, r + densidad, r * 0.38f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
    return bmp
}

/**
 * Nombres sobre el mapa, dibujados en Compose (MapLibre necesitaría descargar tipografías):
 * con un plano abierto, los espacios del piso; si no, la clave de cada edificio.
 */
@Composable
private fun EtiquetasMapa(mapa: MapLibreMap?, datos: CampusMapaDatos, edificioActivo: String?, piso: Int, camara: Int) {
    val m = mapa ?: return
    if (camara < 0) return // lee [camara] para recomponer al mover la cámara
    val zoom = m.cameraPosition.zoom
    val etiquetas: List<Pair<String, LonLat>> = when {
        edificioActivo != null && zoom >= ZOOM_ETIQUETAS_PLANO ->
            datos.espacios.filter { it.edificio == edificioActivo && it.visibleEnPiso(piso) && it.tipo != "muro" }
                .map { it.nombre to it.centro }
        edificioActivo == null && zoom >= ZOOM_ETIQUETAS_EDIFICIOS ->
            datos.edificios.values.map { (it.clave ?: it.nombre.substringBefore('\n')) to it.centro }
        else -> emptyList()
    }
    if (etiquetas.isEmpty()) return
    val estilo = TextStyle(
        color = Color(0xFF122738),
        fontSize = if (edificioActivo != null) 10.sp else 11.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        shadow = Shadow(Color.White, blurRadius = 6f),
    )
    Box(Modifier.fillMaxSize()) {
        etiquetas.forEach { (texto, punto) ->
            val p = m.projection.toScreenLocation(LatLng(punto.lat, punto.lon))
            Text(
                texto,
                style = estilo,
                modifier = Modifier.layout { medible, restricciones ->
                    val c = medible.measure(restricciones.copy(minWidth = 0, minHeight = 0))
                    layout(0, 0) { c.place((p.x - c.width / 2f).roundToInt(), (p.y - c.height / 2f).roundToInt()) }
                },
            )
        }
    }
}

@Composable
private fun BuscadorMapa(
    consulta: String,
    onConsulta: (String) -> Unit,
    resultados: List<ResultadoBusquedaMapa>,
    onElegir: (ResultadoBusquedaMapa) -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 3.dp, shadowElevation = 4.dp) {
            OutlinedTextField(
                value = consulta,
                onValueChange = onConsulta,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.map_search_hint), maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (consulta.isNotEmpty()) {
                        IconButton(onClick = { onConsulta("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.map_search_clear))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = MaterialTheme.shapes.extraLarge,
            )
        }
        if (consulta.isNotBlank()) {
            Surface(
                Modifier.fillMaxWidth().padding(top = Spacing.xs),
                shape = MaterialTheme.shapes.large, tonalElevation = 3.dp, shadowElevation = 4.dp,
            ) {
                Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                    if (resultados.isEmpty()) {
                        Text(stringResource(R.string.map_search_no_results), Modifier.padding(Spacing.md), style = MaterialTheme.typography.bodyMedium)
                    }
                    resultados.forEachIndexed { i, r ->
                        if (i > 0) HorizontalDivider()
                        Column(Modifier.fillMaxWidth().clickable { onElegir(r) }.padding(horizontal = Spacing.md, vertical = Spacing.sm)) {
                            Text(r.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                if (r.espacioId == null) stringResource(R.string.map_type_building)
                                else r.edificioNombre + " · " + stringResource(R.string.map_floor, r.piso),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Plano del edificio: pisos 1..N, destino resaltado y «Cómo llegar» desde un acceso del plantel. */
@Composable
private fun PanelPlano(
    edificio: EdificioMapa,
    piso: Int,
    hayEspacios: Boolean,
    destino: EspacioMapa?,
    origen: SelectorOrigen,
    resultado: ResultadoRuta?,
    onPiso: (Int) -> Unit,
    onQuitarRuta: () -> Unit,
    onCerrar: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().padding(Spacing.sm).heightIn(max = 340.dp),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        edificio.nombre.replace('\n', ' '),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(R.string.map_plan_floor_of, piso, edificio.pisos),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onCerrar) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.map_plan_close)) }
            }
            // Edificios de un solo piso: sin selector.
            if (edificio.pisos > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    (1..edificio.pisos).forEach { n ->
                        FilterChip(selected = n == piso, onClick = { onPiso(n) }, label = { Text(stringResource(R.string.map_floor, n)) })
                    }
                }
            }
            if (!hayEspacios) {
                Text(
                    stringResource(R.string.map_plan_no_rooms),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            destino?.let {
                Text(
                    stringResource(R.string.map_destination, it.titulo, it.piso),
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary,
                )
            }
            FilaOrigen(origen)
            when (resultado) {
                is ResultadoRuta.Encontrada -> {
                    ResumenRuta(resultado)
                    resultado.ruta.cambiosDePiso.filter { it > 1 }.distinct().forEach {
                        Text(stringResource(R.string.map_route_stairs, it), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!resultado.pisoAlcanzado && resultado.pisoDestino > 1) {
                        Text(stringResource(R.string.map_route_go_up_manual, resultado.pisoDestino), style = MaterialTheme.typography.bodyMedium)
                    }
                    Row {
                        if (resultado.pisoDestino != piso) {
                            TextButton(onClick = { onPiso(resultado.pisoDestino) }) {
                                Text(stringResource(R.string.map_route_see_floor, resultado.pisoDestino))
                            }
                        }
                        TextButton(onClick = onQuitarRuta) { Text(stringResource(R.string.map_route_clear)) }
                    }
                }
                ResultadoRuta.Inalcanzable -> Text(
                    stringResource(R.string.map_route_unreachable),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
                )
                null -> Unit
            }
        }
    }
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

/** Acerca la cámara para que se vea toda la ruta (deja libre la parte baja, donde está el panel). */
private fun enmarcar(m: MapLibreMap, puntos: List<LonLat>, margen: Int) {
    if (puntos.size < 2) return
    val caja = LatLngBounds.Builder().apply { puntos.forEach { include(LatLng(it.lat, it.lon)) } }.build()
    val base = m.getCameraForLatLngBounds(caja, intArrayOf(margen, margen, margen, margen * 3)) ?: return
    m.animateCamera(CameraUpdateFactory.newCameraPosition(CameraPosition.Builder(base).tilt(m.cameraPosition.tilt).build()), 700)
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
private fun FichaElemento(e: ElementoMapa, datos: CampusMapaDatos, ruta: ResultadoRuta?, origen: SelectorOrigen, onCerrar: () -> Unit) {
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
                                it.pisos?.let { n -> stringResource(R.string.map_floors, n) } ?: stringResource(R.string.map_floors_unknown)
                            },
                            e.piso?.takeIf { e.tipo != "edificio" }?.let { stringResource(R.string.map_floor, it) },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onCerrar) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.map_close_card)) }
            }
            if (e.tipo != "ruta" && e.tipo != "limite") FilaOrigen(origen)
            when (ruta) {
                is ResultadoRuta.Encontrada -> ResumenRuta(ruta)
                ResultadoRuta.Inalcanzable -> Text(stringResource(R.string.map_route_unreachable), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                null -> Unit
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
    "puerta_interior" -> R.string.map_type_inner_door
    "ruta" -> R.string.map_type_route
    "limite" -> R.string.map_type_boundary
    "escalera" -> R.string.map_type_stairs
    "rampa" -> R.string.map_type_ramp
    "elevador" -> R.string.map_type_elevator
    "cuarto" -> R.string.map_type_room
    "ventana" -> R.string.map_type_window
    "salon" -> R.string.map_type_classroom
    "laboratorio" -> R.string.map_type_lab
    "oficina" -> R.string.map_type_office
    "bano" -> R.string.map_type_restroom
    "pasillo" -> R.string.map_type_hallway
    else -> R.string.map_type_poi
}

/** Id del origen «Mi ubicación» en el selector «Desde». */
private const val MI_UBICACION = "mi_ubicacion"

/** Estado y acciones del selector «Desde» (accesos del plantel o tu ubicación). */
private class SelectorOrigen(
    val nombre: String?,
    val accesos: List<PuertaMapa>,
    val buscando: Boolean,
    @param:StringRes val aviso: Int?,
    val onAcceso: (PuertaMapa) -> Unit,
    val onMiUbicacion: () -> Unit,
    val onRuta: () -> Unit,
)

/** «Desde: …» con el menú de orígenes y el botón «Cómo llegar». */
@Composable
private fun FilaOrigen(o: SelectorOrigen) {
    if (o.nombre == null && o.accesos.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        var abierto by remember { mutableStateOf(false) }
        Box(Modifier.weight(1f)) {
            TextButton(onClick = { abierto = true }, enabled = !o.buscando) {
                if (o.buscando) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.map_location_searching), Modifier.padding(start = Spacing.xs), maxLines = 1)
                } else {
                    Text(stringResource(R.string.map_route_from, o.nombre.orEmpty()), maxLines = 1)
                    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.map_my_location)) },
                    leadingIcon = { Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { abierto = false; o.onMiUbicacion() },
                )
                HorizontalDivider()
                o.accesos.forEach { a ->
                    DropdownMenuItem(text = { Text(a.nombre) }, onClick = { abierto = false; o.onAcceso(a) })
                }
            }
        }
        Button(onClick = o.onRuta, enabled = !o.buscando && o.nombre != null) {
            Icon(Icons.Outlined.Directions, contentDescription = null)
            Text(stringResource(R.string.map_route_go), Modifier.padding(start = Spacing.xs))
        }
    }
    o.aviso?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
}

/** Distancia y tiempo; desde tu ubicación, también lo que hay que caminar hasta el camino. */
@Composable
private fun ResumenRuta(r: ResultadoRuta.Encontrada) {
    val metros = r.ruta.distanciaMetros
    Text(
        stringResource(R.string.map_route_summary, metros.roundToInt(), maxOf(1, (metros / METROS_POR_MINUTO).roundToInt())),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    when {
        r.metrosHastaRed > LEJOS_DEL_CAMPUS_M -> Text(
            stringResource(R.string.map_route_far, r.metrosHastaRed.roundToInt()),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
        )
        r.metrosHastaRed >= 5 -> Text(
            stringResource(R.string.map_route_to_path, r.metrosHastaRed.roundToInt()),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Más lejos que esto del camino más cercano: probablemente estás fuera del plantel. */
private const val LEJOS_DEL_CAMPUS_M = 300.0

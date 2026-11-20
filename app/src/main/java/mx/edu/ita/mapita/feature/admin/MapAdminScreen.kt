package mx.edu.ita.mapita.feature.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBusiness
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaDialog
import mx.edu.ita.mapita.core.designsystem.component.MapitaDropdownField
import mx.edu.ita.mapita.core.designsystem.component.MapitaFilterChipRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaLoadingState
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusBadge
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextField
import mx.edu.ita.mapita.core.designsystem.component.MapitaTimeField
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.map.ImportacionMapa
import mx.edu.ita.mapita.core.map.MapFileStorage
import mx.edu.ita.mapita.core.map.MapaInstalado
import mx.edu.ita.mapita.core.map.RevisionGeoJson
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.data.repository.CampusRepository
import java.time.LocalTime

/** Modo de apertura que el administrador fija para un edificio. */
enum class ModoApertura(val etiqueta: String, val valor: Boolean?) {
    AUTO("Por horario", null), ABIERTO("Abierto", true), CERRADO("Cerrado", false);
    companion object { fun de(v: Boolean?) = entries.first { it.valor == v } }
}

class MapAdminViewModel(
    private val admin: AdminRepository,
    campus: CampusRepository,
    private val mapa: MapFileStorage,
) : ViewModel() {
    val edificios: StateFlow<List<Edificio>?> = campus.edificios().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val instalado: StateFlow<MapaInstalado?> = mapa.instalado
    private val _importacion = MutableStateFlow<ImportacionMapa?>(null)
    val importacion: StateFlow<ImportacionMapa?> = _importacion.asStateFlow()
    private val _procesando = MutableStateFlow(false)
    val procesando: StateFlow<Boolean> = _procesando.asStateFlow()

    init { viewModelScope.launch { mapa.cargar() } }

    fun importar(uri: Uri) = viewModelScope.launch {
        _procesando.value = true
        _importacion.value = mapa.importar(uri)
        _procesando.value = false
    }

    fun cerrarResultado() { _importacion.value = null }
    fun apertura(e: Edificio, modo: ModoApertura) = viewModelScope.launch { admin.forzarAbierto(e.id, modo.valor) }

    suspend fun nuevoEdificio(id: String, nombre: String, cat: CategoriaUbicacion, pisos: Int, a: LocalTime?, c: LocalTime?): String? =
        admin.nuevoEdificio(id, nombre, cat, pisos, a, c, edificios.value.orEmpty().map { it.id.uppercase() }.toSet())
}

/**
 * «Administración del mapa» (Figura A.15): subir el mapa actualizado (GeoJSON
 * de geojson.io, validado antes de instalarse), registrar edificios nuevos y
 * marcar edificios como abiertos o cerrados.
 */
@Composable
fun MapAdminScreen(onBack: () -> Unit) {
    val vm = mapitaViewModel { c, _ -> MapAdminViewModel(c.adminRepository, c.campusRepository, c.mapFileStorage) }
    val edificios by vm.edificios.collectAsStateWithLifecycle()
    val instalado by vm.instalado.collectAsStateWithLifecycle()
    val importacion by vm.importacion.collectAsStateWithLifecycle()
    val procesando by vm.procesando.collectAsStateWithLifecycle()
    var nuevo by remember { mutableStateOf(false) }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(vm::importar) }

    MapitaScreen(
        title = "Administración del mapa",
        onBack = onBack,
        contentWindowInsets = WindowInsets.statusBars,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nuevo = true },
                icon = { Icon(Icons.Outlined.AddBusiness, contentDescription = null) },
                text = { Text("Nuevo edificio") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) {
        val lista = edificios ?: run { MapitaLoadingState(); return@MapitaScreen }
        LazyColumn(
            contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                MapCard(instalado, procesando) {
                    selector.launch(arrayOf("application/geo+json", "application/json", "application/octet-stream", "text/plain"))
                }
            }
            item { MapitaSectionHeader("Edificios (${lista.size})") }
            items(lista, key = { it.id }) { e ->
                MapitaCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${e.categoria.etiqueta} · ${e.pisos} piso(s)" + (if (e.horaApertura != null && e.horaCierre != null) " · ${Formatos.rangoHoras(e.horaApertura, e.horaCierre)}" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MapitaTheme.colors.textSecondary,
                            )
                        }
                        val abierto = e.estaAbierto()
                        MapitaStatusBadge(if (abierto) "Abierto" else "Cerrado", if (abierto) BadgeTone.Success else BadgeTone.Danger)
                    }
                    MapitaFilterChipRow(
                        options = ModoApertura.entries,
                        selected = ModoApertura.de(e.abiertoManual),
                        onSelect = { vm.apertura(e, it) },
                        label = { it.etiqueta },
                        contentPadding = PaddingValues(),
                    )
                }
            }
        }
    }

    importacion?.let { r -> ImportResultDialog(r, hayAnterior = instalado != null, onClose = vm::cerrarResultado) }
    if (nuevo) NewBuildingDialog(vm, onClose = { nuevo = false })
}

@Composable
private fun MapCard(instalado: MapaInstalado?, procesando: Boolean, onSubir: () -> Unit) {
    MapitaCard(style = MapitaCardStyle.Highlighted) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Outlined.Map, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Mapa del campus", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            MapitaStatusBadge(if (instalado != null) "Instalado" else "Sin mapa", if (instalado != null) BadgeTone.Success else BadgeTone.Gold)
        }
        if (instalado == null) {
            Text("Aún no se ha subido el GeoJSON del campus. Dibújenlo en geojson.io siguiendo el contrato y súbanlo aquí.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text("Actualizado: ${Formatos.fechaHora(instalado.actualizado)}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            Text(resumen(instalado.revision), style = MaterialTheme.typography.bodyMedium)
            if (instalado.revision.advertencias.isNotEmpty()) {
                Text("${instalado.revision.advertencias.size} advertencia(s) por revisar", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
        }
        MapitaButton("Subir mapa actualizado", onClick = onSubir, loading = procesando, leadingIcon = Icons.Outlined.UploadFile)
        Text("Para modificar la forma de un área, edítenla en geojson.io y vuelvan a subir el archivo.", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
    }
}

private fun resumen(r: RevisionGeoJson) =
    "${r.edificios} edificios · ${r.conteo["area"] ?: 0} áreas · ${r.andadores} andadores · ${r.conteo["entrada"] ?: 0} entradas · ${r.conteo["poi"] ?: 0} puntos de interés"

@Composable
private fun ImportResultDialog(r: ImportacionMapa, hayAnterior: Boolean, onClose: () -> Unit) {
    val (titulo, revision) = when (r) {
        is ImportacionMapa.Instalado -> "Mapa instalado" to r.revision
        is ImportacionMapa.Rechazado -> "El mapa no se instaló" to r.revision
        ImportacionMapa.NoLegible -> "No se pudo leer el archivo" to null
    }
    MapitaDialog(
        icon = if (r is ImportacionMapa.Instalado) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
        iconTint = if (r is ImportacionMapa.Instalado) MapitaTheme.colors.success else MapitaTheme.colors.danger,
        title = titulo,
        message = when (r) {
            is ImportacionMapa.Instalado -> resumen(r.revision)
            is ImportacionMapa.Rechazado -> "Corrige lo siguiente en geojson.io y vuelve a subirlo. " +
                if (hayAnterior) "El mapa anterior sigue activo." else "Todavía no hay un mapa instalado."
            ImportacionMapa.NoLegible -> "Elige el archivo .geojson exportado desde geojson.io."
        },
        body = revision?.let { rev ->
            {
                Column(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        items(rev.errores) { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.danger) }
                        items(rev.advertencias) { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary) }
                    }
                }
            }
        },
        confirmLabel = "Entendido",
        onConfirm = onClose,
        onDismiss = onClose,
    )
}

@Composable
private fun NewBuildingDialog(vm: MapAdminViewModel, onClose: () -> Unit) {
    var clave by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf<CategoriaUbicacion?>(null) }
    var pisos by remember { mutableStateOf("1") }
    var apertura by remember { mutableStateOf<LocalTime?>(LocalTime.of(7, 0)) }
    var cierre by remember { mutableStateOf<LocalTime?>(LocalTime.of(21, 0)) }
    var errores by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var guardando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MapitaDialog(
        icon = Icons.Outlined.AddBusiness,
        title = "Nuevo edificio",
        message = "Usa la misma clave que en el plano y en el GeoJSON (ej. L-12).",
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                MapitaTextField(clave, { clave = it.uppercase(); errores = errores - "clave" }, "Clave *", errorMessage = errores["clave"], maxLength = 8)
                MapitaTextField(nombre, { nombre = it; errores = errores - "nombre" }, "Nombre *", placeholder = "Edificio L-12", errorMessage = errores["nombre"], maxLength = 60)
                MapitaDropdownField("Categoría *", CategoriaUbicacion.entries, categoria, { categoria = it; errores = errores - "categoria" }, { it.etiqueta }, errorMessage = errores["categoria"])
                MapitaTextField(pisos, { pisos = it.filter(Char::isDigit).take(2) }, "Número de pisos *", keyboardType = KeyboardType.Number, errorMessage = errores["pisos"])
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    MapitaTimeField("Abre", apertura, { apertura = it }, Modifier.weight(1f))
                    MapitaTimeField("Cierra", cierre, { cierre = it }, Modifier.weight(1f), errores["cierre"])
                }
            }
        },
        confirmLabel = if (guardando) "Guardando…" else "Registrar edificio",
        onConfirm = {
            val e = buildMap {
                if (!Regex("^[A-Z]{1,3}-?\\d{0,2}$").matches(clave.trim())) put("clave", "Usa letras y números, ej. L-12")
                if (nombre.trim().length < 3) put("nombre", "Escribe el nombre")
                if (categoria == null) put("categoria", "Elige la categoría")
                if ((pisos.toIntOrNull() ?: 0) !in 1..10) put("pisos", "Entre 1 y 10")
                val a = apertura; val c = cierre
                if (a != null && c != null && !c.isAfter(a)) put("cierre", "Debe ser después de la apertura")
            }
            errores = e
            if (e.isEmpty() && !guardando) {
                guardando = true
                scope.launch {
                    val error = vm.nuevoEdificio(clave, nombre, categoria!!, pisos.toInt(), apertura, cierre)
                    guardando = false
                    if (error == null) onClose() else errores = mapOf("clave" to error)
                }
            }
        },
        dismissLabel = "Cancelar",
        onDismiss = onClose,
    )
}

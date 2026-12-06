package mx.edu.ita.mapita.feature.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.Alarm
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.security.Biometria
import mx.edu.ita.mapita.core.ui.Idioma
import mx.edu.ita.mapita.data.repository.TemaApp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaStatusRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaSwitchRow
import mx.edu.ita.mapita.core.designsystem.component.MapitaTextButton
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.notifications.DestinoAviso
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.data.repository.Preferencias
import mx.edu.ita.mapita.data.repository.SettingsRepository
import mx.edu.ita.mapita.data.repository.TipoAviso

class SettingsViewModel(private val repo: SettingsRepository) : ViewModel() {
    fun tema(t: TemaApp) = viewModelScope.launch { repo.tema(t) }
    fun biometria(usuarioId: String?) = viewModelScope.launch { repo.biometria(usuarioId) }
    val preferencias: StateFlow<Preferencias> = repo.preferencias.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())
    fun puntosInteres(v: Boolean) = viewModelScope.launch { repo.mostrarPuntosInteres(v) }
    fun sugerirRuta(v: Boolean) = viewModelScope.launch { repo.sugerirRuta(v) }
    fun aviso(t: TipoAviso, v: Boolean) = viewModelScope.launch { repo.aviso(t, v) }
    fun minutosRecordatorio(v: Int) = viewModelScope.launch { repo.minutosRecordatorio(v) }
}

/** Estado de un permiso del sistema. */
private enum class EstadoPermiso(@param:StringRes val etiqueta: Int, val tono: BadgeTone) {
    CONCEDIDO(R.string.perm_granted, BadgeTone.Success),
    PENDIENTE(R.string.perm_pending, BadgeTone.Neutral),
    DENEGADO(R.string.perm_denied, BadgeTone.Danger),
}

private fun estado(context: Context, permiso: String, preguntado: Boolean): EstadoPermiso {
    if (ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED) return EstadoPermiso.CONCEDIDO
    val activity = context as? Activity
    val puedePreguntar = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permiso)
    return if (preguntado && !puedePreguntar) EstadoPermiso.DENEGADO else EstadoPermiso.PENDIENTE
}

/** Pantalla del sistema «Alarmas y recordatorios» de mapITA (Android 12+). */
private fun abrirAlarmasExactas(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure { abrirAjustesDeLaApp(context) }
}

private fun abrirAjustesDeLaApp(context: Context) = context.startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
)

/** Menú desplegable (Material ExposedDropdownMenu) con los tres idiomas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IdiomaDropdown() {
    var abierto by remember { mutableStateOf(false) }
    val actual = remember { Idioma.actual() }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
        OutlinedTextField(
            value = "${actual.bandera}  ${stringResource(actual.nombre)}",
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.lang_title)) },
            leadingIcon = { Icon(Icons.Outlined.Language, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            Idioma.entries.forEach { idioma ->
                DropdownMenuItem(
                    text = { Text("${idioma.bandera}  ${stringResource(idioma.nombre)}") },
                    onClick = { abierto = false; if (idioma != actual) idioma.aplicar() },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

private val TemaApp.icono get() = when (this) {
    TemaApp.SISTEMA -> Icons.Outlined.BrightnessAuto
    TemaApp.CLARO -> Icons.Outlined.LightMode
    TemaApp.OSCURO -> Icons.Outlined.DarkMode
}

/**
 * «Ajustes de la Aplicación» (RF-14, Figura A.16): idioma (menú desplegable),
 * tema claro/oscuro, inicio con huella, preferencias de mapa, avisos por tipo y
 * permisos del teléfono con su estado actual.
 */
@Composable
fun SettingsScreen(rol: Rol, usuarioId: String?, onBack: () -> Unit) {
    val vm = mapitaViewModel { c, _ -> SettingsViewModel(c.settingsRepository) }
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val contenedor = remember { (context.applicationContext as MapitaApp).container }
    val notifier = contenedor.notifier
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Se recalcula al volver de los ajustes del sistema.
    var refresco by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresco++ }
    val preguntados = remember { mutableSetOf<String>() }

    val pedirUbicacion = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        preguntados += Manifest.permission.ACCESS_FINE_LOCATION; refresco++
    }
    val pedirNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        preguntados += "notificaciones"; refresco++
    }

    val ubicacion = remember(refresco) { estado(context, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION in preguntados) }
    val camara = remember(refresco) { estado(context, Manifest.permission.CAMERA, false) }
    val alarmasExactas = remember(refresco) { contenedor.alarmasDeClase.exactasPermitidas() }
    // Al volver de «Alarmas y recordatorios» se reprograman los recordatorios con el permiso nuevo.
    LaunchedEffect(alarmasExactas) { contenedor.programadorRecordatorios.refrescar() }
    val notificaciones = remember(refresco) {
        when {
            notifier.permitidas() -> EstadoPermiso.CONCEDIDO
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && "notificaciones" !in preguntados ->
                estado(context, Manifest.permission.POST_NOTIFICATIONS, false)
            else -> EstadoPermiso.DENEGADO
        }
    }

    MapitaScreen(title = stringResource(R.string.settings_title), onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {

                // Idioma (menú desplegable) y tema: lo primero que se busca en Ajustes.
                MapitaSectionHeader(stringResource(R.string.lang_title))
                MapitaCard {
                    IdiomaDropdown()
                    Text(stringResource(R.string.lang_desc), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }
                MapitaSectionHeader(stringResource(R.string.theme_title))
                MapitaCard {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        TemaApp.entries.forEachIndexed { i, t ->
                            SegmentedButton(
                                selected = prefs.tema == t,
                                onClick = { vm.tema(t) },
                                shape = SegmentedButtonDefaults.itemShape(i, TemaApp.entries.size),
                                icon = { Icon(t.icono, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            ) { Text(stringResource(t.etiqueta), maxLines = 1) }
                        }
                    }
                    Text(stringResource(R.string.theme_desc), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                }

                MapitaSectionHeader(stringResource(R.string.bio_section))
                MapitaCard {
                    val activity = LocalActivity.current as? FragmentActivity
                    val disponible = remember(refresco) { Biometria.disponibilidad(context) }
                    val bioTitulo = stringResource(R.string.bio_prompt_enable_title)
                    val bioSub = stringResource(R.string.bio_prompt_subtitle)
                    val bioCancel = stringResource(R.string.action_cancel)
                    val msgOn = stringResource(R.string.bio_enabled)
                    val msgOff = stringResource(R.string.bio_disabled)
                    val activa = usuarioId != null && prefs.usuarioBiometrico == usuarioId
                    MapitaSwitchRow(
                        stringResource(R.string.bio_title), activa,
                        onCheckedChange = { on ->
                            if (!on) { vm.biometria(null); scope.launch { snackbar.showSnackbar(msgOff) } }
                            else if (activity != null && usuarioId != null) {
                                // Se confirma la identidad antes de guardar la cuenta para la huella.
                                Biometria.autenticar(activity, bioTitulo, bioSub, bioCancel, onExito = {
                                    vm.biometria(usuarioId); scope.launch { snackbar.showSnackbar(msgOn) }
                                })
                            }
                        },
                        subtitle = stringResource(
                            when {
                                usuarioId == null -> R.string.bio_guest
                                disponible == Biometria.Disponibilidad.NO_SOPORTADA -> R.string.bio_unavailable
                                disponible == Biometria.Disponibilidad.SIN_HUELLAS -> R.string.bio_not_enrolled
                                else -> R.string.bio_desc
                            },
                        ),
                        icon = Icons.Outlined.Fingerprint,
                        enabled = usuarioId != null && (activa || disponible == Biometria.Disponibilidad.LISTA),
                    )
                }

                MapitaSectionHeader(stringResource(R.string.settings_map))
                MapitaCard {
                    MapitaSwitchRow(stringResource(R.string.settings_pois), prefs.mostrarPuntosInteres, vm::puntosInteres, subtitle = stringResource(R.string.settings_pois_desc), icon = Icons.Outlined.Place)
                    HorizontalDivider()
                    MapitaSwitchRow(stringResource(R.string.settings_route), prefs.sugerirRuta, vm::sugerirRuta, subtitle = stringResource(R.string.settings_route_desc), icon = Icons.Outlined.Route)
                }

                if (rol != Rol.INVITADO) {
                    MapitaSectionHeader(stringResource(R.string.settings_notifications))
                    MapitaCard {
                        MapitaStatusRow(
                            title = stringResource(R.string.settings_notif_phone),
                            status = stringResource(notificaciones.etiqueta),
                            statusTone = notificaciones.tono,
                            icon = Icons.Outlined.NotificationsActive,
                            detail = if (notificaciones == EstadoPermiso.CONCEDIDO) null else stringResource(R.string.settings_notif_denied),
                            actionLabel = when {
                                notificaciones == EstadoPermiso.CONCEDIDO -> null
                                notificaciones == EstadoPermiso.PENDIENTE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> stringResource(R.string.perm_allow)
                                else -> stringResource(R.string.perm_open_settings)
                            },
                            onAction = {
                                if (notificaciones == EstadoPermiso.PENDIENTE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else abrirAjustesDeLaApp(context)
                            },
                        )
                        val tipos = buildList {
                            add(TipoAviso.REPORTES); add(TipoAviso.EVENTOS)
                            if (rol == Rol.ALUMNO) { add(TipoAviso.HORARIO); add(TipoAviso.CLASES) }
                            if (rol == Rol.ALUMNO || rol == Rol.MAESTRO) add(TipoAviso.RECORDATORIOS)
                        }
                        tipos.forEach { t ->
                            HorizontalDivider()
                            MapitaSwitchRow(
                                stringResource(t.titulo), prefs.avisoActivo(t), { vm.aviso(t, it) },
                                subtitle = stringResource(t.detalle),
                                icon = when (t) {
                                    TipoAviso.REPORTES -> Icons.Outlined.ReportProblem
                                    TipoAviso.EVENTOS -> Icons.Outlined.Event
                                    TipoAviso.HORARIO -> Icons.Outlined.SwapHoriz
                                    TipoAviso.CLASES -> Icons.Outlined.CalendarMonth
                                    TipoAviso.RECORDATORIOS -> Icons.Outlined.Alarm
                                },
                                enabled = notificaciones == EstadoPermiso.CONCEDIDO,
                            )
                        }
                        if (TipoAviso.RECORDATORIOS in tipos && prefs.avisoActivo(TipoAviso.RECORDATORIOS)) {
                            HorizontalDivider()
                            Text(stringResource(R.string.rem_minutes_title), style = MaterialTheme.typography.titleSmall)
                            val opciones = Preferencias.OPCIONES_MINUTOS
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                opciones.forEachIndexed { i, m ->
                                    SegmentedButton(
                                        selected = prefs.minutosRecordatorio == m,
                                        onClick = { vm.minutosRecordatorio(m) },
                                        shape = SegmentedButtonDefaults.itemShape(i, opciones.size),
                                        enabled = notificaciones == EstadoPermiso.CONCEDIDO,
                                    ) { Text(stringResource(R.string.rem_minutes_option, m), maxLines = 1) }
                                }
                            }
                            Text(
                                stringResource(R.string.rem_minutes_desc, prefs.minutosRecordatorio),
                                style = MaterialTheme.typography.bodySmall,
                                color = MapitaTheme.colors.textSecondary,
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                HorizontalDivider()
                                val exacta = if (alarmasExactas) EstadoPermiso.CONCEDIDO else EstadoPermiso.PENDIENTE
                                MapitaStatusRow(
                                    title = stringResource(R.string.rem_exact_title),
                                    status = stringResource(exacta.etiqueta),
                                    statusTone = exacta.tono,
                                    icon = Icons.Outlined.Alarm,
                                    detail = stringResource(if (alarmasExactas) R.string.rem_exact_on else R.string.rem_exact_off),
                                    actionLabel = stringResource(if (alarmasExactas) R.string.perm_manage else R.string.perm_allow),
                                    onAction = { abrirAlarmasExactas(context) },
                                )
                            }
                        }
                        if (notificaciones == EstadoPermiso.CONCEDIDO) {
                            val pruebaTitulo = stringResource(R.string.settings_test_title)
                            val pruebaTexto = stringResource(R.string.settings_test_body)
                            val pruebaOk = stringResource(R.string.settings_test_sent)
                            MapitaTextButton(stringResource(R.string.settings_test), onClick = {
                                notifier.mostrar(TipoAviso.EVENTOS, 999, pruebaTitulo, pruebaTexto, DestinoAviso.Inicio)
                                scope.launch { snackbar.showSnackbar(pruebaOk) }
                            })
                        }
                    }
                }

                MapitaSectionHeader(stringResource(R.string.settings_permissions))
                MapitaCard {
                    MapitaStatusRow(
                        title = stringResource(R.string.perm_location),
                        status = stringResource(ubicacion.etiqueta),
                        statusTone = ubicacion.tono,
                        icon = Icons.Outlined.LocationOn,
                        detail = stringResource(R.string.perm_location_desc),
                        actionLabel = when (ubicacion) {
                            EstadoPermiso.CONCEDIDO -> null
                            EstadoPermiso.PENDIENTE -> stringResource(R.string.perm_allow)
                            EstadoPermiso.DENEGADO -> stringResource(R.string.perm_open_settings)
                        },
                        onAction = {
                            if (ubicacion == EstadoPermiso.PENDIENTE) {
                                pedirUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            } else abrirAjustesDeLaApp(context)
                        },
                    )
                    HorizontalDivider()
                    MapitaStatusRow(
                        title = stringResource(R.string.perm_camera),
                        status = stringResource(camara.etiqueta),
                        statusTone = camara.tono,
                        icon = Icons.Outlined.PhotoCamera,
                        detail = stringResource(R.string.perm_camera_desc),
                        actionLabel = if (camara == EstadoPermiso.CONCEDIDO) stringResource(R.string.perm_manage) else null,
                        onAction = { abrirAjustesDeLaApp(context) },
                    )
                }

                Text("mapITA ${appVersion(context)}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""

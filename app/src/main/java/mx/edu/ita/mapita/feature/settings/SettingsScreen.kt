package mx.edu.ita.mapita.feature.settings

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
import androidx.compose.runtime.Composable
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
    val preferencias: StateFlow<Preferencias> = repo.preferencias.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())
    fun puntosInteres(v: Boolean) = viewModelScope.launch { repo.mostrarPuntosInteres(v) }
    fun sugerirRuta(v: Boolean) = viewModelScope.launch { repo.sugerirRuta(v) }
    fun aviso(t: TipoAviso, v: Boolean) = viewModelScope.launch { repo.aviso(t, v) }
}

/** Estado de un permiso del sistema. */
private enum class EstadoPermiso(val etiqueta: String, val tono: BadgeTone) {
    CONCEDIDO("Permitido", BadgeTone.Success),
    PENDIENTE("Sin decidir", BadgeTone.Neutral),
    DENEGADO("Bloqueado", BadgeTone.Danger),
}

private fun estado(context: Context, permiso: String, preguntado: Boolean): EstadoPermiso {
    if (ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED) return EstadoPermiso.CONCEDIDO
    val activity = context as? Activity
    val puedePreguntar = activity != null && ActivityCompat.shouldShowRequestPermissionRationale(activity, permiso)
    return if (preguntado && !puedePreguntar) EstadoPermiso.DENEGADO else EstadoPermiso.PENDIENTE
}

private fun abrirAjustesDeLaApp(context: Context) = context.startActivity(
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
)

/**
 * «Ajustes de la Aplicación» (RF-14, Figura A.16): preferencias de mapa,
 * avisos por tipo, permisos del teléfono con su estado actual e idioma.
 */
@Composable
fun SettingsScreen(rol: Rol, onBack: () -> Unit) {
    val vm = mapitaViewModel { c, _ -> SettingsViewModel(c.settingsRepository) }
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notifier = remember { (context.applicationContext as MapitaApp).container.notifier }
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
    val notificaciones = remember(refresco) {
        when {
            notifier.permitidas() -> EstadoPermiso.CONCEDIDO
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && "notificaciones" !in preguntados ->
                estado(context, Manifest.permission.POST_NOTIFICATIONS, false)
            else -> EstadoPermiso.DENEGADO
        }
    }

    MapitaScreen(title = "Ajustes de la aplicación", onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {

                MapitaSectionHeader("Preferencia de mapa")
                MapitaCard {
                    MapitaSwitchRow("Mostrar puntos de interés", prefs.mostrarPuntosInteres, vm::puntosInteres, subtitle = "Baños, cafeterías y accesos sobre el mapa", icon = Icons.Outlined.Place)
                    HorizontalDivider()
                    MapitaSwitchRow("Sugerencia de ruta", prefs.sugerirRuta, vm::sugerirRuta, subtitle = "Proponer la ruta a tu próxima clase", icon = Icons.Outlined.Route)
                }

                if (rol != Rol.INVITADO) {
                    MapitaSectionHeader("Notificaciones")
                    MapitaCard {
                        MapitaStatusRow(
                            title = "Avisos en este teléfono",
                            status = notificaciones.etiqueta,
                            statusTone = notificaciones.tono,
                            icon = Icons.Outlined.NotificationsActive,
                            detail = if (notificaciones == EstadoPermiso.CONCEDIDO) null else "Sin este permiso no recibirás avisos de cambio de salón ni de tus reportes.",
                            actionLabel = when {
                                notificaciones == EstadoPermiso.CONCEDIDO -> null
                                notificaciones == EstadoPermiso.PENDIENTE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> "Permitir"
                                else -> "Abrir ajustes"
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
                        }
                        tipos.forEach { t ->
                            HorizontalDivider()
                            MapitaSwitchRow(
                                t.titulo, prefs.avisoActivo(t), { vm.aviso(t, it) },
                                subtitle = t.detalle,
                                icon = when (t) {
                                    TipoAviso.REPORTES -> Icons.Outlined.ReportProblem
                                    TipoAviso.EVENTOS -> Icons.Outlined.Event
                                    TipoAviso.HORARIO -> Icons.Outlined.SwapHoriz
                                    TipoAviso.CLASES -> Icons.Outlined.CalendarMonth
                                },
                                enabled = notificaciones == EstadoPermiso.CONCEDIDO,
                            )
                        }
                        if (notificaciones == EstadoPermiso.CONCEDIDO) {
                            MapitaTextButton("Enviar un aviso de prueba", onClick = {
                                notifier.mostrar(TipoAviso.EVENTOS, 999, "Aviso de prueba de mapITA", "Así se verán tus avisos de cambio de salón, reportes y eventos.", DestinoAviso.Inicio)
                                scope.launch { snackbar.showSnackbar("Aviso enviado: revisa la barra de notificaciones") }
                            })
                        }
                    }
                }

                MapitaSectionHeader("Permisos")
                MapitaCard {
                    MapitaStatusRow(
                        title = "Ubicación",
                        status = ubicacion.etiqueta,
                        statusTone = ubicacion.tono,
                        icon = Icons.Outlined.LocationOn,
                        detail = "Necesaria para mostrar «Tú estás aquí» y trazar rutas. Solo se usa mientras la app está abierta.",
                        actionLabel = when (ubicacion) { EstadoPermiso.CONCEDIDO -> null; EstadoPermiso.PENDIENTE -> "Permitir"; EstadoPermiso.DENEGADO -> "Abrir ajustes" },
                        onAction = {
                            if (ubicacion == EstadoPermiso.PENDIENTE) {
                                pedirUbicacion.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            } else abrirAjustesDeLaApp(context)
                        },
                    )
                    HorizontalDivider()
                    MapitaStatusRow(
                        title = "Cámara",
                        status = camara.etiqueta,
                        statusTone = camara.tono,
                        icon = Icons.Outlined.PhotoCamera,
                        detail = "Se pide al tomar fotos de evidencia en reportes y justificantes.",
                        actionLabel = if (camara == EstadoPermiso.CONCEDIDO) "Administrar" else null,
                        onAction = { abrirAjustesDeLaApp(context) },
                    )
                }

                MapitaSectionHeader("Idioma")
                MapitaCard {
                    MapitaStatusRow(
                        title = "Español (México)",
                        status = "En uso",
                        statusTone = BadgeTone.Success,
                        icon = Icons.Outlined.Language,
                        detail = "La traducción al inglés estará disponible en una próxima versión.",
                    )
                }
                Text("mapITA ${appVersion(context)}", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""

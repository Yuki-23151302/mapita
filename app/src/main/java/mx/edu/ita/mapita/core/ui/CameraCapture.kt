package mx.edu.ita.mapita.core.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.core.designsystem.component.MapitaPermissionDialog

/** Controla la toma de una foto de evidencia con la cámara del teléfono. */
@Stable
class CameraCaptureState internal constructor(private val iniciar: () -> Unit) {
    fun tomarFoto() = iniciar()
}

/**
 * Toma de foto con permiso de cámara (caso borde: permiso pendiente, denegado
 * o denegado para siempre). Si se deniega de forma permanente, explica por qué
 * se necesita y ofrece abrir los ajustes del sistema.
 *
 * @param onFoto ruta local de la foto tomada.
 */
@Composable
fun rememberCameraCapture(onFoto: (String) -> Unit): CameraCaptureState {
    val context = LocalContext.current
    val storage = remember { (context.applicationContext as MapitaApp).container.fotoStorage }
    var rutaPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarExplicacion by rememberSaveable { mutableStateOf(false) }
    var deniegoPermanente by rememberSaveable { mutableStateOf(false) }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val ruta = rutaPendiente
        if (ok && ruta != null) onFoto(ruta)
        rutaPendiente = null
    }

    fun abrirCamara() {
        val (uri: Uri, ruta) = storage.nuevoArchivoCamara()
        rutaPendiente = ruta
        camara.launch(uri)
    }

    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) {
            abrirCamara()
        } else {
            val activity = context as? Activity
            // Si el sistema ya no mostrará el diálogo, solo queda ir a Ajustes.
            deniegoPermanente = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            mostrarExplicacion = true
        }
    }

    if (mostrarExplicacion) {
        MapitaPermissionDialog(
            title = "Permiso de cámara",
            rationale = if (deniegoPermanente)
                "Desactivaste el acceso a la cámara. Para tomar fotos de evidencia, actívalo en Ajustes › Permisos. También puedes elegir fotos de tu galería."
            else
                "mapITA usa la cámara solo para tomar fotos de la falla o de tu justificante. Puedes elegir fotos de tu galería si prefieres.",
            confirmLabel = if (deniegoPermanente) "Abrir ajustes" else "Permitir cámara",
            onConfirm = {
                mostrarExplicacion = false
                if (deniegoPermanente) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                } else {
                    permiso.launch(Manifest.permission.CAMERA)
                }
            },
            onDismiss = { mostrarExplicacion = false },
            icon = Icons.Outlined.NoPhotography,
        )
    }

    return remember {
        CameraCaptureState {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                abrirCamara()
            } else {
                permiso.launch(Manifest.permission.CAMERA)
            }
        }
    }
}

package mx.edu.ita.mapita.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import mx.edu.ita.mapita.core.map.LonLat
import kotlin.coroutines.resume

/**
 * Ubicación actual del teléfono con el `LocationManager` del sistema (sin Google Play Services):
 * pide una lectura nueva al GPS o a la red y, si tarda, usa la última conocida si es reciente.
 */
object UbicacionActual {
    private const val ESPERA_MS = 12_000L
    private const val ULTIMA_VALIDA_MS = 2 * 60_000L

    fun tienePermiso(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun activada(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    /** null si no hay permiso, la ubicación está apagada o no se obtuvo a tiempo. */
    @SuppressLint("MissingPermission")
    suspend fun obtener(context: Context): LonLat? {
        if (!tienePermiso(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val proveedores = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (proveedores.isEmpty()) return null
        val ultima = proveedores.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .filter { System.currentTimeMillis() - it.time < ULTIMA_VALIDA_MS }
            .minByOrNull { it.accuracy }
        val nueva = withTimeoutOrNull(ESPERA_MS) { actual(context, lm, proveedores.first()) }
        return (nueva ?: ultima)?.let { LonLat(it.longitude, it.latitude) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun actual(context: Context, lm: LocationManager, proveedor: String): Location? =
        suspendCancellableCoroutine { cont ->
            val cancelar = CancellationSignal()
            cont.invokeOnCancellation { cancelar.cancel() }
            LocationManagerCompat.getCurrentLocation(lm, proveedor, cancelar, ContextCompat.getMainExecutor(context)) { loc ->
                if (cont.isActive) cont.resume(loc)
            }
        }
}

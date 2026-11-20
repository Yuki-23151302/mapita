package mx.edu.ita.mapita.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

/** Observa si el dispositivo tiene internet (para el aviso «Sin conexión»). */
class ConnectivityObserver(context: Context, scope: CoroutineScope) {

    private val manager = context.getSystemService(ConnectivityManager::class.java)

    val enLinea: StateFlow<Boolean> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(estadoActual()) }
            override fun onLost(network: Network) { trySend(estadoActual()) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { trySend(estadoActual()) }
        }
        trySend(estadoActual())
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, estadoActual())

    fun estadoActual(): Boolean {
        val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}

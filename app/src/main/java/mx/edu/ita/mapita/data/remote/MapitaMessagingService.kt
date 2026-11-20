package mx.edu.ita.mapita.data.remote

import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.core.notifications.DestinoAviso
import mx.edu.ita.mapita.data.repository.TipoAviso

/**
 * Avisos remotos de Firebase Cloud Messaging.
 *
 * Mensaje esperado (consola de Firebase › Messaging, tema [TEMA_GENERAL]):
 * - Título y texto de la notificación.
 * - Datos opcionales: `tipo` = reportes | eventos | horario | clases (canal y
 *   preferencia que se respetan) y `reporteId` para abrir ese reporte al tocarla.
 *
 * Con la app abierta el aviso se muestra aquí; en segundo plano lo muestra Android
 * con el ícono y canal por defecto declarados en el manifiesto.
 */
class MapitaMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val container = (application as MapitaApp).container
        val tipo = mensaje.data["tipo"]
            ?.let { valor -> TipoAviso.entries.firstOrNull { it.name.equals(valor, ignoreCase = true) } }
            ?: TipoAviso.EVENTOS
        // onMessageReceived corre en un hilo de fondo: leer la preferencia de forma bloqueante es seguro.
        val activo = runBlocking { container.settingsRepository.preferencias.first().avisoActivo(tipo) }
        if (!activo) return

        val texto = mensaje.notification?.body ?: mensaje.data["texto"] ?: return
        val titulo = mensaje.notification?.title ?: mensaje.data["titulo"] ?: "mapITA"
        val destino = mensaje.data["reporteId"]?.let { DestinoAviso.Reporte(it) } ?: DestinoAviso.Inicio
        container.notifier.mostrar(tipo, (mensaje.messageId ?: texto).hashCode(), titulo, texto, destino)
    }

    override fun onNewToken(token: String) {
        // Sin servidor propio los avisos se envían por tema; al renovarse el token se
        // vuelve a suscribir el dispositivo.
        suscribir()
    }

    companion object {
        const val TEMA_GENERAL = "avisos"

        fun suscribir() {
            runCatching { FirebaseMessaging.getInstance().subscribeToTopic(TEMA_GENERAL) }
        }
    }
}

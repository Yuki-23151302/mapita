package mx.edu.ita.mapita.core.notifications

import androidx.annotation.StringRes
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import mx.edu.ita.mapita.MainActivity
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.data.repository.TipoAviso

/** Destino al tocar una notificación. */
sealed interface DestinoAviso {
    data class Reporte(val id: String) : DestinoAviso
    /** El aviso de cambio de salón se muestra solo al abrir la app. */
    data object Inicio : DestinoAviso

    companion object {
        const val EXTRA_TIPO = "mapita_destino"
        const val EXTRA_ID = "mapita_destino_id"

        fun desde(intent: Intent?): DestinoAviso? = when (intent?.getStringExtra(EXTRA_TIPO)) {
            "reporte" -> intent.getStringExtra(EXTRA_ID)?.let(::Reporte)
            "inicio" -> Inicio
            else -> null
        }
    }
}

/**
 * Notificaciones locales con un canal por tipo de aviso, para que el usuario
 * también pueda ajustarlas desde Android. Con Firebase Cloud Messaging el
 * mismo notificador mostrará los avisos que lleguen del servidor.
 */
class MapitaNotifier(private val context: Context) {
    /** Texto traducido al idioma activo de la app (las notificaciones se crean fuera de Compose). */
    fun cadena(@StringRes id: Int, vararg args: Any): String = context.getString(id, *args)


    fun crearCanales() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        TipoAviso.entries.forEach { t ->
            manager.createNotificationChannel(
                NotificationChannel(canal(t), context.getString(t.titulo), NotificationManager.IMPORTANCE_DEFAULT).apply { description = context.getString(t.detalle) },
            )
        }
    }

    /** true si Android permite mostrar notificaciones (permiso en Android 13+). */
    fun permitidas(): Boolean {
        val permiso = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permiso && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun mostrar(tipo: TipoAviso, id: Int, titulo: String, texto: String, destino: DestinoAviso) {
        if (!permitidas()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            when (destino) {
                is DestinoAviso.Reporte -> { putExtra(DestinoAviso.EXTRA_TIPO, "reporte"); putExtra(DestinoAviso.EXTRA_ID, destino.id) }
                DestinoAviso.Inicio -> putExtra(DestinoAviso.EXTRA_TIPO, "inicio")
            }
        }
        val pending = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notificacion = NotificationCompat.Builder(context, canal(tipo))
            .setSmallIcon(R.drawable.ic_stat_mapita)
            .setColor(ContextCompat.getColor(context, R.color.green_primary))
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notificacion)
        } catch (_: SecurityException) {
            // El permiso se revocó entre la verificación y el envío: se omite el aviso.
        }
    }

    private fun canal(t: TipoAviso) = "mapita_${t.name.lowercase()}"
}

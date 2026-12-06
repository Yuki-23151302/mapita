package mx.edu.ita.mapita.core.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

/**
 * Intents hacia aplicaciones externas (correo, WhatsApp, teléfono, SMS, navegador,
 * mapas). Devuelven false si no hay una app que pueda abrirlos, para avisar al usuario.
 */
object AppsExternas {
    fun correo(context: Context, para: String, asunto: String) = abrir(context,
        Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(para))
            putExtra(Intent.EXTRA_SUBJECT, asunto)
        })

    /** Chat de WhatsApp por enlace oficial wa.me (abre la app o, si no está, el navegador). */
    fun whatsapp(context: Context, numeroInternacional: String, mensaje: String) =
        web(context, "https://wa.me/${numeroInternacional.filter(Char::isDigit)}?text=${Uri.encode(mensaje)}")

    /** Abre el marcador con el número escrito; no llama sin que el usuario confirme. */
    fun llamar(context: Context, numero: String) = abrir(context, Intent(Intent.ACTION_DIAL, "tel:$numero".toUri()))

    fun sms(context: Context, numero: String, mensaje: String) = abrir(context,
        Intent(Intent.ACTION_SENDTO, "smsto:$numero".toUri()).putExtra("sms_body", mensaje))

    fun web(context: Context, url: String) = abrir(context, Intent(Intent.ACTION_VIEW, url.toUri()))

    fun mapa(context: Context, consulta: String) = abrir(context, Intent(Intent.ACTION_VIEW, "geo:0,0?q=${Uri.encode(consulta)}".toUri()))

    /** Hoja «Compartir» del sistema. */
    fun compartir(context: Context, texto: String, titulo: String) = abrir(context,
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto), titulo))

    private fun abrir(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: ActivityNotFoundException) { false }
}

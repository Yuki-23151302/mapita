package mx.edu.ita.mapita.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.data.repository.TipoAviso
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Qué clases merecen recordatorio ahora (lógica pura, probada con JUnit). */
object Recordatorios {
    /** Minutos de anticipación máxima del aviso «Te toca…». */
    const val ANTICIPACION_MIN = 20L

    fun proximas(clases: List<Clase>, ahora: LocalDateTime, minutos: Long = ANTICIPACION_MIN): List<Clase> {
        val hora = ahora.toLocalTime()
        return clases.filter {
            it.diaSemana == ahora.dayOfWeek.value &&
                it.estado != EstadoClase.CANCELADA &&
                it.horaInicio.isAfter(hora) &&
                !it.horaInicio.isAfter(hora.plusMinutes(minutos))
        }
    }
}

/**
 * Trabajo periódico (WorkManager, cada 15 min, aun con la app cerrada):
 *
 * 1. **Respaldo del recordatorio de clase** «Te toca Redes a las 10:00 · L-2 · Aula 3»: la alarma
 *    exacta ([AlarmasDeClase]) avisa N minutos antes (Ajustes: 5, 10 o 15); si Android la retrasó,
 *    este trabajo avisa dentro de esos minutos. Reprograma las alarmas y funciona sin internet.
 * 2. **Sincronización en segundo plano**: al despertar, el proceso abre la escucha de Firestore
 *    (`SincronizacionNube`) y `NotificationWatcher` avisa de cambios de salón, estado de reportes
 *    o reportes nuevos aunque la app no esté abierta. En el plan Spark no hay Cloud Functions para
 *    enviar *push* desde el servidor, así que este trabajo cumple esa función.
 */
class RecordatoriosWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? MapitaApp ?: return Result.success()
        val c = app.container
        c.datosListos.await()
        val usuarioId = c.sessionRepository.sesion.first().usuarioId ?: return Result.success()
        val usuario = c.authRepository.observarUsuario(usuarioId).first() ?: return Result.success()

        val prefs = c.settingsRepository.preferencias.first()
        if (prefs.avisoActivo(TipoAviso.RECORDATORIOS)) {
            val clases = when (usuario.rol) {
                Rol.ALUMNO -> c.academicRepository.clasesDeAlumno(usuarioId).first()
                Rol.MAESTRO -> c.teacherRepository.clasesDeDocente(usuarioId).first()
                else -> emptyList()
            }
            val ahora = LocalDateTime.now()
            Recordatorios.proximas(clases, ahora, prefs.minutosRecordatorio.toLong()).forEach { clase ->
                RecordatorioDeClase.mostrarUnaVez(applicationContext, clase, ahora.toLocalDate())
            }
        }
        c.programadorRecordatorios.refrescar()
        // Margen para que la escucha de Firestore traiga cambios y se generen sus avisos.
        delay(ESPERA_SINCRONIZACION_MS)
        return Result.success()
    }

    companion object {
        private const val NOMBRE = "mapita_recordatorios"
        private const val ESPERA_SINCRONIZACION_MS = 20_000L

        fun programar(context: Context) {
            val trabajo = PeriodicWorkRequestBuilder<RecordatoriosWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, trabajo)
        }
    }
}

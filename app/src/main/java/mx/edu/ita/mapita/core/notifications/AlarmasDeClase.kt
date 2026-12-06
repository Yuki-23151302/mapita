package mx.edu.ita.mapita.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.MapitaApp
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.ui.Formatos
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.SessionRepository
import mx.edu.ita.mapita.data.repository.SettingsRepository
import mx.edu.ita.mapita.data.repository.TeacherRepository
import mx.edu.ita.mapita.data.repository.TipoAviso
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Un recordatorio por clase y día: suena [disparo] = inicio − minutos elegidos en Ajustes. */
data class AlarmaClase(val claseId: String, val fecha: LocalDate, val disparo: LocalDateTime) {
    /** Misma clave que usa el trabajo periódico, para no avisar dos veces la misma clase. */
    val clave: String get() = "${claseId}_$fecha"
}

/**
 * Alarmas exactas de Android (AlarmManager) para el recordatorio «Te toca…»:
 * llega justo N minutos antes aunque la app esté cerrada y el teléfono en reposo.
 *
 * - Con el permiso «Alarmas y recordatorios» (Android 12+) se usa `setExactAndAllowWhileIdle`.
 * - Sin él, `setWindow` de ±5 min: Android la agrupa con otras alarmas para ahorrar batería.
 * - El trabajo periódico ([RecordatoriosWorker]) sigue de respaldo y reprograma cada 15 min.
 */
class AlarmasDeClase(private val context: Context) {
    private val alarmas: AlarmManager? get() = context.getSystemService(AlarmManager::class.java)
    private val registro get() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** true si Android permite alarmas exactas (siempre antes de Android 12). */
    fun exactasPermitidas(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmas?.canScheduleExactAlarms() == true

    /** Reemplaza las alarmas programadas por [nuevas] (las que ya no aplican se cancelan). */
    fun programar(nuevas: List<AlarmaClase>) {
        val manager = alarmas ?: return
        val anteriores = registro.getStringSet(CLAVES, emptySet()).orEmpty()
        val vigentes = nuevas.map { it.clave }.toSet()
        (anteriores - vigentes).forEach { manager.cancel(pendiente(it, null)) }
        val exactas = exactasPermitidas()
        val ahora = System.currentTimeMillis()
        nuevas.forEach { a ->
            val ms = a.disparo.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = pendiente(a.clave, a)
            runCatching {
                if (exactas) manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
                // Sin permiso: ventana de ±5 min alrededor de la hora (sin ella Android la retrasa hasta 1 h).
                else manager.setWindow(AlarmManager.RTC_WAKEUP, maxOf(ahora, ms - MARGEN_MS), 2 * MARGEN_MS, pi)
            }
        }
        registro.edit { putStringSet(CLAVES, vigentes) }
    }

    private fun pendiente(clave: String, a: AlarmaClase?): PendingIntent {
        val intent = Intent(context, RecordatorioReceiver::class.java).setAction(ACCION)
        a?.let { intent.putExtra(EXTRA_CLASE, it.claseId).putExtra(EXTRA_FECHA, it.fecha.toString()) }
        return PendingIntent.getBroadcast(context, clave.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        private const val PREFS = "alarmas_clase"
        private const val CLAVES = "claves"
        private const val MARGEN_MS = 5 * 60_000L
        const val ACCION = "mx.edu.ita.mapita.RECORDATORIO_CLASE"
        const val EXTRA_CLASE = "clase"
        const val EXTRA_FECHA = "fecha"

        /**
         * Alarmas de las próximas 24 h (lógica pura, probada con JUnit). No se programan las que ya
         * pasaron ni las de una clase cancelada hoy; mañana la clase vuelve a su horario normal.
         */
        fun calcular(clases: List<Clase>, ahora: LocalDateTime, minutos: Int): List<AlarmaClase> {
            val hoy = ahora.toLocalDate()
            return clases.flatMap { c ->
                listOf(hoy, hoy.plusDays(1))
                    .filter { it.dayOfWeek.value == c.diaSemana }
                    .filterNot { it == hoy && c.estado == EstadoClase.CANCELADA }
                    .map { f -> AlarmaClase(c.id, f, LocalDateTime.of(f, c.horaInicio).minusMinutes(minutos.toLong())) }
            }.filter { it.disparo.isAfter(ahora) && !it.disparo.isAfter(ahora.plusHours(24)) }
                .sortedBy { it.disparo }
        }
    }
}

/**
 * Mantiene las alarmas al día: al iniciar o cerrar sesión, al cambiar el horario (p. ej. clase
 * cancelada), al cambiar los minutos o apagar los recordatorios en Ajustes y en cada [refrescar].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProgramadorRecordatorios(
    private val sesion: SessionRepository,
    private val auth: AuthRepository,
    private val academico: AcademicRepository,
    private val docente: TeacherRepository,
    private val ajustes: SettingsRepository,
    private val alarmas: AlarmasDeClase,
) {
    private val refrescos = MutableStateFlow(0)

    /** Recalcula (p. ej. al volver de dar el permiso de alarmas exactas o cada 15 min). */
    fun refrescar() { refrescos.value++ }

    fun iniciar(scope: CoroutineScope) = scope.launch {
        combine(clasesDelUsuario(), ajustes.preferencias, refrescos) { clases, prefs, _ ->
            if (!prefs.avisoActivo(TipoAviso.RECORDATORIOS)) emptyList()
            else AlarmasDeClase.calcular(clases, LocalDateTime.now(), prefs.minutosRecordatorio)
        }.collect { runCatching { alarmas.programar(it) } }
    }

    private fun clasesDelUsuario(): Flow<List<Clase>> =
        sesion.sesion.map { it.usuarioId }.distinctUntilChanged().flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else auth.observarUsuario(id).map { it?.rol }.distinctUntilChanged().flatMapLatest { rol ->
                when (rol) {
                    Rol.ALUMNO -> academico.clasesDeAlumno(id)
                    Rol.MAESTRO -> docente.clasesDeDocente(id)
                    else -> flowOf(emptyList())
                }
            }
        }
}

/** Muestra el recordatorio cuando suena la alarma (lee la clase actual: si la cancelaron, no avisa). */
class RecordatorioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmasDeClase.ACCION) return
        val claseId = intent.getStringExtra(AlarmasDeClase.EXTRA_CLASE) ?: return
        val fecha = intent.getStringExtra(AlarmasDeClase.EXTRA_FECHA)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return
        val app = context.applicationContext as? MapitaApp ?: return
        val pendiente = goAsync()
        app.container.applicationScope.launch {
            try {
                RecordatorioDeClase.avisar(context, claseId, fecha)
                app.container.programadorRecordatorios.refrescar()
            } finally {
                pendiente.finish()
            }
        }
    }
}

/** Aviso «Te toca…» compartido por la alarma exacta y el trabajo periódico (una vez por clase y día). */
object RecordatorioDeClase {
    private const val PREFS = "recordatorios_enviados"

    suspend fun avisar(context: Context, claseId: String, fecha: LocalDate) {
        val c = (context.applicationContext as? MapitaApp)?.container ?: return
        c.datosListos.await()
        if (!c.settingsRepository.preferencias.first().avisoActivo(TipoAviso.RECORDATORIOS)) return
        val usuarioId = c.sessionRepository.sesion.first().usuarioId ?: return
        val rol = c.authRepository.observarUsuario(usuarioId).first()?.rol ?: return
        val clases = when (rol) {
            Rol.ALUMNO -> c.academicRepository.clasesDeAlumno(usuarioId).first()
            Rol.MAESTRO -> c.teacherRepository.clasesDeDocente(usuarioId).first()
            else -> return
        }
        val clase = clases.firstOrNull { it.id == claseId } ?: return
        if (fecha == LocalDate.now() && clase.estado == EstadoClase.CANCELADA) return
        mostrarUnaVez(context, clase, fecha)
    }

    fun mostrarUnaVez(context: Context, clase: Clase, fecha: LocalDate) {
        val c = (context.applicationContext as? MapitaApp)?.container ?: return
        val clave = "${clase.id}_$fecha"
        val enviados = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (enviados.getBoolean(clave, false)) return
        c.notifier.mostrar(
            TipoAviso.RECORDATORIOS, clave.hashCode(),
            c.notifier.cadena(R.string.notif_class_reminder, clase.materia, Formatos.hora(clase.horaInicio)),
            "${clase.edificioNombre} · ${clase.salon.nombre} · ${Formatos.piso(clase.salon.piso)}",
            DestinoAviso.Inicio,
        )
        enviados.edit { putBoolean(clave, true) }
    }
}

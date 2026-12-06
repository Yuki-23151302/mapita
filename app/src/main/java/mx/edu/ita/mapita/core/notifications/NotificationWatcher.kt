package mx.edu.ita.mapita.core.notifications

import mx.edu.ita.mapita.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.EventRepository
import mx.edu.ita.mapita.data.repository.ReportRepository
import mx.edu.ita.mapita.data.repository.SessionRepository
import mx.edu.ita.mapita.data.repository.SettingsRepository
import mx.edu.ita.mapita.data.repository.TipoAviso
import java.time.LocalDate

/** Lógica pura para detectar qué cambió entre dos lecturas (probada en pruebas unitarias). */
object Diferencias {
    /** Claves cuyo valor cambió (las claves nuevas no cuentan como cambio). */
    fun <K, V> cambiados(antes: Map<K, V>, despues: Map<K, V>): List<K> =
        despues.filter { (k, v) -> k in antes && antes[k] != v }.keys.toList()

    /** Elementos que aparecen ahora y no estaban antes. */
    fun <T> nuevos(antes: Set<T>, despues: Set<T>): Set<T> = despues - antes
}

/**
 * Observa la información del usuario con sesión y genera avisos locales
 * cuando algo cambia mientras la app está en uso o en segundo plano (RF-07,
 * CP-12). La primera lectura de cada fuente solo sirve de referencia, así que
 * abrir la app no dispara avisos viejos. Respeta las preferencias del usuario.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationWatcher(
    private val sesion: SessionRepository,
    private val auth: AuthRepository,
    private val academico: AcademicRepository,
    private val reportes: ReportRepository,
    private val eventos: EventRepository,
    private val ajustes: SettingsRepository,
    private val notifier: MapitaNotifier,
) {
    fun iniciar(scope: CoroutineScope) {
        sesion.sesion
            .map { it.usuarioId }
            .distinctUntilChanged()
            .flatMapLatest { id -> if (id == null) emptyFlow() else fuentes(id) }
            .launchIn(scope)
    }

    private suspend fun activo(tipo: TipoAviso) = ajustes.preferencias.first().avisoActivo(tipo)

    private suspend fun fuentes(usuarioId: String): Flow<Unit> {
        val rol = auth.observarUsuario(usuarioId).first()?.rol ?: return emptyFlow()
        val lista = mutableListOf(vigilarReportes(usuarioId), vigilarEventos())
        if (rol == Rol.ADMINISTRADOR) lista += vigilarReportesNuevos(usuarioId)
        if (rol == Rol.ALUMNO) {
            lista += vigilarCambiosDeSalon(usuarioId)
            lista += vigilarEstadoDeClases(usuarioId)
        }
        return merge(*lista.toTypedArray())
    }

    private fun vigilarReportes(usuarioId: String): Flow<Unit> {
        var antes: Map<String, EstadoReporte>? = null
        return reportes.bandeja(usuarioId, verTodos = false).map { lista ->
            val ahora = lista.associate { it.id to it.estado }
            antes?.let { previo ->
                if (activo(TipoAviso.REPORTES)) {
                    Diferencias.cambiados(previo, ahora).forEach { id ->
                        val r = lista.first { it.id == id }
                        notifier.mostrar(
                            TipoAviso.REPORTES, id.hashCode(),
                            notifier.cadena(R.string.notif_report_changed, notifier.cadena(r.estado.etiqueta)),
                            "${notifier.cadena(r.tipo.etiqueta)} · ${r.area}, ${r.edificioNombre}",
                            DestinoAviso.Reporte(id),
                        )
                    }
                }
            }
            antes = ahora
        }
    }

    /** Administrador: reportes nuevos que llegan de la nube (los crea la comunidad en otros teléfonos). */
    private fun vigilarReportesNuevos(adminId: String): Flow<Unit> {
        var antes: Set<String>? = null
        return reportes.bandeja(adminId, verTodos = true).map { lista ->
            val ahora = lista.map { it.id }.toSet()
            antes?.let { previo ->
                if (activo(TipoAviso.REPORTES)) {
                    Diferencias.nuevos(previo, ahora).forEach { id ->
                        val r = lista.first { it.id == id }
                        if (r.autorId == adminId) return@forEach
                        notifier.mostrar(
                            TipoAviso.REPORTES, id.hashCode(),
                            notifier.cadena(R.string.notif_new_report, notifier.cadena(r.tipo.etiqueta)),
                            "${r.area}, ${r.edificioNombre} · ${r.autorNombre}",
                            DestinoAviso.Reporte(id),
                        )
                    }
                }
            }
            antes = ahora
        }
    }

    private fun vigilarEventos(): Flow<Unit> {
        var antes: Set<String>? = null
        return eventos.proximos().map { lista ->
            val ahora = lista.map { it.id }.toSet()
            antes?.let { previo ->
                if (activo(TipoAviso.EVENTOS)) {
                    Diferencias.nuevos(previo, ahora).forEach { id ->
                        val e = lista.first { it.id == id }
                        notifier.mostrar(TipoAviso.EVENTOS, id.hashCode(), notifier.cadena(R.string.notif_new_event, e.titulo), "${e.lugar} · ${e.inicio.toLocalDate()}", DestinoAviso.Inicio)
                    }
                }
            }
            antes = ahora
        }
    }

    private fun vigilarCambiosDeSalon(alumnoId: String): Flow<Unit> {
        var antes: Set<Long>? = null
        return academico.avisosPendientes(alumnoId).map { lista ->
            val ahora = lista.map { it.id }.toSet()
            antes?.let { previo ->
                if (activo(TipoAviso.HORARIO)) {
                    Diferencias.nuevos(previo, ahora).forEach { id ->
                        val a = lista.first { it.id == id }
                        notifier.mostrar(
                            TipoAviso.HORARIO, id.toInt(),
                            notifier.cadena(R.string.notif_room_changed, a.materia),
                            notifier.cadena(R.string.notif_room_now, a.edificioNuevo, a.salonNuevo.nombre),
                            DestinoAviso.Inicio,
                        )
                    }
                }
            }
            antes = ahora
        }
    }

    private fun vigilarEstadoDeClases(alumnoId: String): Flow<Unit> {
        var antes: Map<String, EstadoClase>? = null
        return academico.clasesDeAlumno(alumnoId).map { clases ->
            val hoy = clases.filter { it.diaSemana == LocalDate.now().dayOfWeek.value }
            val ahora = hoy.associate { it.id to it.estado }
            antes?.let { previo ->
                if (activo(TipoAviso.CLASES)) {
                    Diferencias.cambiados(previo, ahora).forEach { id ->
                        val c = hoy.first { it.id == id }
                        notifier.mostrar(TipoAviso.CLASES, id.hashCode(), notifier.cadena(R.string.notif_class_state, c.materia, notifier.cadena(c.estado.etiqueta)), "${c.edificioNombre} · ${c.salon.nombre}", DestinoAviso.Inicio)
                    }
                }
            }
            antes = ahora
        }
    }
}

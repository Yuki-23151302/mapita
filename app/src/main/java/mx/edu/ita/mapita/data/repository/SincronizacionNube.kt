package mx.edu.ita.mapita.data.repository

import mx.edu.ita.mapita.data.remote.firestore.MapaCampusDto
import mx.edu.ita.mapita.core.map.MapFileStorage
import androidx.room.withTransaction
import com.google.firebase.firestore.FieldPath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.data.local.entity.AsistenciaEntity
import mx.edu.ita.mapita.data.local.entity.AvisoCambioSalonEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity
import mx.edu.ita.mapita.data.remote.firestore.AsistenciaDto
import mx.edu.ita.mapita.data.remote.firestore.ClaseNubeDto
import mx.edu.ita.mapita.data.remote.firestore.FirestoreRemoto
import mx.edu.ita.mapita.data.remote.firestore.Instantanea
import mx.edu.ita.mapita.data.remote.firestore.ReporteDto
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Escucha en tiempo real de Cloud Firestore (snapshot listeners) → Room.
 *
 * Las pantallas siempre leen de Room, así que cualquier cambio que llegue de la nube aparece
 * solo, y sin conexión se muestra lo último que se descargó. Según el perfil de la sesión:
 *
 * | Perfil | Escucha | Efecto en este teléfono |
 * |---|---|---|
 * | Todos (incluido invitado) | `eventos` | La cartelera se reemplaza por la de la nube (Admin → App). |
 * | Todos (incluido invitado) | `mapa/campus` | El mapa 3D se actualiza con el último GeoJSON que subió el administrador. |
 * | Administrador | `reportes` (todos) | Los reportes nuevos o actualizados aparecen en su panel (Alumno/Maestro → Admin). |
 * | Alumno / Maestro | `reportes` propios | El estado que asigna el administrador aparece en su seguimiento. |
 * | Alumno | `clases` de sus grupos | Cambio de salón (aviso «Cambio de Salón») y estado de la clase (Maestro → Alumnos). |
 * | Alumno | `asistencias` propias | Su pase de lista y sus estadísticas de asistencia. |
 * | Maestro | `asistencias` de hoy de sus clases | Los alumnos que registraron asistencia con el código QR. |
 *
 * Solo se aplican instantáneas confirmadas por el servidor (no las que vienen de la caché), para
 * que sin red no se borre lo guardado. Si las reglas rechazan una escucha, se reintenta cada 30 s.
 */
class SincronizacionNube(
    private val db: MapitaDatabase,
    private val sesion: SessionRepository,
    private val eventos: EventCloudSync,
    private val mapa: MapFileStorage,
    private val scope: CoroutineScope,
) {
    private val academico = db.academicoDao()
    private val reportes = db.reporteDao()
    private val usuarios = db.usuarioDao()

    fun iniciar() = scope.launch {
        sesion.sesion.map { it.usuarioId to it.invitado }.distinctUntilChanged().collectLatestSafe { (usuarioId, invitado) ->
            if (usuarioId == null && !invitado) return@collectLatestSafe // pantalla de acceso: nada que escuchar
            val usuario = usuarioId?.let { usuarios.porId(it) }
            coroutineScope {
                launch { persistente(FirestoreRemoto.eventos.observar()) { eventos.aplicar(it.documentos.map { d -> d.second }) } }
                // Mapa del campus: lo publica el administrador y lo reciben todos (también el invitado).
                launch {
                    // También desde la caché: recibirDeNube solo instala versiones más nuevas y válidas.
                    persistente(FirestoreRemoto.mapa.observar(), aceptarCache = true) { snap ->
                        snap.documentos.firstOrNull { it.first == MapaCampusDto.ID }?.second?.let { mapa.recibirDeNube(it.geojson, it.version) }
                    }
                }
                when (usuario?.rol) {
                    Rol.ADMINISTRADOR -> launch { persistente(FirestoreRemoto.reportes.observar()) { aplicarReportes(it) } }
                    Rol.ALUMNO -> {
                        launch { persistente(FirestoreRemoto.reportes.observar { c -> c.whereEqualTo("autorCorreo", usuario.correo) }) { aplicarReportes(it) } }
                        launch { escucharClasesDeAlumno(usuario.id) }
                        launch {
                            persistente(FirestoreRemoto.asistencias.observar { c -> c.whereEqualTo("alumnoCorreo", usuario.correo) }) { aplicarAsistencias(it) }
                        }
                    }
                    Rol.MAESTRO -> {
                        launch { persistente(FirestoreRemoto.reportes.observar { c -> c.whereEqualTo("autorCorreo", usuario.correo) }) { aplicarReportes(it) } }
                        launch {
                            persistente(
                                FirestoreRemoto.asistencias.observar { c ->
                                    c.whereEqualTo("docenteId", usuario.id).whereEqualTo("fecha", LocalDate.now().toString())
                                },
                            ) { aplicarAsistencias(it) }
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    /** Mantiene la escucha viva: si se corta (reglas, red, sesión de Auth aún no lista), reintenta. */
    private suspend fun <T> persistente(
        flujo: Flow<Instantanea<T>>,
        aceptarCache: Boolean = false,
        aplicar: suspend (Instantanea<T>) -> Unit,
    ) = coroutineScope {
        while (isActive) {
            runCatching { flujo.collect { if (aceptarCache || !it.desdeCache) runCatching { aplicar(it) } } }
            delay(REINTENTO_MS)
        }
    }

    private suspend fun escucharClasesDeAlumno(alumnoId: String) {
        val ids = academico.idsClasesDeAlumno(alumnoId).take(30) // límite de whereIn en Firestore
        if (ids.isEmpty()) return
        persistente(FirestoreRemoto.clases.observar { c -> c.whereIn(FieldPath.documentId(), ids) }) { snap ->
            snap.documentos.forEach { (_, dto) -> aplicarClase(dto) }
        }
    }

    /** Aplica el estado/salón que publicó el maestro; si cambió el salón, crea el aviso para el alumno. */
    suspend fun aplicarClase(dto: ClaseNubeDto) {
        val local = academico.claseEntidad(dto.claseId) ?: return
        val estado = EstadoClase.entries.firstOrNull { it.name == dto.estado }
        val antes = academico.clase(local.id).first()
        db.withTransaction {
            if (dto.salonId != local.salonId && academico.salon(dto.salonId) != null) {
                academico.cambiarSalon(local.id, dto.salonId)
                academico.insertarAviso(
                    AvisoCambioSalonEntity(
                        claseId = local.id,
                        salonAnterior = dto.salonAnterior ?: antes?.let { "${it.edificioNombre} · ${it.salonNombre}" }.orEmpty(),
                        salonNuevoId = dto.salonId,
                        fecha = runCatching { LocalDateTime.parse(dto.actualizadoEn) }.getOrDefault(LocalDateTime.now()),
                        visto = false,
                    ),
                )
            }
            if (estado != null && estado != local.estado) academico.cambiarEstado(local.id, estado)
        }
    }

    private suspend fun aplicarAsistencias(snap: Instantanea<AsistenciaDto>) {
        snap.documentos.forEach { (_, a) ->
            val estado = EstadoAsistencia.entries.firstOrNull { it.name == a.estado } ?: return@forEach
            val fecha = runCatching { LocalDate.parse(a.fecha) }.getOrNull() ?: return@forEach
            if (academico.claseEntidad(a.claseId) == null || academico.existeUsuario(a.alumnoId) == 0) return@forEach
            // Un registro por QR solo cuenta si el número de control coincide con el alumno (las reglas
            // ya exigen que coincida con el correo de quien lo escribió).
            if (a.via == "QR" && academico.controlDe(a.alumnoId) != a.alumnoControl) return@forEach
            academico.registrarAsistencia(AsistenciaEntity(claseId = a.claseId, alumnoId = a.alumnoId, fecha = fecha, estado = estado))
        }
    }

    /** Alta o cambio de estado de reportes recibidos de la nube (el seguimiento local se conserva). */
    private suspend fun aplicarReportes(snap: Instantanea<ReporteDto>) {
        snap.documentos.forEach { (_, dto) ->
            val estado = dto.estadoReporte() ?: return@forEach
            if (reportes.existeEdificio(dto.edificioId) == 0) return@forEach
            val local = reportes.porId(dto.id)
            db.withTransaction {
                if (local == null) {
                    asegurarAutor(dto)
                    val entidad = dto.aEntidad()
                    reportes.guardar(entidad)
                    reportes.agregarSeguimiento(SeguimientoReporteEntity(reporteId = dto.id, estado = estado, fecha = entidad.creadoEn, nota = dto.nota))
                } else if (local.estado != estado) {
                    reportes.cambiarEstado(dto.id, estado)
                    reportes.agregarSeguimiento(
                        SeguimientoReporteEntity(
                            reporteId = dto.id, estado = estado,
                            fecha = dto.actualizadoEn?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() } ?: LocalDateTime.now(),
                            nota = dto.nota,
                        ),
                    )
                }
            }
        }
    }

    /** Autor que este teléfono no conoce (p. ej. una cuenta registrada en otro teléfono). */
    private suspend fun asegurarAutor(dto: ReporteDto) {
        if (academico.existeUsuario(dto.autorId) > 0) return
        val control = dto.autorControl?.takeIf { usuarios.porNumControl(it) == null } ?: dto.autorId
        usuarios.guardar(
            UsuarioEntity(
                id = dto.autorId, numControl = control, nombre = dto.autorNombre ?: control,
                correo = dto.autorCorreo.orEmpty(), rol = Rol.ALUMNO, activo = true, carrera = null,
                passwordHash = "", salt = "", // sin contraseña: no puede iniciar sesión en este teléfono
            ),
        )
    }

    private suspend fun <T> Flow<T>.collectLatestSafe(accion: suspend (T) -> Unit) =
        collectLatest { runCatching { accion(it) } }

    private companion object {
        const val REINTENTO_MS = 30_000L
    }
}

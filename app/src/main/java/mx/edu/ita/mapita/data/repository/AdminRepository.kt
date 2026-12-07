package mx.edu.ita.mapita.data.repository

import mx.edu.ita.mapita.core.ui.Texto
import mx.edu.ita.mapita.core.ui.texto
import androidx.annotation.StringRes
import mx.edu.ita.mapita.R
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.Evento
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.data.local.entity.EdificioEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.toModel
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.util.UUID

/** Indicadores del panel administrativo (Figura A.14). */
data class Indicadores(
    val edificios: Int = 0,
    val salones: Int = 0,
    val docentes: Int = 0,
    val alumnos: Int = 0,
    val porEstado: Map<EstadoReporte, Int> = emptyMap(),
    /** Reportes por mes, del más antiguo al actual (meses sin reportes en 0). */
    val tendencia: List<Pair<YearMonth, Int>> = emptyList(),
) {
    val totalReportes: Int get() = porEstado.values.sum()
    val pendientes: Int get() = porEstado[EstadoReporte.PENDIENTE] ?: 0
    val enAtencion: Int get() = (porEstado[EstadoReporte.EN_REVISION] ?: 0) + (porEstado[EstadoReporte.EN_REPARACION] ?: 0)
    val resueltos: Int get() = porEstado[EstadoReporte.RESUELTO] ?: 0
}

/** Datos del formulario de evento (crear o editar). */
data class EventoEditable(
    val id: String?,
    val titulo: String,
    val categoria: CategoriaEvento,
    val tipo: String,
    val descripcion: String,
    val edificioId: String,
    val lugar: String,
    val inicio: LocalDateTime,
    val fin: LocalDateTime,
    /** Lugar elegido en el mapa del campus (para «Cómo Llegar» con ruta). */
    val elementoId: String? = null,
)

/** Funciones exclusivas del administrador (RF-13, RBAC). */
class AdminRepository(private val db: MapitaDatabase, private val nube: EventCloudSync? = null) {
    private val usuarios = db.usuarioDao()
    private val campus = db.campusDao()
    private val reportes = db.reporteDao()
    private val eventos = db.eventoDao()

    fun indicadores(meses: Int = 6, actual: YearMonth = YearMonth.now()): Flow<Indicadores> = combine(
        campus.contarEdificios(),
        campus.contarSalones(),
        usuarios.contarPorRol(Rol.MAESTRO),
        usuarios.contarPorRol(Rol.ALUMNO),
        combine(reportes.conteoPorEstado(), reportes.conteoPorMes()) { a, b -> a to b },
    ) { edificios, salones, docentes, alumnos, (porEstado, porMes) ->
        val mapaMes = porMes.associate { it.mes to it.total }
        Indicadores(
            edificios = edificios,
            salones = salones,
            docentes = docentes,
            alumnos = alumnos,
            porEstado = porEstado.associate { it.estado to it.total },
            tendencia = (meses - 1 downTo 0).map { atras ->
                val ym = actual.minusMonths(atras.toLong())
                ym to (mapaMes[ym.toString()] ?: 0)
            },
        )
    }

    // ── Usuarios ──
    fun buscarUsuarios(texto: String): Flow<List<Usuario>> =
        usuarios.buscar(texto.trim()).map { l -> l.map { it.toModel() } }

    fun usuario(id: String): Flow<Usuario?> = usuarios.observar(id).map { it?.toModel() }

    /** Desactivar impide iniciar sesión y cierra la sesión abierta (CP-13). */
    suspend fun cambiarActivo(id: String, activo: Boolean) = usuarios.cambiarActivo(id, activo)

    /** Devuelve el mensaje de error (recurso de texto) o null si se guardó. */
    @StringRes
    suspend fun actualizarUsuario(id: String, nombre: String, correo: String, carrera: String?): Int? {
        if (usuarios.contarCorreo(correo.trim(), id) > 0) return R.string.users_err_email_taken
        usuarios.actualizarDatos(id, nombre.trim(), correo.trim().lowercase(), carrera?.trim()?.ifEmpty { null })
        return null
    }

    // ── Eventos ──
    fun eventos(): Flow<List<Evento>> = eventos.todos().map { l -> l.map { it.toModel() } }
    fun evento(id: String): Flow<Evento?> = eventos.observar(id).map { it?.toModel() }

    suspend fun guardarEvento(e: EventoEditable): String {
        val id = e.id ?: ("ev-" + UUID.randomUUID().toString().take(8))
        val entidad = EventoEntity(id, e.titulo.trim(), e.categoria, e.tipo.trim(), e.descripcion.trim(), e.edificioId, e.lugar.trim(), e.inicio, e.fin, null, e.elementoId)
        eventos.guardar(entidad)
        nube?.publicar(entidad)          // Firestore: registrar / modificar
        return id
    }

    suspend fun eliminarEvento(id: String) {
        eventos.eliminar(id)
        nube?.retirar(id)                // Firestore: eliminar
    }

    // ── Edificios ──
    /** null = automático por horario; true/false = abierto/cerrado forzado. */
    suspend fun forzarAbierto(edificioId: String, abierto: Boolean?) = campus.forzarAbierto(edificioId, abierto)

    /** Registra un edificio nuevo; devuelve error si la clave ya existe. */
    suspend fun nuevoEdificio(
        id: String, nombre: String, categoria: CategoriaUbicacion, pisos: Int, apertura: LocalTime?, cierre: LocalTime?,
        existentes: Set<String>,
    ): Texto? {
        val clave = id.trim().uppercase()
        if (clave in existentes) return texto(R.string.map_err_duplicate_key, clave)
        campus.guardarEdificio(EdificioEntity(clave, nombre.trim(), categoria, pisos, apertura, cierre, null, emptyList()))
        return null
    }
}

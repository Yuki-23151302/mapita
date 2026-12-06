package mx.edu.ita.mapita.data.repository

import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.data.remote.firestore.AsistenciaDto
import mx.edu.ita.mapita.data.remote.firestore.ClaseNubeDto
import mx.edu.ita.mapita.data.remote.firestore.SesionListaDto
import kotlinx.coroutines.flow.Flow
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Publicación de datos académicos en la nube (Firestore). La implementación real es
 * `FirestoreAcademico`; sin Firebase (o en pruebas) es null y todo queda en el teléfono.
 * Clases y listas manuales no esperan a la red (Firestore las envía al reconectar); el pase de
 * lista con QR, en cambio, exige conexión para poder llevar la cuenta del cupo.
 */
interface NubeAcademica {
    fun publicarClase(dto: ClaseNubeDto)
    fun publicarAsistencia(dto: AsistenciaDto)
    /** true si la nube confirmó el código (sin conexión no se abre). */
    suspend fun abrirSesionLista(dto: SesionListaDto): Boolean
    /** Invalida el código en la nube (el maestro cerró el QR o generó otro). */
    fun cerrarSesionLista(claseId: String, fecha: LocalDate, codigo: String)
    /** La sesión en tiempo real (para el contador de escaneos del maestro). */
    fun observarSesionLista(claseId: String, fecha: LocalDate, codigo: String): Flow<SesionListaDto?>
    /** Registra la asistencia y descuenta un lugar del cupo en una sola transacción. */
    suspend fun registrarConCodigo(dto: AsistenciaDto): ResultadoRegistro
}

/** Código del pase de lista que muestra el maestro (texto y QR); [cupo] = alumnos que pueden escanearlo. */
data class CodigoLista(val claseId: String, val fecha: LocalDate, val codigo: String, val expira: Instant, val cupo: Int) {
    /** Contenido del QR: `mapita:lista:<claseId>:<aaaa-mm-dd>:<código>`. */
    val contenidoQr: String get() = "$PREFIJO$claseId:$fecha:$codigo"

    companion object {
        const val PREFIJO = "mapita:lista:"
    }
}

/** Resultado de registrar asistencia con el código del maestro. */
enum class ResultadoRegistro { REGISTRADO, YA_REGISTRADO, CODIGO_INVALIDO, CODIGO_VENCIDO, CUPO_LLENO, SIN_CONEXION, OTRA_CLASE, CLASE_NO_ES_HOY }

/** Reglas del pase de lista con código QR (sin Android: se prueban con JUnit). */
object PaseDeListaQr {
    /** Sin 0/O ni 1/I para que se pueda dictar o escribir sin confusiones. */
    private const val ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LONGITUD = 6
    const val VIGENCIA_MIN = 10L
    /** Después de estos minutos desde el inicio de la clase, el registro es «Retardo». */
    const val TOLERANCIA_MIN = 15L

    private val azar = SecureRandom()

    fun nuevoCodigo(): String = (1..LONGITUD).map { ALFABETO[azar.nextInt(ALFABETO.length)] }.joinToString("")

    /** Extrae (claseId, fecha, código) de un QR de mapITA, o null si no es uno. */
    fun leer(contenido: String): Triple<String, LocalDate, String>? {
        if (!contenido.startsWith(CodigoLista.PREFIJO)) return null
        val partes = contenido.removePrefix(CodigoLista.PREFIJO).split(':')
        if (partes.size != 3) return null
        val fecha = runCatching { LocalDate.parse(partes[1]) }.getOrNull() ?: return null
        return Triple(partes[0], fecha, normalizar(partes[2]))
    }

    fun normalizar(codigo: String) = codigo.trim().uppercase().replace(" ", "")

    /** Revisa la sesión del código antes de registrar; null = se puede registrar. */
    fun validarSesion(sesion: SesionListaDto?, ahoraMs: Long): ResultadoRegistro? = when {
        sesion == null -> ResultadoRegistro.CODIGO_INVALIDO
        ahoraMs >= sesion.expiraMs -> ResultadoRegistro.CODIGO_VENCIDO
        sesion.usados >= sesion.cupo -> ResultadoRegistro.CUPO_LLENO
        else -> null
    }

    fun estadoPorHora(inicioClase: LocalTime, ahora: LocalTime): EstadoAsistencia =
        if (ahora.isAfter(inicioClase.plusMinutes(TOLERANCIA_MIN))) EstadoAsistencia.RETARDO else EstadoAsistencia.PRESENTE
}

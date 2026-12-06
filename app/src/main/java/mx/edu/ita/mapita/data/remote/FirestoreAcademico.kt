package mx.edu.ita.mapita.data.remote

import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import mx.edu.ita.mapita.data.remote.firestore.AsistenciaDto
import mx.edu.ita.mapita.data.remote.firestore.ClaseNubeDto
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection
import mx.edu.ita.mapita.data.remote.firestore.FirestoreJson
import mx.edu.ita.mapita.data.remote.firestore.FirestoreRemoto
import mx.edu.ita.mapita.data.remote.firestore.SesionListaDto
import mx.edu.ita.mapita.data.repository.NubeAcademica
import mx.edu.ita.mapita.data.repository.PaseDeListaQr
import mx.edu.ita.mapita.data.repository.ResultadoRegistro
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

/** [NubeAcademica] sobre Cloud Firestore: `clases`, `asistencias` y `sesiones_lista`. */
class FirestoreAcademico(private val scope: CoroutineScope) : NubeAcademica {
    override fun publicarClase(dto: ClaseNubeDto) {
        scope.launch { FirestoreRemoto.clases.guardar(dto.claseId, dto) }
    }

    override fun publicarAsistencia(dto: AsistenciaDto) {
        scope.launch { FirestoreRemoto.asistencias.guardar(AsistenciaDto.id(dto.claseId, dto.fecha, dto.alumnoId), dto) }
    }

    override suspend fun abrirSesionLista(dto: SesionListaDto): Boolean =
        FirestoreRemoto.sesionesLista.guardar(SesionListaDto.id(dto.claseId, dto.fecha, dto.codigo), dto) == FirestoreCollection.Resultado.CONFIRMADO

    override fun cerrarSesionLista(claseId: String, fecha: LocalDate, codigo: String) {
        scope.launch {
            FirestoreRemoto.sesionesLista.actualizar(SesionListaDto.id(claseId, fecha.toString(), codigo), mapOf("expiraMs" to System.currentTimeMillis()))
        }
    }

    override fun observarSesionLista(claseId: String, fecha: LocalDate, codigo: String): Flow<SesionListaDto?> {
        val id = SesionListaDto.id(claseId, fecha.toString(), codigo)
        return FirestoreRemoto.sesionesLista.observar { it.whereEqualTo(FieldPath.documentId(), id) }
            .map { snap -> snap.documentos.firstOrNull()?.second }
    }

    /**
     * Transacción: lee la sesión del código, revisa vigencia y cupo, crea la asistencia y suma 1 a
     * `usados`. Si dos alumnos escanean a la vez, Firestore repite la transacción y el cupo se
     * respeta. Sin conexión la transacción no se puede hacer (no hay registro «en cola»).
     */
    override suspend fun registrarConCodigo(dto: AsistenciaDto): ResultadoRegistro = runCatching {
        FirebaseSesion.asegurar()
        val fs = FirebaseFirestore.getInstance()
        val asistenciaId = AsistenciaDto.id(dto.claseId, dto.fecha, dto.alumnoId)
        val sesionRef = fs.collection(FirestoreRemoto.sesionesLista.nombre).document(SesionListaDto.id(dto.claseId, dto.fecha, dto.codigo.orEmpty()))
        val asistenciaRef = fs.collection(FirestoreRemoto.asistencias.nombre).document(asistenciaId)
        withTimeoutOrNull(ESPERA) {
            fs.runTransaction { tx ->
                val sesion = tx.get(sesionRef).data?.let { FirestoreJson.desdeMapa(SesionListaDto.serializer(), it) }
                PaseDeListaQr.validarSesion(sesion, System.currentTimeMillis())?.let { return@runTransaction it }
                if (tx.get(asistenciaRef).exists()) return@runTransaction ResultadoRegistro.YA_REGISTRADO
                tx.set(asistenciaRef, FirestoreJson.aMapa(AsistenciaDto.serializer(), dto))
                tx.update(sesionRef, mapOf("usados" to sesion!!.usados + 1, "ultimo" to asistenciaId))
                ResultadoRegistro.REGISTRADO
            }.await()
        } ?: ResultadoRegistro.SIN_CONEXION
    }.getOrElse { e ->
        val codigo = (e as? FirebaseFirestoreException)?.code
        when (codigo) {
            // Las reglas rechazan un código que no existe, vencido o con el cupo lleno.
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> ResultadoRegistro.CODIGO_INVALIDO
            else -> ResultadoRegistro.SIN_CONEXION
        }
    }

    private companion object {
        val ESPERA = 10.seconds
    }
}

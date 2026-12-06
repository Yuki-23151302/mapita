package mx.edu.ita.mapita.data.remote.firestore

import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import mx.edu.ita.mapita.data.remote.FirebaseSesion
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Resultado de una escucha en tiempo real: documentos (id → objeto) y si vienen de la caché del teléfono. */
data class Instantanea<T>(val documentos: List<Pair<String, T>>, val desdeCache: Boolean)

/**
 * Operaciones CRUD de una colección de Cloud Firestore con documentos tipados
 * (serializados a JSON con [FirestoreJson]).
 *
 * - **Registrar / modificar**: [guardar] (documento completo) y [actualizar] (campos).
 * - **Consultar**: [obtener] (uno), [listar] (todos) y [observar] (tiempo real).
 * - **Eliminar**: [eliminar].
 *
 * Firestore guarda las escrituras en el teléfono y las envía al recuperar la red, así
 * que sin conexión las escrituras no fallan: se confirman localmente ([Resultado.EN_COLA]).
 * Antes de cada operación se garantiza una sesión de Firebase Auth ([FirebaseSesion]) para que
 * las reglas (docs/firebase/firestore.rules) sepan quién lee o escribe.
 */
class FirestoreCollection<T>(
    val nombre: String,
    private val serializer: KSerializer<T>,
    private val espera: Duration = 10.seconds,
) {
    /** Resultado de una escritura. */
    enum class Resultado { CONFIRMADO, EN_COLA, ERROR }

    /** false si la app se compiló sin google-services.json. */
    private val disponible: Boolean get() = runCatching { FirebaseApp.getInstance() }.isSuccess

    private suspend fun coleccion(): CollectionReference {
        FirebaseSesion.asegurar()
        return FirebaseFirestore.getInstance().collection(nombre)
    }

    /** uid de Firebase Auth de quien usa la app (id de documentos propios, p. ej. `valoraciones/{uid}`). */
    suspend fun uid(): String? = if (!disponible) null else runCatching { FirebaseSesion.asegurar(); FirebaseSesion.uid }.getOrNull()

    suspend fun guardar(id: String, valor: T): Resultado = escribir {
        coleccion().document(id).set(FirestoreJson.aMapa(serializer, valor))
    }

    suspend fun actualizar(id: String, campos: Map<String, Any?>): Resultado = escribir {
        coleccion().document(id).update(campos)
    }

    suspend fun eliminar(id: String): Resultado = escribir { coleccion().document(id).delete() }

    /** null = no existe o no se pudo consultar. */
    suspend fun obtener(id: String): T? = if (!disponible) null else runCatching {
        withTimeoutOrNull(espera) {
            coleccion().document(id).get().await().data?.let { FirestoreJson.desdeMapa(serializer, it) }
        }
    }.getOrNull()

    /** null = no se pudo consultar (sin red, reglas); lista vacía = la colección no tiene documentos. */
    suspend fun listar(): List<T>? = if (!disponible) null else runCatching {
        withTimeoutOrNull(espera) {
            coleccion().get().await().documents.mapNotNull { d ->
                d.data?.let { runCatching { FirestoreJson.desdeMapa(serializer, it) }.getOrNull() }
            }
        }
    }.getOrNull()

    /**
     * Escucha en tiempo real (snapshot listener). Cada cambio en la nube —de este u otro
     * teléfono— emite la lista completa que cumple [consulta]. Se deja de escuchar al cancelar el Flow.
     * Si las reglas rechazan la consulta, el Flow termina sin error (la app sigue con sus datos locales).
     */
    fun observar(consulta: (CollectionReference) -> Query = { it }): Flow<Instantanea<T>> =
        if (!disponible) emptyFlow() else callbackFlow {
            val registro = consulta(coleccion()).addSnapshotListener(MetadataChanges.EXCLUDE) { snap, error ->
                if (error != null || snap == null) {
                    close()
                    return@addSnapshotListener
                }
                val docs = snap.documents.mapNotNull { d ->
                    d.data?.let { m -> runCatching { d.id to FirestoreJson.desdeMapa(serializer, m) }.getOrNull() }
                }
                trySend(Instantanea(docs, snap.metadata.isFromCache))
            }
            awaitClose { registro.remove() }
        }

    private suspend fun escribir(op: suspend () -> com.google.android.gms.tasks.Task<Void>): Resultado = runCatching {
        if (!disponible) return Resultado.ERROR
        val tarea = op()
        if (withTimeoutOrNull(espera) { tarea.await(); true } == null) Resultado.EN_COLA else Resultado.CONFIRMADO
    }.getOrDefault(Resultado.ERROR)
}

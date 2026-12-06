package mx.edu.ita.mapita.data.remote.firestore

import com.google.firebase.Timestamp
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant

/**
 * Puente JSON ↔ Cloud Firestore.
 *
 * Los documentos se describen con clases `@Serializable` (kotlinx.serialization):
 * el objeto se codifica a JSON y el árbol JSON se convierte al mapa que espera el SDK
 * de Firestore; al leer se hace el camino inverso (mapa del documento → JSON → objeto).
 * Así el formato de cada colección queda documentado en un solo lugar y se puede
 * probar sin Firebase ([aJson] / [desdeJson]).
 */
object FirestoreJson {

    val json = Json {
        ignoreUnknownKeys = true   // campos nuevos en la nube no rompen versiones viejas
        encodeDefaults = true
        explicitNulls = false
    }

    // ── Objeto ↔ texto JSON ──
    fun <T> aJson(serializer: KSerializer<T>, valor: T): String = json.encodeToString(serializer, valor)
    fun <T> desdeJson(serializer: KSerializer<T>, texto: String): T = json.decodeFromString(serializer, texto)

    // ── Objeto ↔ mapa de Firestore ──
    fun <T> aMapa(serializer: KSerializer<T>, valor: T): Map<String, Any?> =
        (json.encodeToJsonElement(serializer, valor) as JsonObject).mapValues { (_, v) -> v.aValor() }

    fun <T> desdeMapa(serializer: KSerializer<T>, mapa: Map<String, Any?>): T =
        json.decodeFromJsonElement(serializer, mapa.aJsonElement())

    private fun JsonElement.aValor(): Any? = when (this) {
        JsonNull -> null
        is JsonObject -> mapValues { (_, v) -> v.aValor() }
        is JsonArray -> map { it.aValor() }
        is JsonPrimitive -> when {
            isString -> content
            booleanOrNull != null -> booleanOrNull
            longOrNull != null -> longOrNull
            else -> doubleOrNull
        }
    }

    /** Valores que entrega el SDK (Long, Double, Timestamp, listas, mapas…) a JSON. */
    private fun Any?.aJsonElement(): JsonElement = when (this) {
        null -> JsonNull
        is String -> JsonPrimitive(this)
        is Boolean -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        is Timestamp -> JsonPrimitive(Instant.ofEpochSecond(seconds, nanoseconds.toLong()).toString())
        is Map<*, *> -> JsonObject(entries.associate { (k, v) -> k.toString() to v.aJsonElement() })
        is Iterable<*> -> JsonArray(map { it.aJsonElement() })
        else -> JsonPrimitive(toString())
    }
}

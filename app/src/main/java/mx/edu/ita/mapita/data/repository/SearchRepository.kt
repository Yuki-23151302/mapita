package mx.edu.ita.mapita.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import mx.edu.ita.mapita.core.map.LugarMapa
import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Salon
import java.text.Normalizer

private val Context.searchStore: DataStore<Preferences> by preferencesDataStore(name = "busquedas")

/** LUGAR: salón, laboratorio, oficina, baño, acceso, cafetería, servicio, carrera o edificio tomado del mapa del campus. */
enum class TipoResultado { EDIFICIO, SALON, CLASE, LUGAR }

/** Sugerencia del buscador («Buscar clase, salón o edificio»). */
data class ResultadoBusqueda(
    val tipo: TipoResultado,
    val id: String,
    val edificioId: String,
    val salonId: String?,
    val titulo: String,
    val subtitulo: String,
    val categoria: CategoriaUbicacion?,
    /** Pisos del edificio o piso del salón; la UI lo convierte en texto según el idioma. */
    val numero: Int? = null,
)

/**
 * Búsqueda tolerante (RF-04): ignora acentos, mayúsculas, guiones y espacios,
 * de modo que «l2», «L-2» y «edificio l 2» encuentran el mismo edificio.
 */
object MotorBusqueda {
    fun normalizar(t: String): String =
        Normalizer.normalize(t.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9]"), "")

    private fun coincide(consulta: String, vararg campos: String?): Boolean =
        consulta.isEmpty() || campos.any { it != null && normalizar(it).contains(consulta) }

    fun buscar(
        texto: String,
        categoria: CategoriaUbicacion?,
        edificios: List<Edificio>,
        salones: List<Salon>,
        clases: List<Clase>,
        lugares: List<LugarMapa> = emptyList(),
        limite: Int = 30,
    ): List<ResultadoBusqueda> {
        val q = normalizar(texto)
        if (q.isEmpty() && categoria == null) return emptyList()
        val porId = edificios.associateBy { it.id }
        val resultados = buildList {
            // Clases primero: es lo que más busca el alumno.
            if (categoria == null) {
                clases.distinctBy { it.materia to it.salon.id }
                    .filter { coincide(q, it.materia, it.grupo) }
                    .forEach { add(ResultadoBusqueda(TipoResultado.CLASE, it.id, it.salon.edificioId, it.salon.id, it.materia, "${it.edificioNombre} · ${it.salon.nombre}", null)) }
            }
            edificios.filter { (categoria == null || it.categoria == categoria) && coincide(q, it.id, it.nombre, *it.alias.toTypedArray()) }
                .sortedWith(compareBy({ !normalizar(it.id).startsWith(q) }, { it.nombre.length }, { it.nombre }))
                .forEach { add(ResultadoBusqueda(TipoResultado.EDIFICIO, it.id, it.id, null, it.nombre, "", it.categoria, it.pisos)) }
            salones.filter { s ->
                val e = porId[s.edificioId]
                (categoria == null || e?.categoria == categoria) && q.isNotEmpty() && coincide(q, s.nombre, s.id)
            }.forEach { s ->
                val e = porId[s.edificioId]
                add(ResultadoBusqueda(TipoResultado.SALON, s.id, s.edificioId, s.id, s.nombre, e?.nombre ?: s.edificioId, e?.categoria, s.piso))
            }
            // Lugares del mapa: con categoría elegida se listan todos los de esa categoría; con
            // texto, los que coinciden (también por el nombre de la categoría: «baños», «acceso»).
            lugares.filter { l ->
                (categoria == null || l.categoria == categoria) && (categoria != null || q.isNotEmpty()) &&
                    coincide(q, l.nombre, l.edificioNombre, l.id, l.categoria?.clave, *l.claves.toTypedArray())
            }.distinctBy { if (categoria == null) it.id else it.id + it.categoria }.forEach { l ->
                add(ResultadoBusqueda(TipoResultado.LUGAR, l.id, l.edificioId.orEmpty(), null, l.nombre, l.edificioNombre.orEmpty(), l.categoria, l.piso))
            }
        }
        // Con una categoría elegida se muestran todos sus lugares (los baños del campus son más de 30).
        return resultados.take(if (categoria != null) maxOf(limite, 100) else limite)
    }
}

/** Búsquedas recientes (máximo 6), guardadas en el teléfono. */
class SearchRepository(private val context: Context) {
    val recientes: Flow<List<ResultadoBusqueda>> = context.searchStore.data.map { p ->
        p[RECIENTES].orEmpty().split(SEP_FILA).filter { it.isNotBlank() }.mapNotNull(::decodificar)
    }

    suspend fun recordar(r: ResultadoBusqueda) = context.searchStore.edit { p ->
        val actuales = p[RECIENTES].orEmpty().split(SEP_FILA).filter { it.isNotBlank() }
        val nueva = codificar(r)
        p[RECIENTES] = (listOf(nueva) + actuales.filter { decodificar(it)?.id != r.id }).take(MAX).joinToString(SEP_FILA)
    }

    suspend fun borrar() = context.searchStore.edit { it.remove(RECIENTES) }

    private fun codificar(r: ResultadoBusqueda) =
        listOf(r.tipo.name, r.id, r.edificioId, r.salonId.orEmpty(), r.titulo, r.subtitulo, r.categoria?.name.orEmpty(), r.numero?.toString().orEmpty()).joinToString(SEP_CAMPO)

    private fun decodificar(s: String): ResultadoBusqueda? = runCatching {
        val c = s.split(SEP_CAMPO)
        ResultadoBusqueda(
            TipoResultado.valueOf(c[0]), c[1], c[2], c[3].ifEmpty { null }, c[4], c[5],
            c[6].ifEmpty { null }?.let { CategoriaUbicacion.valueOf(it) },
            c.getOrNull(7)?.toIntOrNull(),
        )
    }.getOrNull()

    private companion object {
        val RECIENTES = stringPreferencesKey("recientes")
        const val SEP_FILA = "\u001E"
        const val SEP_CAMPO = "\u001F"
        const val MAX = 6
    }
}

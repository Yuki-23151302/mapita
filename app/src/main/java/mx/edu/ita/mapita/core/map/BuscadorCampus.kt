package mx.edu.ita.mapita.core.map

import java.text.Normalizer

/** Resultado de buscar en el mapa: un espacio interior (con su piso) o un edificio completo. */
data class ResultadoBusquedaMapa(
    val id: String,
    val titulo: String,
    val edificioId: String,
    val edificioNombre: String,
    val piso: Int,
    val espacioId: String?,
)

/**
 * Busca salones por id (`salon_A6_134`), nombre («Aula 34», «CCA»), número de aula («34») o clave
 * corta tipo «A6-134» / «B-106». Ignora acentos, mayúsculas, espacios y guiones.
 */
class BuscadorCampus(private val datos: CampusMapaDatos) {
    private data class Entrada(val resultado: ResultadoBusquedaMapa, val llaves: List<String>)

    private val indice: List<Entrada> = buildList {
        val buscables = setOf("salon", "laboratorio", "oficina", "bano")
        datos.espacios.filter { it.tipo in buscables }.forEach { e ->
            val ed = datos.edificios[e.edificio] ?: return@forEach
            val sufijo = e.id.substringAfterLast('_')
            val llaves = buildList {
                add(e.id); add(e.titulo); add(e.nombre.substringBefore('\n'))
                ed.clave?.let { add("$it-$sufijo"); add("$it $sufijo") }
                e.numeroAula?.let { add("aula $it"); add(it.toString()) }
            }.map(::normalizar)
            add(Entrada(ResultadoBusquedaMapa(e.id, e.titulo, ed.id, ed.nombre.replace('\n', ' '), e.piso, e.id), llaves))
        }
        datos.edificios.values.forEach { ed ->
            val llaves = listOfNotNull(ed.id, ed.nombre, ed.clave, ed.clave?.let { "edificio $it" }).map(::normalizar)
            add(Entrada(ResultadoBusquedaMapa(ed.id, ed.nombre.replace('\n', ' '), ed.id, ed.nombre.replace('\n', ' '), 1, null), llaves))
        }
    }

    fun buscar(consulta: String, maximo: Int = 8): List<ResultadoBusquedaMapa> {
        val q = normalizar(consulta)
        if (q.isEmpty()) return emptyList()
        return indice.mapNotNull { e ->
            val puntaje = e.llaves.minOfOrNull { k ->
                when {
                    k == q -> 0
                    k.startsWith(q) -> 1
                    q.length >= 2 && k.contains(q) -> 2
                    else -> 9
                }
            } ?: 9
            if (puntaje < 9) puntaje to e.resultado else null
        }.sortedWith(compareBy({ it.first }, { it.second.espacioId == null }, { it.second.titulo.length }, { it.second.titulo }))
            .map { it.second }.distinctBy { it.id }.take(maximo)
    }

    /**
     * Traduce un destino del catálogo de la app (edificio «A-10», salón «Centro de cómputo B (CCB)»)
     * al mapa: el edificio por su clave sin guiones y el salón por nombre o por el código entre
     * paréntesis. El catálogo asigna algunos salones a un edificio provisional (los centros de
     * cómputo están en L-1 en el catálogo y en L10 en el mapa): si el salón no está en ese edificio
     * pero en el campus hay exactamente uno con ese nombre o código, se usa ese. Si no hay salón
     * dibujado, regresa solo el edificio (piso 1).
     */
    fun resolver(edificioCatalogo: String, salonNombre: String?): ResultadoBusquedaMapa? {
        val clave = normalizar(edificioCatalogo)
        val ed = datos.edificios.values.firstOrNull { normalizar(it.clave ?: "") == clave || normalizar(it.id.removePrefix("edificio_")) == clave }
        val edificio = ed?.let { e -> indice.first { it.resultado.id == e.id }.resultado }
        if (salonNombre.isNullOrBlank()) return edificio
        val codigo = Regex("""\(([^)]+)\)""").find(salonNombre)?.groupValues?.get(1)
        val consultas = listOfNotNull(codigo, salonNombre, salonNombre.substringBefore('(').trim()).map(::normalizar).filter { it.isNotEmpty() }
        fun salones(n: String) = indice.filter { e -> e.resultado.espacioId != null && n in e.llaves }.map { it.resultado }
        val enEdificio = consultas.firstNotNullOfOrNull { n -> salones(n).firstOrNull { it.edificioId == ed?.id } }
        val enCampus = consultas.firstNotNullOfOrNull { n -> salones(n).singleOrNull() }
        return enEdificio ?: enCampus ?: edificio
    }

    companion object {
        fun normalizar(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().filter { it.isLetterOrDigit() }
    }
}

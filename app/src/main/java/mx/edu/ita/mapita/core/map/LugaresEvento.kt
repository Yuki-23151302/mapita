package mx.edu.ita.mapita.core.map

/**
 * Lugar del mapa que el administrador puede elegir para un evento.
 *
 * @param elementoId id del elemento en el GeoJSON (`salon_L10_102`, `cancha_D4_01`…), para la ruta.
 * @param lugar texto que se guarda en el evento («Edificio L10 · CCB Aula B»).
 * @param edificioCatalogo edificio del catálogo de la app (`L-10`) al que se liga el evento.
 */
data class OpcionLugarEvento(
    val elementoId: String,
    val titulo: String,
    val detalle: String,
    val lugar: String,
    val edificioCatalogo: String,
)

/**
 * Lista de lugares del mapa donde puede haber un evento: edificios, salones, laboratorios,
 * oficinas, canchas, estacionamientos y áreas exteriores. Cada uno se liga a un edificio del
 * catálogo por su clave (`A10` → `A-10`, `D4` → `D-4`); los que no tienen equivalente (bancas,
 * edificio S, alberca…) se ligan a la Explanada Principal, y la ruta usa el lugar exacto.
 */
object LugaresEvento {
    private val TIPOS = setOf("edificio", "salon", "laboratorio", "oficina", "cancha", "estacionamiento", "poi", "area_descanso", "anexo")
    private val ETIQUETA = mapOf(
        "edificio" to "Edificio", "salon" to "Salón", "laboratorio" to "Laboratorio", "oficina" to "Oficina",
        "cancha" to "Cancha", "estacionamiento" to "Estacionamiento", "poi" to "Área exterior",
        "area_descanso" to "Área de descanso", "anexo" to "Anexo",
    )
    const val EDIFICIO_GENERAL = "EXP"

    fun opciones(datos: CampusMapaDatos, catalogo: Collection<String>): List<OpcionLugarEvento> {
        if (catalogo.isEmpty()) return emptyList()
        val porClave = catalogo.associateBy(::clave)
        val general = EDIFICIO_GENERAL.takeIf { it in catalogo } ?: catalogo.first()
        return datos.elementos.values.filter { it.tipo in TIPOS }.map { e ->
            val edificioMapa = datos.edificioDe(e.id)?.let(datos.elementos::get)
            val claveMapa = (edificioMapa ?: e).clave
            val catalogoId = claveMapa?.let { porClave[clave(it)] } ?: general
            val dentro = edificioMapa?.takeIf { it.id != e.id }
            val tipo = ETIQUETA[e.tipo] ?: e.tipo
            val detalle = when {
                dentro != null -> listOfNotNull(dentro.titulo, e.piso?.let { "Piso $it" }).joinToString(" · ")
                e.tipo == "edificio" -> listOfNotNull(tipo, e.uso?.takeIf { it.isNotBlank() }).joinToString(" · ")
                else -> tipo
            }
            val lugar = if (dentro != null) "${dentro.titulo} · ${e.titulo}" else e.titulo
            OpcionLugarEvento(e.id, e.titulo, detalle, lugar, catalogoId)
        }.sortedWith(compareBy({ it.detalle.substringBefore(" · ") }, { it.titulo.length }, { it.titulo }))
    }

    /** Filtra por título, detalle o id, sin acentos ni mayúsculas. */
    fun filtrar(opciones: List<OpcionLugarEvento>, consulta: String): List<OpcionLugarEvento> {
        val q = LugaresMapa.normalizar(consulta)
        if (q.isEmpty()) return opciones
        val palabras = q.split(' ')
        return opciones.filter { o ->
            val texto = LugaresMapa.normalizar("${o.titulo} ${o.detalle} ${o.elementoId.replace('_', ' ')}")
            palabras.all { it in texto }
        }
    }

    private fun clave(s: String) = s.uppercase().filter { it.isLetterOrDigit() }
}

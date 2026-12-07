package mx.edu.ita.mapita.core.map

import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import java.text.Normalizer

/**
 * Lugar del mapa que el buscador muestra en las categorías que el catálogo de edificios no cubre
 * (baños, cafeterías, carreras, accesos y servicios).
 *
 * @param categoria chip donde aparece; null = solo se encuentra escribiendo (edificios del mapa
 *   que no están en el catálogo).
 * @param edificioId edificio del mapa al que pertenece (`edificio_L10`), o null si está fuera.
 * @param piso piso del mapa (1 = planta baja), o null para edificios, puertas y áreas.
 * @param claves otras formas de encontrarlo: clave corta («A6-134»), «aula 34»…
 */
data class LugarMapa(
    val id: String,
    val nombre: String,
    val categoria: CategoriaUbicacion?,
    val edificioId: String?,
    val edificioNombre: String?,
    val piso: Int?,
    val claves: List<String> = emptyList(),
)

/**
 * Clasifica los elementos del GeoJSON por categoría usando su `tipo`, su `id` y su texto
 * (nombre, uso y categoría): un `bano_…` o un `tipo: bano` va a Baños, una `puerta` del plantel a
 * Accesos, etc. Un elemento puede caer en más de una categoría (la cafetería del ala sur de
 * Ing. Industrial está en Cafeterías y en Carreras).
 */
object LugaresMapa {
    /** Categorías que salen del mapa (las demás ya vienen del catálogo de edificios). */
    val CATEGORIAS = setOf(
        CategoriaUbicacion.BANOS, CategoriaUbicacion.CAFETERIA, CategoriaUbicacion.CARRERAS,
        CategoriaUbicacion.ACCESO, CategoriaUbicacion.SERVICIOS,
    )

    private val CAFETERIA = listOf("cafeteri", "comedor", "snack", "cafe ")
    private val SANITARIO = listOf("sanitario", "bano", "wc")
    /** Departamentos y coordinaciones académicas (una carrera o área de carreras). */
    private val CARRERA = listOf("coordinaciones de carrera", "coordinacion de carrera", "posgrado")
    private val DEPTO = listOf("depto", "departamento", "jefatura de departamento")
    private val AREA_ACADEMICA = listOf(
        "ing", "sistemas", "computacion", "ciencias basicas", "economico", "administrativo", "quimica",
        "industrial", "mecanica", "electrica", "electronica",
    )
    private val NO_CARRERA = listOf("recursos humanos", "mantenimiento", "extraescolares", "inventarios")
    private val SERVICIO = listOf(
        "biblioteca", "servicios escolares", "servicio social", "recursos humanos", "facturacion", "caja",
        "vigilancia", "audiovisual", "extraescolares", "consejo estudiantil", "desarrollo academico",
        "idiomas", "medic", "enfermer", "psicolog", "vinculacion", "planeacion", "centro de computo",
        "sistema abierto", "educacion a distancia",
    )
    /** Infraestructura que no es un servicio para el alumno. */
    private val INFRAESTRUCTURA = listOf("deposito de agua", "subestacion", "escaleras y elevador")

    fun lugares(datos: CampusMapaDatos): List<LugarMapa> {
        val banosPorEdificio = datos.espacios.filter { it.tipo == "bano" }.groupBy { it.edificio }
        return datos.elementos.values.flatMap { e -> clasificar(e, datos, banosPorEdificio.keys) }
            .sortedWith(compareBy({ it.categoria?.ordinal }, { it.edificioNombre ?: it.nombre }, { it.piso ?: 0 }, { it.nombre }))
    }

    /**
     * Lo que encuentra la barra del mapa 3D, para que la barra principal también lo encuentre:
     * salones (chip Aulas), laboratorios (Laboratorios) y oficinas (Oficinas) dibujados, con su clave
     * corta y número de aula, y los edificios del mapa que no están en el catálogo (S, VIN, X…),
     * que solo salen escribiendo. Los baños ya vienen en [lugares].
     *
     * @param catalogo ids de los edificios del catálogo de la app («A-6», «L-10»…).
     */
    fun espaciosBuscables(datos: CampusMapaDatos, catalogo: Collection<String>): List<LugarMapa> {
        val categoria = mapOf(
            "salon" to CategoriaUbicacion.AULAS, "laboratorio" to CategoriaUbicacion.LABORATORIOS, "oficina" to CategoriaUbicacion.OFICINAS,
        )
        val espacios = datos.espacios.mapNotNull { e ->
            val c = categoria[e.tipo] ?: return@mapNotNull null
            val ed = datos.edificios[e.edificio]
            val sufijo = e.id.substringAfterLast('_')
            val claves = listOfNotNull(ed?.clave?.let { "$it-$sufijo" }, e.numeroAula?.let { "aula $it" }, e.nombre.substringBefore('\n'))
            LugarMapa(e.id, e.titulo, c, e.edificio, ed?.nombre?.replace('\n', ' '), e.piso, claves)
        }.sortedWith(compareBy({ it.categoria?.ordinal }, { it.edificioNombre }, { it.piso }, { it.nombre.length }, { it.nombre }))
        val enCatalogo = catalogo.map(::clave).toSet()
        val edificios = datos.edificios.values.filter { ed -> ed.clave == null || clave(ed.clave) !in enCatalogo }.map { ed ->
            LugarMapa(ed.id, ed.nombre.replace('\n', ' '), null, ed.id, null, null, listOfNotNull(ed.clave, ed.clave?.let { "edificio $it" }))
        }
        return espacios + edificios
    }

    private fun clave(s: String) = s.uppercase().filter { it.isLetterOrDigit() }

    private fun clasificar(e: ElementoMapa, datos: CampusMapaDatos, conBanos: Set<String>): List<LugarMapa> {
        val tipo = e.tipo
        if (tipo in setOf("ruta", "puerta_interior", "limite", "zona_camino", "area_verde", "muro", "pasillo", "escalera")) return emptyList()
        val texto = normalizar(listOfNotNull(e.id.replace('_', ' '), e.nombre, e.uso).joinToString(" "))
        val idNorm = normalizar(e.id)
        // Las puertas del plantel no son de ningún edificio (aunque el más cercano sea D1 o L9).
        val edificioId = datos.edificioDe(e.id)?.takeIf { it != e.id && tipo != "puerta" }
        val piso = e.piso?.takeIf { tipo in TIPOS_CON_PISO }
        // Un edificio se muestra por lo que hay en él («Biblioteca») y debajo su nombre («Edificio H»).
        val usoEdificio = e.uso?.takeIf { tipo == "edificio" && it.isNotBlank() && normalizar(it) != normalizar(e.titulo) }
        val nombre = usoEdificio ?: e.titulo
        val edificioNombre = if (usoEdificio != null) e.titulo else edificioId?.let { datos.edificios[it]?.nombre?.replace('\n', ' ') }
        fun lugar(c: CategoriaUbicacion, titulo: String = nombre) = LugarMapa(e.id, titulo, c, edificioId, edificioNombre, piso)

        return buildList {
            // Baños: `tipo: bano` o un id que empieza con «bano»/«baño»; y edificios cuyo uso dice
            // «servicio sanitario» pero no tienen el baño dibujado.
            if (tipo == "bano" || idNorm.startsWith("bano")) add(lugar(CategoriaUbicacion.BANOS))
            else if (tipo == "edificio" && e.id !in conBanos && SANITARIO.any { it in normalizar(e.uso.orEmpty()) }) {
                add(LugarMapa(e.id, "Servicio sanitario", CategoriaUbicacion.BANOS, null, e.titulo, null))
            }
            // Accesos al plantel: las puertas exteriores «Puerta …».
            if (tipo == "puerta" && e.nombre?.trim()?.startsWith("Puerta") == true) add(lugar(CategoriaUbicacion.ACCESO))
            if (tipo == "bano" || tipo == "puerta") return@buildList

            if (CAFETERIA.any { it in "$texto " }) add(lugar(CategoriaUbicacion.CAFETERIA))
            val esCarrera = NO_CARRERA.none { it in texto } && (
                CARRERA.any { it in texto } ||
                    (DEPTO.any { it in texto } && AREA_ACADEMICA.any { it in texto }) ||
                    (tipo == "edificio" && normalizar(nombre).startsWith("ingenieria"))
                )
            if (esCarrera && tipo in setOf("edificio", "oficina")) add(lugar(CategoriaUbicacion.CARRERAS))
            if (SERVICIO.any { it in texto } && INFRAESTRUCTURA.none { it in texto } && tipo in setOf("edificio", "oficina", "poi")) {
                add(lugar(CategoriaUbicacion.SERVICIOS))
            }
        }
    }

    private val TIPOS_CON_PISO = setOf("salon", "laboratorio", "oficina", "bano")

    /** Minúsculas, sin acentos y con espacios simples (para buscar palabras dentro del texto). */
    fun normalizar(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ").trim()
}

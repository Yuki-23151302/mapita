package mx.edu.ita.mapita.core.ui

/**
 * Partes del nombre para saludos y avatares, sin el grado académico
 * («M.C. Fernando Robles Casillas» → «Fernando», «FR»).
 */
object Nombres {
    private val grados = setOf("mc", "lic", "dr", "dra", "doc", "ing", "mtro", "mtra", "arq", "prof", "profa")

    private fun palabras(nombre: String) = nombre.trim().split(' ')
        .filter { it.isNotEmpty() }
        .dropWhile { it.endsWith('.') || it.lowercase().replace(".", "") in grados }

    /** Primer nombre de pila; si solo hay grado, el nombre completo. */
    fun corto(nombre: String): String = palabras(nombre).firstOrNull() ?: nombre.trim()

    /** Iniciales del nombre y del primer apellido (o del segundo nombre). */
    fun iniciales(nombre: String): String =
        palabras(nombre).take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { nombre.trim().take(1).uppercase() }
}

package mx.edu.ita.mapita.data.seed

import mx.edu.ita.mapita.core.model.CategoriaUbicacion
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.AULAS
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.DEPORTES
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.ESTACIONAMIENTO
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.EXPLANADA
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.LABORATORIOS
import mx.edu.ita.mapita.core.model.CategoriaUbicacion.OFICINAS
import mx.edu.ita.mapita.data.local.entity.EdificioEntity
import mx.edu.ita.mapita.data.local.entity.SalonEntity
import java.time.LocalTime

/**
 * Catálogo de edificios tomado del plano oficial «Mapa del ITA»
 * (design-assets/mapa/plano_campus.png). Las coordenadas y huellas vendrán del
 * GeoJSON que el equipo dibuja en geojson.io; aquí solo hay datos descriptivos.
 *
 * Los edificios con letra (rosa en el plano) quedan como OFICINAS de forma
 * provisional hasta que el equipo confirme su uso real.
 */
internal object SeedCampus {

    private val h7a21 = LocalTime.of(7, 0) to LocalTime.of(21, 0)
    private val h8a16 = LocalTime.of(8, 0) to LocalTime.of(16, 0)
    private val h7a20 = LocalTime.of(7, 0) to LocalTime.of(20, 0)

    private fun edificio(
        id: String,
        categoria: CategoriaUbicacion,
        pisos: Int = 1,
        horario: Pair<LocalTime, LocalTime>? = h7a21,
        nombre: String = "Edificio $id",
        alias: List<String> = emptyList(),
    ) = EdificioEntity(id, nombre, categoria, pisos, horario?.first, horario?.second, null, alias)

    val edificios: List<EdificioEntity> = buildList {
        (1..10).forEach { add(edificio("A-$it", AULAS, pisos = 2)) }
        add(edificio("UA-1", AULAS, pisos = 2, nombre = "Unidad Académica UA-1"))
        add(edificio("UA-2", AULAS, pisos = 2, nombre = "Unidad Académica UA-2"))
        (1..11).forEach { add(edificio("L-$it", LABORATORIOS, pisos = 2)) }
        add(edificio("LM", LABORATORIOS, pisos = 2, nombre = "Edificio LM", alias = listOf("Laboratorio de Mecatrónica")))
        listOf("B", "C", "F", "G", "H", "I", "J", "K", "M", "N", "O", "P", "Q", "R", "T", "U", "V").forEach {
            add(edificio(it, OFICINAS, horario = h8a16))
        }
        (1..5).forEach { add(edificio("D-$it", DEPORTES, horario = h7a20, nombre = "Deportes D-$it")) }
        (1..9).forEach { add(edificio("E-$it", ESTACIONAMIENTO, horario = null, nombre = "Estacionamiento E-$it")) }
        add(edificio("EXP", EXPLANADA, horario = null, nombre = "Explanada Principal", alias = listOf("Plaza cívica")))
    }

    val salones: List<SalonEntity> = listOf(
        SalonEntity("A-1-12", "A-1", "Aula 12", 1),
        SalonEntity("A-3-31", "A-3", "Aula 31", 1),
        SalonEntity("A-5-053", "A-5", "Salón 053", 0),
        SalonEntity("A-5-054", "A-5", "Salón 054", 0),
        SalonEntity("L-1-CCA", "L-1", "Centro de cómputo A", 0),
        SalonEntity("L-1-CCB", "L-1", "Centro de cómputo B (CCB)", 0),
        // Salones del horario real de 7.º semestre (ITIC). El edificio de cada uno es
        // provisional hasta que el equipo termine el catálogo de salones:
        // 4 dígitos = edificio + aula (0851 → A-8), CC* = centros de cómputo, LRA = laboratorio de redes.
        SalonEntity("L-1-CCG", "L-1", "Centro de cómputo G (CCG)", 0),
        SalonEntity("L-1-CCM", "L-1", "Centro de cómputo M (CCM)", 0),
        SalonEntity("L-1-LRA", "L-1", "Laboratorio de redes (LRA)", 0),
        SalonEntity("A-8-0851", "A-8", "Salón 0851", 0),
        SalonEntity("A-9-0953", "A-9", "Salón 0953", 0),
        SalonEntity("A-9-0955", "A-9", "Salón 0955", 0),
        SalonEntity("A-10-1060", "A-10", "Salón 1060", 0),
        SalonEntity("A-10-1061", "A-10", "Salón 1061", 0),
        SalonEntity("L-2-60", "L-2", "Aula 60", 1),
        SalonEntity("L-2-61", "L-2", "Aula 61", 1),
        SalonEntity("L-4-41", "L-4", "Laboratorio de Química 41", 0),
        SalonEntity("LM-01", "LM", "Laboratorio de Mecatrónica", 0),
        SalonEntity("B-01", "B", "Servicios Escolares", 0),
        SalonEntity("EXP-01", "EXP", "Explanada Principal", 0),
        SalonEntity("D-3-01", "D-3", "Cancha de fútbol", 0),
    )
}

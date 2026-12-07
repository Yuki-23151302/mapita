package mx.edu.ita.mapita.data.seed

import androidx.room.withTransaction
import mx.edu.ita.mapita.BuildConfig
import mx.edu.ita.mapita.core.model.CategoriaEvento
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.TipoIncidencia
import mx.edu.ita.mapita.core.model.TipoJustificante
import mx.edu.ita.mapita.core.security.PasswordHasher
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.data.local.entity.AsistenciaEntity
import mx.edu.ita.mapita.data.local.entity.AvisoCambioSalonEntity
import mx.edu.ita.mapita.data.local.entity.ClaseEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.entity.InscripcionEntity
import mx.edu.ita.mapita.data.local.entity.JustificanteEntity
import mx.edu.ita.mapita.data.local.entity.ReporteEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Carga datos de prueba la primera vez que se abre la app (el instituto aún no
 * comparte sus sistemas académicos; ver «Restricciones» del protocolo).
 *
 * Usuarios y contraseña de prueba: design-assets/datos/USUARIOS_PRUEBA.md.
 * El horario, las materias y los docentes son los reales de Elvia Yuridia Flores Dueñas
 * (7.º semestre, ITIC); Elvia y Natalia usan sus números de control reales. El resto de
 * los alumnos y los números de control de docentes y administrador son de prueba.
 */
class DatabaseSeeder(
    private val db: MapitaDatabase,
    private val hoy: LocalDate = LocalDate.now(),
) {

    suspend fun sembrarSiVacia() {
        if (db.usuarioDao().contar() > 0) return
        db.withTransaction {
            db.usuarioDao().insertarTodos(usuarios())
            db.campusDao().insertarEdificios(SeedCampus.edificios)
            db.campusDao().insertarSalones(SeedCampus.salones)
            val clases = clases()
            db.academicoDao().insertarClases(clases)
            db.academicoDao().insertarInscripciones(
                clases.flatMap { c -> ALUMNOS.map { InscripcionEntity(c.id, it.first) } },
            )
            db.academicoDao().insertarAsistencias(asistencias(clases))
            justificantes().forEach { db.academicoDao().guardarJustificante(it) }
            db.academicoDao().insertarAviso(
                // Sistemas Operativos II del jueves pasa del CCG al salón 0851 (como en el horario real).
                AvisoCambioSalonEntity(
                    claseId = "AED1062-4",
                    salonAnterior = "Edificio L-1 · Centro de cómputo G (CCG)",
                    salonNuevoId = "A-8-0851",
                    fecha = hoy.atTime(8, 30),
                    visto = false,
                ),
            )
            db.eventoDao().insertarTodos(eventos())
            val (reportes, seguimientos) = reportes()
            db.reporteDao().insertarTodos(reportes)
            db.reporteDao().insertarSeguimientos(seguimientos)
        }
    }

    // ─────────────────────────────── Usuarios ───────────────────────────────

    /**
     * [credencial] = «sal:hash» de una contraseña personal (BuildConfig, generado desde
     * cuentas.properties); vacía = contraseña común de prueba.
     */
    private fun usuario(id: String, control: String, nombre: String, rol: Rol, activo: Boolean = true, carrera: String? = null, credencial: String = ""): UsuarioEntity {
        val personal = credencial.split(':').takeIf { it.size == 2 && it.all(String::isNotBlank) }
        val sal = personal?.get(0) ?: PasswordHasher.nuevaSal()
        return UsuarioEntity(
            id = id,
            numControl = control,
            nombre = nombre,
            correo = "l$control@aguascalientes.tecnm.mx",
            rol = rol,
            activo = activo,
            carrera = carrera,
            passwordHash = personal?.get(1) ?: PasswordHasher.hash(PASSWORD_PRUEBA, sal),
            salt = sal,
        )
    }

    private fun usuarios() = buildList {
        ALUMNOS.forEach { (id, control, nombre) ->
            add(usuario(id, control, nombre, Rol.ALUMNO, carrera = "Ing. en Tecnologías de la Información y Comunicaciones", credencial = CREDENCIALES[id].orEmpty()))
        }
        add(usuario("u-alu-inactivo", "20150099", "Carlos Méndez Ruiz", Rol.ALUMNO, activo = false, carrera = "Ing. en Sistemas Computacionales"))
        DOCENTES.forEach { (id, control, nombre) -> add(usuario(id, control, nombre, Rol.MAESTRO, credencial = CREDENCIALES[id].orEmpty())) }
        add(usuario(ADMIN, "99000001", "Coordinación mapITA", Rol.ADMINISTRADOR, credencial = CREDENCIALES[ADMIN].orEmpty()))
    }

    // ─────────────────────────────── Horario ───────────────────────────────

    /** Una materia con su grupo, docente y salón por día (1 = lunes … 5 = viernes). */
    private data class Materia(
        val clave: String,
        val nombre: String,
        val grupo: String,
        val docente: String,
        val inicio: Int,
        val salones: Map<Int, String>,
    )

    private val materias = listOf(
        Materia("ACA0910", "Taller de Investigación II", "TC1", DOCENTE_1, 9,
            mapOf(1 to "A-10-1061", 2 to "A-10-1061", 3 to "A-10-1061", 4 to "A-10-1061")),
        Materia("AEB1011", "Desarrollo de Aplicaciones para Dispositivos", "TC2", DOCENTE_2, 7,
            (1..5).associateWith { "L-1-CCB" }),
        Materia("AED1062", "Sistemas Operativos II", "TC1", "u-doc-3", 10,
            mapOf(1 to "L-1-CCG", 2 to "L-1-CCG", 3 to "L-1-CCG", 4 to "A-8-0851", 5 to "A-8-0851")),
        Materia("TDB2401", "Cómputo en la Nube", "TC1", "u-doc-4", 12,
            (1..5).associateWith { "L-1-CCM" }),
        Materia("TIC1022", "Negocios Electrónicos I", "TC2", "u-doc-5", 8,
            mapOf(2 to "A-10-1060", 3 to "A-10-1060", 4 to "L-1-CCG", 5 to "L-1-CCG")),
        Materia("TIF1026", "Redes Emergentes", "TC2", "u-doc-6", 13,
            (1..5).associateWith { "L-1-LRA" }),
        Materia("TIH1016", "Interacción Humano Computadora", "TC3", "u-doc-7", 11,
            mapOf(2 to "A-9-0953", 3 to "A-9-0955", 4 to "A-9-0955", 5 to "A-9-0955")),
    )

    private fun clases() = materias.flatMap { m ->
        m.salones.map { (dia, salon) ->
            ClaseEntity(
                id = "${m.clave}-$dia",
                materia = m.nombre,
                grupo = m.grupo,
                docenteId = m.docente,
                salonId = salon,
                diaSemana = dia,
                horaInicio = LocalTime.of(m.inicio, 0),
                horaFin = LocalTime.of(m.inicio + 1, 0),
                estado = EstadoClase.PROGRAMADA,
            )
        }
    }

    /** Historial de 4 semanas con estados variados (determinista para pruebas). */
    private fun asistencias(clases: List<ClaseEntity>) = buildList {
        val estados = EstadoAsistencia.entries
        for (diasAtras in 1L..28L) {
            val fecha = hoy.minusDays(diasAtras)
            clases.filter { it.diaSemana == fecha.dayOfWeek.value }.forEach { clase ->
                ALUMNOS.forEachIndexed { i, (alumnoId) ->
                    val semilla = (diasAtras.toInt() * 7 + clase.id.length + i * 3) % 20
                    val estado = when {
                        semilla < 15 -> EstadoAsistencia.PRESENTE
                        semilla < 17 -> EstadoAsistencia.RETARDO
                        semilla < 19 -> EstadoAsistencia.AUSENTE
                        else -> estados.last()
                    }
                    add(AsistenciaEntity(claseId = clase.id, alumnoId = alumnoId, fecha = fecha, estado = estado))
                }
            }
        }
    }

    private fun justificantes() = listOf(
        JustificanteEntity(
            id = "j-1", alumnoId = ALUMNO_PRINCIPAL, claseId = "ACA0910-1", fechaFalta = hoy.minusDays(6),
            tipo = TipoJustificante.MEDICO,
            descripcion = "Buen día, maestra. Debido a complicaciones de salud no pude presentarme; adjunto mi justificante médico.",
            fotos = emptyList(), estado = EstadoSolicitud.PENDIENTE, creadoEn = hoy.minusDays(5).atTime(18, 10),
        ),
        JustificanteEntity(
            id = "j-2", alumnoId = ALUMNO_PRINCIPAL, claseId = "AEB1011-2", fechaFalta = hoy.minusDays(15),
            tipo = TipoJustificante.ACADEMICO, descripcion = "Participación en el concurso regional de programación.",
            fotos = emptyList(), estado = EstadoSolicitud.APROBADO, creadoEn = hoy.minusDays(14).atTime(9, 0),
        ),
    )

    // ─────────────────────────────── Eventos ───────────────────────────────

    private fun eventos() = eventosDePrueba(hoy)

    /**
     * Si la cartelera no tiene eventos próximos (los de ejemplo se fechan al sembrar y con el
     * tiempo quedan en el pasado), vuelve a publicar los de prueba a partir de hoy. Devuelve los
     * que insertó para subirlos también a Firestore.
     */
    suspend fun asegurarEventosDePrueba(ahora: LocalDateTime = LocalDateTime.now()): List<EventoEntity> {
        if (db.eventoDao().contarProximos(ahora) > 0) return emptyList()
        val eventos = eventosDePrueba(ahora.toLocalDate())
        db.eventoDao().insertarTodos(eventos)
        return eventos
    }

    /** Eventos de prueba con su lugar exacto en el mapa ([EventoEntity.elementoId]) para probar la ruta. */
    private fun eventosDePrueba(dia: LocalDate): List<EventoEntity> {
        fun ev(id: String, titulo: String, cat: CategoriaEvento, tipo: String, desc: String, edificio: String, lugar: String, elemento: String, dias: Long, de: Int, a: Int) =
            EventoEntity(id, titulo, cat, tipo, desc, edificio, lugar, dia.plusDays(dias).atTime(de, 0), dia.plusDays(dias).atTime(a, 0), null, elemento)
        return listOf(
            ev("ev-1", "Taller de Kotlin y Jetpack Compose", CategoriaEvento.TIC, "Taller",
                "Construye tu primera app nativa para Android con Kotlin y Compose. Trae tu laptop con Android Studio instalado.",
                "L-10", "Edificio L10 · CCB Aula B", "salon_L10_102", 1, 10, 13),
            ev("ev-2", "Conferencia: Internet de las Cosas en el campus", CategoriaEvento.ELECTRONICA, "Conferencia",
                "Sensores, beacons BLE y redes inalámbricas aplicados a un campus inteligente.",
                "L-9", "Edificio L9 · LRA Lab. Redes A", "lab_L9_101", 2, 12, 14),
            ev("ev-3", "Feria de Emprendimiento ITA", CategoriaEvento.ADMINISTRACION, "Feria",
                "Proyectos de emprendimiento de los estudiantes de Ingeniería en Gestión Empresarial y Administración.",
                "EXP", "Bancas (TICs)", "poi_bancas_tics", 4, 9, 15),
            ev("ev-4", "Torneo relámpago de fútbol", CategoriaEvento.DEPORTIVO, "Torneo",
                "Inscribe a tu equipo en la coordinación de deportes. Cupo limitado a 16 equipos.",
                "D-4", "Deportes D4 · Campo de fútbol", "cancha_D4_01", 6, 16, 19),
            ev("ev-5", "Semana de la lectura", CategoriaEvento.CULTURAL, "Exposición",
                "Préstamo exprés, intercambio de libros y lectura en voz alta en la biblioteca.",
                "H", "Edificio H · Biblioteca", "edificio_H", 3, 10, 14),
            ev("ev-6", "Plática de servicio social", CategoriaEvento.INSTITUCIONAL, "Plática",
                "Requisitos, convocatoria y dependencias para liberar el servicio social.",
                "A-6", "Edificio A6 · Aula 34", "salon_A6_134", 9, 11, 12),
        )
    }

    // ─────────────────────────────── Reportes ───────────────────────────────

    private fun reportes(): Pair<List<ReporteEntity>, List<SeguimientoReporteEntity>> {
        data class R(val id: String, val autor: String, val tipo: TipoIncidencia, val edificio: String, val piso: Int, val area: String, val desc: String, val estado: EstadoReporte, val creado: LocalDateTime)

        val base = listOf(
            R("rep-1", ALUMNO_PRINCIPAL, TipoIncidencia.CLIMA, "L-1", 0, "Centro de cómputo B", "El aire acondicionado no enciende y el salón está muy caliente.", EstadoReporte.PENDIENTE, hoy.minusDays(1).atTime(11, 20)),
            R("rep-2", DOCENTE_1, TipoIncidencia.PROYECTOR, "A-5", 0, "Salón 053", "La TV no muestra imagen por HDMI.", EstadoReporte.EN_REVISION, hoy.minusDays(4).atTime(8, 5)),
            R("rep-3", ALUMNO_PRINCIPAL, TipoIncidencia.ILUMINACION, "L-4", 0, "Laboratorio de Química 41", "Lámpara rota sobre la mesa de trabajo 3.", EstadoReporte.RESUELTO, hoy.minusDays(20).atTime(13, 40)),
            R("rep-4", DOCENTE_2, TipoIncidencia.ELECTRICA, "B", 0, "Pasillo planta baja", "Enchufe quemado junto a la entrada de Servicios Escolares.", EstadoReporte.EN_REPARACION, hoy.minusDays(8).atTime(10, 15)),
        )
        // Historial de meses anteriores para la gráfica de tendencia del panel.
        val historico = (1..5).flatMap { mesesAtras ->
            (1..(2 + mesesAtras % 3)).map { n ->
                R("rep-h$mesesAtras-$n", if (n % 2 == 0) DOCENTE_1 else ALUMNO_PRINCIPAL,
                    TipoIncidencia.entries[(mesesAtras + n) % TipoIncidencia.entries.size], "A-${(n % 10) + 1}", 1,
                    "Aula ${10 + n}", "Reporte histórico de prueba.", EstadoReporte.RESUELTO,
                    hoy.minusMonths(mesesAtras.toLong()).withDayOfMonth(minOf(5 * n, 28)).atTime(9, 0))
            }
        }
        val todos = base + historico
        val reportes = todos.map {
            ReporteEntity(it.id, it.autor, it.tipo, it.edificio, it.piso, it.area, it.desc, emptyList(), it.estado, it.creado, sincronizado = true)
        }
        val ciclo = listOf(EstadoReporte.PENDIENTE, EstadoReporte.EN_REVISION, EstadoReporte.EN_REPARACION, EstadoReporte.RESUELTO)
        val seguimientos = todos.flatMap { r ->
            val hasta = ciclo.indexOf(r.estado).coerceAtLeast(0)
            ciclo.take(hasta + 1).mapIndexed { i, estado ->
                SeguimientoReporteEntity(reporteId = r.id, estado = estado, fecha = r.creado.plusHours(i * 20L),
                    nota = if (i == 0) "Reporte creado" else null)
            }
        }
        return reportes to seguimientos
    }

    companion object {
        /** Contraseña común de las cuentas de prueba (documentada en USUARIOS_PRUEBA.md). */
        internal const val PASSWORD_PRUEBA = "Mapita2026"
        private const val ALUMNO_PRINCIPAL = "u-alu-1"
        private const val DOCENTE_1 = "u-doc-1"
        private const val DOCENTE_2 = "u-doc-2"
        private const val ALUMNA_2 = "u-alu-2"
        private const val ADMIN = "u-admin"

        /** Cuentas con contraseña personal (ver cuentas.properties en la raíz del proyecto). */
        private val CREDENCIALES = mapOf(
            ALUMNO_PRINCIPAL to BuildConfig.CUENTA_ELVIA,
            ALUMNA_2 to BuildConfig.CUENTA_NATALIA,
            DOCENTE_2 to BuildConfig.CUENTA_MAESTRO,
            ADMIN to BuildConfig.CUENTA_ADMIN,
        )

        /** (id, número de control de prueba, nombre) — docentes reales del horario de Elvia. */
        private val DOCENTES = listOf(
            Triple(DOCENTE_1, "90010001", "M.C. María Magdalena Becerra López"),
            Triple(DOCENTE_2, "90010002", "M.C. Fernando Robles Casillas"),
            Triple("u-doc-3", "90010003", "Lic. Ruth Mayeli Ponce Rosales"),
            Triple("u-doc-4", "90010004", "Lic. Jorge Humberto Dzul Bermejo"),
            Triple("u-doc-5", "90010005", "Lic. Cynthia Vanessa Tejeda Pérez"),
            Triple("u-doc-6", "90010006", "Dr. Héctor Jesús Macías Figueroa"),
            Triple("u-doc-7", "90010007", "Doc. Ricardo Mendoza González"),
        )

        /** (id, número de control, nombre) — Elvia, Natalia y 6 compañeros ficticios. */
        private val ALUMNOS = listOf(
            Triple(ALUMNO_PRINCIPAL, "23151302", "Elvia Yuridia Flores Dueñas"),
            Triple(ALUMNA_2, "23151271", "Natalia Macías Puentes"),
            Triple("u-alu-3", "20150003", "María José Castillo Vega"),
            Triple("u-alu-4", "20150004", "Diego Alejandro Núñez Paz"),
            Triple("u-alu-5", "20150005", "Valeria Gómez Ibarra"),
            Triple("u-alu-6", "20150006", "José Emiliano Ruiz Lara"),
            Triple("u-alu-7", "20150007", "Fernanda López Arteaga"),
            Triple("u-alu-8", "20150008", "Ricardo Salas Medina"),
        )
    }
}

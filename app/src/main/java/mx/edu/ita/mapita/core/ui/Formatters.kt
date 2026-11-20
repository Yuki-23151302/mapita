package mx.edu.ita.mapita.core.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Formatos de fecha y hora en español de México, en un solo lugar. */
object Formatos {
    val locale: Locale = Locale.forLanguageTag("es-MX")

    private val hora = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val fechaCorta = DateTimeFormatter.ofPattern("d MMM", locale)
    private val fechaLarga = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale)
    private val fechaNumerica = DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)

    fun hora(t: LocalTime): String = t.format(hora)
    fun rangoHoras(inicio: LocalTime, fin: LocalTime): String = "${hora(inicio)} – ${hora(fin)}"
    fun fechaCorta(d: LocalDate): String = d.format(fechaCorta).replace(".", "")
    fun fechaLarga(d: LocalDate): String = d.format(fechaLarga).replaceFirstChar { it.titlecase(locale) }
    fun fechaNumerica(d: LocalDate): String = d.format(fechaNumerica)
    fun fechaHora(dt: LocalDateTime): String = "${fechaCorta(dt.toLocalDate())} · ${hora(dt.toLocalTime())}"

    /** «LUN», «MAR»… para el selector de días. */
    fun diaCorto(d: DayOfWeek): String = d.getDisplayName(TextStyle.SHORT, locale).take(3).uppercase(locale).replace(".", "")

    /** «Lunes», «Martes»… para lectores de pantalla. */
    fun diaLargo(d: DayOfWeek): String = d.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    /** «Planta baja», «Piso 1»… */
    fun piso(piso: Int): String = if (piso <= 0) "Planta baja" else "Piso $piso"
}

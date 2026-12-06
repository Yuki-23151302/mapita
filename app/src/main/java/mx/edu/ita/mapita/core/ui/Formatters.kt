package mx.edu.ita.mapita.core.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Formatos de fecha y hora según el idioma elegido en la app (es-MX, en, fr). */
object Formatos {
    val locale: Locale get() = Locale.forLanguageTag(Idioma.actual().etiqueta)

    private fun patron(p: String) = DateTimeFormatter.ofPattern(p, locale)
    private val patronLargo: String
        get() = when (Idioma.actual()) {
            Idioma.ES -> "EEEE d 'de' MMMM"
            Idioma.EN -> "EEEE, MMMM d"
            Idioma.FR -> "EEEE d MMMM"
        }

    fun hora(t: LocalTime): String = t.format(patron("HH:mm"))
    fun rangoHoras(inicio: LocalTime, fin: LocalTime): String = "${hora(inicio)} – ${hora(fin)}"
    fun fechaCorta(d: LocalDate): String = d.format(patron(if (Idioma.actual() == Idioma.EN) "MMM d" else "d MMM")).replace(".", "")
    fun fechaLarga(d: LocalDate): String = d.format(patron(patronLargo)).replaceFirstChar { it.titlecase(locale) }
    fun fechaNumerica(d: LocalDate): String = d.format(patron(if (Idioma.actual() == Idioma.EN) "MM/dd/yyyy" else "dd/MM/yyyy"))
    fun fechaHora(dt: LocalDateTime): String = "${fechaCorta(dt.toLocalDate())} · ${hora(dt.toLocalTime())}"

    /** «LUN», «MON», «LUN»… para el selector de días. */
    fun diaCorto(d: DayOfWeek): String = d.getDisplayName(TextStyle.SHORT, locale).take(3).uppercase(locale).replace(".", "")

    /** «Lunes», «Monday», «Lundi»… para lectores de pantalla. */
    fun diaLargo(d: DayOfWeek): String = d.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    /** «Ene», «Jan», «Janv»… para las gráficas por mes. */
    fun mesCorto(ym: YearMonth): String =
        ym.month.getDisplayName(TextStyle.SHORT, locale).replace(".", "").replaceFirstChar { it.titlecase(locale) }

    /** «Planta baja», «Piso 1»… */
    fun piso(piso: Int): String = when (Idioma.actual()) {
        Idioma.ES -> if (piso <= 0) "Planta baja" else "Piso $piso"
        Idioma.EN -> if (piso <= 0) "Ground floor" else "Floor $piso"
        Idioma.FR -> if (piso <= 0) "Rez-de-chaussée" else "Étage $piso"
    }
}

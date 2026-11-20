package mx.edu.ita.mapita.data.local

import androidx.room.TypeConverter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Conversores de tipos de java.time y listas para Room. */
class Converters {
    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter fun localTimeToString(value: LocalTime?): String? = value?.toString()
    @TypeConverter fun stringToLocalTime(value: String?): LocalTime? = value?.let(LocalTime::parse)

    /** Formato fijo con segundos para que el orden alfabético coincida con el cronológico en SQL. */
    @TypeConverter fun localDateTimeToString(value: LocalDateTime?): String? = value?.format(DATE_TIME)
    @TypeConverter fun stringToLocalDateTime(value: String?): LocalDateTime? = value?.let(LocalDateTime::parse)

    @TypeConverter fun listToString(value: List<String>?): String? = value?.joinToString(SEPARATOR)
    @TypeConverter fun stringToList(value: String?): List<String> =
        if (value.isNullOrEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        /** Separador de unidad ASCII: no aparece en rutas ni en texto capturado. */
        const val SEPARATOR = "\u001F"
        val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    }
}

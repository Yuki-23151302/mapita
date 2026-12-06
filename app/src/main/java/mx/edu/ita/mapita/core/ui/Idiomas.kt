package mx.edu.ita.mapita.core.ui

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import mx.edu.ita.mapita.R

/**
 * Idiomas de la interfaz (español, inglés y francés). El cambio es por app y no
 * depende del idioma del teléfono: AppCompat recrea la actividad con los textos
 * de `values`, `values-en` o `values-fr`, y Android 13+ lo muestra también en
 * Ajustes › Apps › mapITA › Idioma.
 */
enum class Idioma(val etiqueta: String, val bandera: String, @param:StringRes val nombre: Int) {
    ES("es-MX", "🇲🇽", R.string.lang_es),
    EN("en", "🇺🇸", R.string.lang_en),
    FR("fr", "🇫🇷", R.string.lang_fr);

    fun aplicar() = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(etiqueta))

    companion object {
        /** Idioma elegido en la app; si no hay, el del teléfono (o español). */
        fun actual(): Idioma = runCatching {
            val elegido = AppCompatDelegate.getApplicationLocales().get(0)
                ?: LocaleListCompat.getAdjustedDefault().get(0)
            entries.firstOrNull { it.etiqueta.substringBefore('-') == elegido?.language }
        }.getOrNull() ?: ES
    }
}

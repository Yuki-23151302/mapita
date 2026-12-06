package mx.edu.ita.mapita.core.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Texto traducible que un ViewModel entrega a la UI (avisos, errores) sin depender
 * del idioma: la pantalla lo resuelve con los recursos del idioma activo.
 */
data class Texto(@param:StringRes val id: Int, val args: List<Any> = emptyList()) {
    @Composable
    fun resolver(): String = stringResource(id, *args.map { if (it is Texto) it.resolver() else it }.toTypedArray())

    /** Los argumentos que son [Texto] (p. ej. el nombre de un estado) también se traducen. */
    fun resolver(context: Context): String =
        context.getString(id, *args.map { if (it is Texto) it.resolver(context) else it }.toTypedArray())
}

fun texto(@StringRes id: Int, vararg args: Any) = Texto(id, args.toList())

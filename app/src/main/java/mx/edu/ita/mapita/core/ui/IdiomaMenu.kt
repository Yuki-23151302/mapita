package mx.edu.ita.mapita.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R

/**
 * Acción rápida de la barra superior: ícono de idioma que despliega el menú con
 * los tres idiomas (el marcado es el actual).
 */
@Composable
fun IdiomaMenuButton() {
    var abierto by remember { mutableStateOf(false) }
    val actual = remember { Idioma.actual() }
    Box {
        IconButton(onClick = { abierto = true }) {
            Icon(Icons.Outlined.Translate, contentDescription = stringResource(R.string.lang_menu))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            Idioma.entries.forEach { idioma ->
                DropdownMenuItem(
                    text = { Text("${idioma.bandera}  ${stringResource(idioma.nombre)}") },
                    onClick = { abierto = false; if (idioma != actual) idioma.aplicar() },
                    trailingIcon = if (idioma == actual) ({ Icon(Icons.Outlined.Check, contentDescription = null) }) else null,
                )
            }
        }
    }
}

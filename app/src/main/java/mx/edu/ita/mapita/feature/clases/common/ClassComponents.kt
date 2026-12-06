package mx.edu.ita.mapita.feature.clases.common

import androidx.compose.ui.res.stringResource
import mx.edu.ita.mapita.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.Formatos
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/* Piezas compartidas por las secciones «Clases» del alumno y del maestro. */

/** Lunes a sábado de la semana en curso (en domingo, la siguiente). */
fun semanaEscolar(hoy: LocalDate = LocalDate.now()): List<LocalDate> {
    val base = if (hoy.dayOfWeek == DayOfWeek.SUNDAY) hoy.plusDays(1) else hoy
    val lunes = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return (0L..5L).map { lunes.plusDays(it) }
}

/** Día inicial del selector: hoy, o el lunes si hoy es domingo. */
fun diaInicial(hoy: LocalDate = LocalDate.now()): LocalDate =
    if (hoy.dayOfWeek == DayOfWeek.SUNDAY) semanaEscolar(hoy).first() else hoy

/** Selector de día de la semana (LUN 16 · MAR 17 …) con «Hoy» marcado. */
@Composable
fun DaySelector(semana: List<LocalDate>, seleccionado: LocalDate, onSelect: (LocalDate) -> Unit) {
    val hoy = LocalDate.now()
    val hoyCd = stringResource(R.string.day_today_cd)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm, vertical = Spacing.sm).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        semana.forEach { fecha ->
            val sel = fecha == seleccionado
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .widthIn(min = Sizing.MinTouchTarget)
                    .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(fecha) })
                    .semantics { contentDescription = Formatos.fechaLarga(fecha) + if (fecha == hoy) hoyCd else "" },
            ) {
                Column(Modifier.padding(vertical = Spacing.sm, horizontal = Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Formatos.diaCorto(fecha.dayOfWeek), style = MaterialTheme.typography.labelMedium)
                    Text("%02d".format(fecha.dayOfMonth), style = MaterialTheme.typography.titleLarge)
                    if (fecha == hoy) Text(stringResource(R.string.day_today), style = MaterialTheme.typography.labelSmall, color = if (sel) MapitaTheme.colors.brandMint else MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

/** Renglón ícono + texto de las tarjetas de clase. */
@Composable
fun InfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.height(Sizing.IconSm))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}


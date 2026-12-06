package mx.edu.ita.mapita.feature.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaTabLabel
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/** Pestañas de «Términos y privacidad». */
enum class PestanaLegal(@param:StringRes val titulo: Int, val secciones: List<Pair<Int, Int>>) {
    TERMINOS(R.string.legal_tab_terms, listOf(
        R.string.terms_1_t to R.string.terms_1_b, R.string.terms_2_t to R.string.terms_2_b,
        R.string.terms_3_t to R.string.terms_3_b, R.string.terms_4_t to R.string.terms_4_b,
    )),
    PRIVACIDAD(R.string.legal_tab_privacy, listOf(
        R.string.privacy_1_t to R.string.privacy_1_b, R.string.privacy_2_t to R.string.privacy_2_b,
        R.string.privacy_3_t to R.string.privacy_3_b, R.string.privacy_4_t to R.string.privacy_4_b,
        R.string.privacy_5_t to R.string.privacy_5_b,
    )),
    LICENCIA(R.string.legal_tab_license, listOf(
        R.string.license_1_t to R.string.license_1_b, R.string.license_2_t to R.string.license_2_b,
    )),
    AYUDA(R.string.legal_tab_help, listOf(
        R.string.help_1_t to R.string.help_1_b, R.string.help_2_t to R.string.help_2_b,
        R.string.help_3_t to R.string.help_3_b,
    )),
}

/**
 * «Términos, privacidad, licencia y ayuda» con pestañas (Material Tabs).
 * También se abre desde «Crear cuenta» antes de aceptar los términos.
 */
@Composable
fun LegalScreen(inicial: Int, onBack: () -> Unit, onAyudaCompleta: (() -> Unit)?) {
    var pestana by rememberSaveable { mutableIntStateOf(inicial.coerceIn(0, PestanaLegal.entries.lastIndex)) }
    val actual = PestanaLegal.entries[pestana]

    MapitaScreen(title = stringResource(R.string.legal_title), onBack = onBack, contentWindowInsets = WindowInsets.statusBars) {
        PrimaryTabRow(selectedTabIndex = pestana, containerColor = MaterialTheme.colorScheme.background) {
            PestanaLegal.entries.forEachIndexed { i, p ->
                Tab(selected = i == pestana, onClick = { pestana = i }, text = { MapitaTabLabel(stringResource(p.titulo)) })
            }
        }
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(stringResource(R.string.legal_updated), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                actual.secciones.forEach { (t, b) ->
                    MapitaCard {
                        Text(stringResource(t), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.semantics { heading() })
                        Text(stringResource(b), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (actual == PestanaLegal.AYUDA && onAyudaCompleta != null) {
                    MapitaButton(stringResource(R.string.profile_support), onClick = onAyudaCompleta, style = MapitaButtonStyle.Outlined, leadingIcon = Icons.AutoMirrored.Outlined.HelpOutline)
                }
            }
        }
    }
}

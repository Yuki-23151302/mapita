package mx.edu.ita.mapita.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.outlined.ContactSupport
import androidx.compose.runtime.Composable
import mx.edu.ita.mapita.core.designsystem.component.MapitaButtonStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaButton
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaCardStyle
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogo
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogoVariant
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing

/** Preguntas frecuentes (sección 8 de la guía de usuario). */
private val preguntas = listOf(
    R.string.faq_1_q to R.string.faq_1_a,
    R.string.faq_2_q to R.string.faq_2_a,
    R.string.faq_3_q to R.string.faq_3_a,
    R.string.faq_4_q to R.string.faq_4_a,
    R.string.faq_5_q to R.string.faq_5_a,
)

/** Equipo que desarrolló la aplicación. */
private val equipo = listOf(
    "Elvia Yuridia Flores Dueñas" to R.string.team_role_elvia,
    "Natalia Macías Puentes" to R.string.team_role_natalia,
)

/** «Ayuda y contacto» (Figura A.16, derecha): preguntas frecuentes, soporte y creadores. */
@Composable
fun SupportScreen(onBack: () -> Unit, onContacto: () -> Unit = {}) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val correo = stringResource(R.string.support_email)
    val asunto = stringResource(R.string.contact_subject)
    val sinCorreo = stringResource(R.string.support_no_mail_app, correo)

    MapitaScreen(title = stringResource(R.string.profile_support), onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MapitaSectionHeader(stringResource(R.string.support_faq))
                MapitaCard {
                    preguntas.forEachIndexed { i, (p, r) ->
                        if (i > 0) HorizontalDivider()
                        FaqItem(stringResource(p), stringResource(r))
                    }
                }

                MapitaSectionHeader(stringResource(R.string.support_section))
                MapitaCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.support_body), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                    MapitaButton(
                        text = stringResource(R.string.support_contact),
                        enabled = correo.isNotBlank(),
                        leadingIcon = Icons.Outlined.MailOutline,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
                                putExtra(Intent.EXTRA_EMAIL, arrayOf(correo))
                                putExtra(Intent.EXTRA_SUBJECT, asunto)
                            }
                            try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                scope.launch { snackbar.showSnackbar(sinCorreo) }
                            }
                        },
                    )
                    MapitaButton(
                        text = stringResource(R.string.support_more_channels),
                        onClick = onContacto,
                        style = MapitaButtonStyle.Outlined,
                        leadingIcon = Icons.Outlined.ContactSupport,
                    )
                    if (correo.isBlank()) {
                        Text(stringResource(R.string.support_no_email), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    }
                }

                MapitaSectionHeader(stringResource(R.string.support_creators))
                MapitaCard(style = MapitaCardStyle.Brand) {
                    Box(Modifier.fillMaxWidth().background(MapitaTheme.colors.brandDeep, MaterialTheme.shapes.medium).padding(Spacing.sm), contentAlignment = Alignment.Center) {
                        MapitaLogo(variant = MapitaLogoVariant.Wordmark, maxWidth = Sizing.IllustrationSize * 2)
                    }
                    Text(stringResource(R.string.support_institute), style = MaterialTheme.typography.bodySmall)
                    equipo.forEach { (nombre, rol) ->
                        Column {
                            Text(nombre, style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(rol), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.brandMint)
                        }
                    }
                    // Asociados al equipo (sin rol de desarrollo).
                    val asociado = stringResource(R.string.team_role_associate)
                    stringArrayResource(R.array.team_associates).forEach { nombre ->
                        Column {
                            Text(nombre, style = MaterialTheme.typography.titleSmall)
                            Text(asociado, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.brandMint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqItem(pregunta: String, respuesta: String) {
    var abierto by rememberSaveable(pregunta) { mutableStateOf(false) }
    val expandida = stringResource(R.string.state_expanded)
    val contraida = stringResource(R.string.state_collapsed)
    Column {
        Surface(onClick = { abierto = !abierto }, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget).semantics { stateDescription = if (abierto) expandida else contraida },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(pregunta, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(if (abierto) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            }
        }
        AnimatedVisibility(abierto) {
            Text(respuesta, style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary, modifier = Modifier.padding(bottom = Spacing.sm))
        }
    }
}

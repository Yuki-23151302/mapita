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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
    "El mapa no muestra mi ubicación" to "Verifica que el permiso de ubicación esté activado en Ajustes de la aplicación y en la configuración del teléfono. Dentro de los edificios la señal GPS puede ser menos precisa.",
    "No puedo iniciar sesión" to "Confirma que tu número de control esté bien escrito (8 dígitos) y usa «¿Olvidaste tu contraseña?». Si el problema continúa, acude al Departamento de Sistemas.",
    "No recibo avisos de cambio de salón" to "Revisa que «Cambios de horario y salón» esté activado en Ajustes › Notificaciones y que Android permita las notificaciones de mapITA.",
    "No se envía mi reporte o justificante" to "Sin conexión se guardan en tu teléfono como «Pendiente de envío» y se mandan solos al recuperar internet. Revisa también que no adjuntes más de 5 fotografías.",
    "¿Puedo usar mapITA sin cuenta?" to "Sí. Con «Entrar como invitado» puedes consultar el mapa, buscar edificios y ver eventos. Para clases, asistencia y reportes necesitas tu cuenta institucional.",
)

/** Equipo que desarrolló la aplicación. */
private val equipo = listOf(
    "Elvia Yuridia Flores Dueñas" to "Desarrollo · sistema de diseño y mapa",
    "Natalia Macías Puentes" to "Desarrollo · administración y flujos",
)

/** «Ayuda y contacto» (Figura A.16, derecha): preguntas frecuentes, soporte y creadores. */
@Composable
fun SupportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val correo = stringResource(R.string.support_email)

    MapitaScreen(title = "Ayuda y contacto", onBack = onBack, snackbarHostState = snackbar, contentWindowInsets = WindowInsets.statusBars) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                MapitaSectionHeader("Preguntas frecuentes")
                MapitaCard {
                    preguntas.forEachIndexed { i, (p, r) ->
                        if (i > 0) HorizontalDivider()
                        FaqItem(p, r)
                    }
                }

                MapitaSectionHeader("Soporte")
                MapitaCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("¿Tienes dudas o encontraste un error en mapITA? Escríbenos o acude al Departamento de Sistemas del instituto.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                    MapitaButton(
                        text = "Contáctanos",
                        enabled = correo.isNotBlank(),
                        leadingIcon = Icons.Outlined.MailOutline,
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
                                putExtra(Intent.EXTRA_EMAIL, arrayOf(correo))
                                putExtra(Intent.EXTRA_SUBJECT, "Soporte mapITA")
                            }
                            try { context.startActivity(intent) } catch (_: ActivityNotFoundException) {
                                scope.launch { snackbar.showSnackbar("No hay una app de correo. Escribe a $correo") }
                            }
                        },
                    )
                    if (correo.isBlank()) {
                        Text("El correo de soporte aún no está configurado.", style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
                    }
                }

                MapitaSectionHeader("Creadores")
                MapitaCard(style = MapitaCardStyle.Brand) {
                    Box(Modifier.fillMaxWidth().background(MapitaTheme.colors.brandDeep, MaterialTheme.shapes.medium).padding(Spacing.sm), contentAlignment = Alignment.Center) {
                        MapitaLogo(variant = MapitaLogoVariant.Wordmark, maxWidth = Sizing.IllustrationSize * 2)
                    }
                    Text("Instituto Tecnológico de Aguascalientes · Ingeniería en Tecnologías de la Información y Comunicaciones", style = MaterialTheme.typography.bodySmall)
                    equipo.forEach { (nombre, rol) ->
                        Column {
                            Text(nombre, style = MaterialTheme.typography.titleSmall)
                            Text(rol, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.brandMint)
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
    Column {
        Surface(onClick = { abierto = !abierto }, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget).semantics { stateDescription = if (abierto) "Expandida" else "Contraída" },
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

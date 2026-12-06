package mx.edu.ita.mapita.feature.contact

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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.core.designsystem.component.MapitaCard
import mx.edu.ita.mapita.core.designsystem.component.MapitaSectionHeader
import mx.edu.ita.mapita.core.designsystem.component.MapitaScreen
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.core.ui.AppsExternas

private data class Canal(val icono: ImageVector, val titulo: String, val detalle: String, val abrir: () -> Boolean)

/**
 * «Contacto»: cada canal abre una app externa con un intent (correo, WhatsApp,
 * teléfono, SMS, red social, sitio web y mapas). En horizontal los canales se
 * muestran en dos columnas.
 */
@Composable
fun ContactScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val sinApp = stringResource(R.string.contact_no_app)
    val correo = stringResource(R.string.support_email)
    val telefono = stringResource(R.string.support_phone)
    val whatsapp = stringResource(R.string.support_whatsapp)
    val asunto = stringResource(R.string.contact_subject)
    val mensaje = stringResource(R.string.contact_message)

    val canales = listOf(
        Canal(Icons.Outlined.MailOutline, stringResource(R.string.contact_email), correo) { AppsExternas.correo(context, correo, asunto) },
        Canal(Icons.AutoMirrored.Outlined.Chat, stringResource(R.string.contact_whatsapp), stringResource(R.string.contact_whatsapp_desc)) { AppsExternas.whatsapp(context, whatsapp, mensaje) },
        Canal(Icons.Outlined.Call, stringResource(R.string.contact_call), telefono) { AppsExternas.llamar(context, telefono) },
        Canal(Icons.Outlined.Sms, stringResource(R.string.contact_sms), stringResource(R.string.contact_sms_desc)) { AppsExternas.sms(context, telefono, mensaje) },
        Canal(Icons.Outlined.Public, stringResource(R.string.contact_facebook), stringResource(R.string.contact_facebook_desc)) { AppsExternas.web(context, context.getString(R.string.social_facebook)) },
        Canal(Icons.Outlined.Language, stringResource(R.string.contact_web), stringResource(R.string.institute_web).removePrefix("https://")) { AppsExternas.web(context, context.getString(R.string.institute_web)) },
        Canal(Icons.Outlined.Place, stringResource(R.string.contact_map), stringResource(R.string.contact_map_desc)) { AppsExternas.mapa(context, context.getString(R.string.institute_address)) },
    )
    val compartir = stringResource(R.string.contact_share_text)
    val compartirTitulo = stringResource(R.string.contact_share)
    val horizontal = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    MapitaScreen(
        title = stringResource(R.string.contact_title),
        onBack = onBack,
        snackbarHostState = snackbar,
        contentWindowInsets = WindowInsets.statusBars,
        actions = {
            IconButton(onClick = { AppsExternas.compartir(context, compartir, compartirTitulo) }) {
                Icon(Icons.Outlined.Share, contentDescription = compartirTitulo)
            }
        },
    ) {
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = if (horizontal) Sizing.ContentMaxWidth * 2 else Sizing.ContentMaxWidth).fillMaxWidth().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(stringResource(R.string.contact_intro), style = MaterialTheme.typography.bodyMedium, color = MapitaTheme.colors.textSecondary)
                MapitaSectionHeader(stringResource(R.string.contact_channels))
                val filas = if (horizontal) canales.chunked((canales.size + 1) / 2) else listOf(canales)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    filas.forEach { grupo ->
                        MapitaCard(Modifier.weight(1f)) {
                            grupo.forEachIndexed { i, c ->
                                if (i > 0) HorizontalDivider()
                                CanalRow(c) { if (!c.abrir()) scope.launch { snackbar.showSnackbar(sinApp) } }
                            }
                        }
                    }
                }
                Text(stringResource(R.string.contact_hours), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary)
            }
        }
    }
}

@Composable
private fun CanalRow(c: Canal, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Sizing.MinTouchTarget + Spacing.sm).padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Icon(c.icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(c.titulo, style = MaterialTheme.typography.titleSmall)
                Text(c.detalle, style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.textSecondary, maxLines = 1)
            }
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = MapitaTheme.colors.textSecondary)
        }
    }
}

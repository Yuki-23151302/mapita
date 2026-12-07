package mx.edu.ita.mapita.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ContactMail
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import mx.edu.ita.mapita.BuildConfig
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.SesionActiva
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogo
import mx.edu.ita.mapita.core.designsystem.component.MapitaLogoVariant
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.designsystem.theme.Sizing
import mx.edu.ita.mapita.core.designsystem.theme.Spacing
import mx.edu.ita.mapita.navigation.AjustesRoute
import mx.edu.ita.mapita.navigation.AyudaRoute
import mx.edu.ita.mapita.navigation.ContactoRoute
import mx.edu.ita.mapita.navigation.CreditosRoute
import mx.edu.ita.mapita.navigation.EstadisticasRoute
import mx.edu.ita.mapita.navigation.LegalRoute
import mx.edu.ita.mapita.navigation.MapaRoute
import mx.edu.ita.mapita.navigation.TopLevelDestination
import mx.edu.ita.mapita.navigation.ValorarRoute

/** Destinos secundarios del panel de navegación (arquitectura de información). */
private enum class DestinoMenu(val icon: ImageVector, val label: Int, val route: Any) {
    MAPA(Icons.Outlined.Map, R.string.drawer_map, MapaRoute()),
    ESTADISTICAS(Icons.Outlined.BarChart, R.string.drawer_stats, EstadisticasRoute),
    CONTACTO(Icons.Outlined.ContactMail, R.string.drawer_contact, ContactoRoute),
    VALORAR(Icons.Outlined.StarRate, R.string.drawer_rate, ValorarRoute),
    LEGAL(Icons.Outlined.Gavel, R.string.drawer_legal, LegalRoute(0)),
    AYUDA(Icons.AutoMirrored.Outlined.HelpOutline, R.string.drawer_help, AyudaRoute),
    AJUSTES(Icons.Outlined.Settings, R.string.drawer_settings, AjustesRoute),
    CREDITOS(Icons.Outlined.Info, R.string.credits_title, CreditosRoute),
}

/**
 * Panel de navegación (Navigation Drawer, Material 3): encabezado con la marca y
 * el usuario, las secciones de la barra inferior y las pantallas secundarias.
 */
@Composable
fun MapitaDrawerContent(
    sesion: SesionActiva,
    secciones: List<TopLevelDestination>,
    seccionActual: TopLevelDestination?,
    onSeccion: (TopLevelDestination) -> Unit,
    onDestino: (Any) -> Unit,
) {
    ModalDrawerSheet {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Column(
                Modifier.fillMaxWidth().background(MapitaTheme.colors.brandDeep).statusBarsPadding().padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                MapitaLogo(variant = MapitaLogoVariant.Wordmark, maxWidth = Sizing.IllustrationSize)
                Text(
                    sesion.usuario?.nombre ?: stringResource(R.string.drawer_guest),
                    style = MaterialTheme.typography.titleMedium,
                    color = MapitaTheme.colors.onBrand,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(sesion.rol.etiqueta), style = MaterialTheme.typography.bodySmall, color = MapitaTheme.colors.brandMint)
            }
            Spacer(Modifier.height(Spacing.sm))
            Titulo(stringResource(R.string.drawer_sections))
            secciones.forEach { d ->
                NavigationDrawerItem(
                    label = { Text(stringResource(d.label)) },
                    icon = { Icon(if (d == seccionActual) d.selectedIcon else d.icon, contentDescription = null) },
                    selected = d == seccionActual,
                    onClick = { onSeccion(d) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
            }
            HorizontalDivider(Modifier.padding(vertical = Spacing.sm, horizontal = Spacing.lg))
            Titulo(stringResource(R.string.drawer_more))
            DestinoMenu.entries.forEach { d ->
                NavigationDrawerItem(
                    label = { Text(stringResource(d.label)) },
                    icon = { Icon(d.icon, contentDescription = null) },
                    selected = false,
                    onClick = { onDestino(d.route) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
            }
            Text(
                "mapITA ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MapitaTheme.colors.textSecondary,
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}

@Composable
private fun Titulo(texto: String) = Text(
    texto,
    style = MaterialTheme.typography.labelLarge,
    color = MapitaTheme.colors.textSecondary,
    modifier = Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.sm),
)

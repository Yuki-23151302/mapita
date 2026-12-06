package mx.edu.ita.mapita.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mx.edu.ita.mapita.R

/**
 * Acción que abre el panel de navegación (Navigation Drawer). La provee el contenedor
 * principal; las barras de las secciones sin «Regresar» muestran el ícono ☰.
 */
val LocalAbrirMenu = staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Barra superior estándar. El botón «Regresar» siempre aparece en la misma
 * posición (izquierda) en todas las pantallas secundarias; el título es el
 * encabezado (heading) de la pantalla para lectores de pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapitaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    CenterAlignedTopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            val abrirMenu = LocalAbrirMenu.current
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
            } else if (abrirMenu != null) {
                // Secciones principales: el ícono ☰ abre el panel de navegación (drawer).
                IconButton(onClick = abrirMenu) {
                    Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.drawer_open))
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.primary,
            navigationIconContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

/**
 * Destino de la barra inferior. La lista concreta por rol se define en la capa
 * de navegación; este componente solo sabe pintarla.
 *
 * @param locked el destino es visible pero requiere iniciar sesión (modo invitado).
 */
@Immutable
data class MapitaNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badgeCount: Int = 0,
    val locked: Boolean = false,
)

/**
 * Barra de navegación inferior (zona del pulgar) con 3 a 5 destinos.
 * Todas las entradas muestran ícono + etiqueta de texto (sin ambigüedad).
 * Respeta automáticamente el inset de la barra de navegación del sistema.
 */
@Composable
fun MapitaBottomBar(
    items: List<MapitaNavItem>,
    selectedRoute: String?,
    onSelect: (MapitaNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    require(items.size in 3..5) { "La barra inferior debe tener entre 3 y 5 destinos (Material Design)." }
    val scheme = MaterialTheme.colorScheme
    NavigationBar(modifier = modifier, containerColor = scheme.surface, tonalElevation = 3.dp) {
        items.forEach { item ->
            val selected = item.route == selectedRoute
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(item) },
                alwaysShowLabel = true,
                label = { Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                icon = {
                    BadgedBox(
                        badge = {
                            when {
                                item.locked -> Badge(containerColor = scheme.surfaceVariant) {
                                    Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.cd_requires_login))
                                }
                                item.badgeCount > 0 -> Badge {
                                    Text(if (item.badgeCount > 99) "99+" else "${item.badgeCount}")
                                }
                            }
                        },
                    ) {
                        Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null)
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = scheme.onPrimary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = scheme.primary,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}

/**
 * Riel de navegación lateral para teléfonos en horizontal o tabletas: los
 * mismos destinos (ícono + etiqueta) que [MapitaBottomBar].
 */
@Composable
fun MapitaNavRail(
    items: List<MapitaNavItem>,
    selectedRoute: String?,
    onSelect: (MapitaNavItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    NavigationRail(modifier = modifier, containerColor = scheme.surface) {
        items.forEach { item ->
            val selected = item.route == selectedRoute
            NavigationRailItem(
                selected = selected,
                onClick = { onSelect(item) },
                alwaysShowLabel = true,
                label = { Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                icon = {
                    BadgedBox(badge = {
                        if (item.locked) Badge(containerColor = scheme.surfaceVariant) { Icon(Icons.Filled.Lock, contentDescription = stringResource(R.string.cd_requires_login)) }
                    }) { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = null) }
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = scheme.onPrimary,
                    selectedTextColor = scheme.primary,
                    indicatorColor = scheme.primary,
                    unselectedIconColor = scheme.onSurfaceVariant,
                    unselectedTextColor = scheme.onSurfaceVariant,
                ),
            )
        }
    }
}

/**
 * Etiqueta de pestaña de una sola línea que reduce su tamaño solo si no cabe
 * (texto grande del sistema), en lugar de partirse en dos renglones.
 */
@Composable
fun MapitaTabLabel(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.titleSmall.copy(color = LocalContentColor.current),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = MaterialTheme.typography.titleSmall.fontSize),
    )
}

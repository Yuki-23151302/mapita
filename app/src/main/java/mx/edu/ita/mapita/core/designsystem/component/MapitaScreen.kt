package mx.edu.ita.mapita.core.designsystem.component

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme

/** Estado de conectividad disponible para cualquier pantalla (aviso «Sin conexión»). */
val LocalEnLinea = staticCompositionLocalOf { true }

/**
 * Plantilla de pantalla secundaria: barra superior con «Regresar» en la misma
 * posición siempre, aviso de sin conexión bajo la barra y snackbar para
 * confirmaciones. Los insets del sistema los aplica Scaffold.
 *
 * @param contentWindowInsets usar `WindowInsets(0)` cuando la pantalla vive
 *   dentro del contenedor con barra inferior (que ya consume el inset inferior).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapitaScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    floatingActionButton: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets(0),
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { MapitaTopBar(title = title, onBack = onBack, actions = actions) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = floatingActionButton,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = contentWindowInsets,
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            MapitaOfflineBanner(visible = !LocalEnLinea.current)
            content()
        }
    }
}

/**
 * Ajusta el color de los íconos de la barra de estado según el fondo de la
 * pantalla (claros sobre verde de marca, oscuros sobre fondos claros).
 */
@Composable
fun SystemBarsAppearance(darkBackground: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    // En modo oscuro todo fondo es oscuro: íconos claros.
    val oscuro = darkBackground || MapitaTheme.colors.isDark
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !oscuro
        controller.isAppearanceLightNavigationBars = !oscuro
    }
}

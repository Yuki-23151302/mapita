package mx.edu.ita.mapita

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import mx.edu.ita.mapita.data.repository.Preferencias
import mx.edu.ita.mapita.data.repository.TemaApp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.edu.ita.mapita.core.designsystem.component.LocalEnLinea
import mx.edu.ita.mapita.core.designsystem.theme.MapitaTheme
import mx.edu.ita.mapita.core.notifications.DestinoAviso
import mx.edu.ita.mapita.core.ui.mapitaViewModel
import mx.edu.ita.mapita.feature.main.MainScaffold
import mx.edu.ita.mapita.navigation.AuthNavHost

/**
 * Única actividad. Es AppCompatActivity para el idioma por app
 * (AppCompatDelegate.setApplicationLocales) y para BiometricPrompt (FragmentActivity).
 */
class MainActivity : AppCompatActivity() {

    private var appVm: AppViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Edge-to-edge: cada pantalla gestiona los WindowInsets (barra de estado y de navegación).
        enableEdgeToEdge()
        val container = (application as MapitaApp).container

        setContent {
            val appVm = mapitaViewModel { c, _ -> AppViewModel(c.sessionRepository, c.authRepository) }
            val destino by appVm.destino.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) {
                this@MainActivity.appVm = appVm
                appVm.abrirDesdeNotificacion(DestinoAviso.desde(intent))
            }
            val state by appVm.uiState.collectAsStateWithLifecycle()
            val enLinea by container.connectivity.enLinea.collectAsStateWithLifecycle()
            val prefs by container.settingsRepository.preferencias.collectAsStateWithLifecycle(Preferencias())
            val oscuro = when (prefs.tema) {
                TemaApp.SISTEMA -> isSystemInDarkTheme()
                TemaApp.CLARO -> false
                TemaApp.OSCURO -> true
            }
            // El splash del sistema permanece mientras se lee la sesión guardada.
            splash.setKeepOnScreenCondition { appVm.uiState.value is AppUiState.Cargando }

            MapitaTheme(darkTheme = oscuro) {
                CompositionLocalProvider(LocalEnLinea provides enLinea) {
                    // Bifurcación por rol: acceso ↔ app principal, con transición suave.
                    AnimatedContent(
                        targetState = state,
                        // Solo se anima al cambiar de flujo o de usuario; no al refrescar sus datos.
                        contentKey = { s -> if (s is AppUiState.Principal) "principal:${s.sesion.usuario?.id}" else s::class },
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "app",
                    ) { s ->
                        when (s) {
                            AppUiState.Cargando -> Unit
                            is AppUiState.Acceso -> AuthNavHost(
                                mostrarOnboarding = s.mostrarOnboarding,
                                onOnboardingTerminado = appVm::terminarOnboarding,
                            )
                            is AppUiState.Principal -> MainScaffold(
                                sesion = s.sesion,
                                onCerrarSesion = appVm::cerrarSesion,
                                onIniciarSesion = appVm::cerrarSesion,
                                destino = destino,
                                onDestinoAtendido = appVm::destinoAtendido,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appVm?.abrirDesdeNotificacion(DestinoAviso.desde(intent))
    }
}

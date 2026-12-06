package mx.edu.ita.mapita.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import mx.edu.ita.mapita.feature.auth.login.LoginScreen
import mx.edu.ita.mapita.feature.auth.register.RegisterScreen
import mx.edu.ita.mapita.feature.legal.LegalScreen
import mx.edu.ita.mapita.feature.auth.onboarding.OnboardingScreen
import mx.edu.ita.mapita.feature.auth.recover.RecoverConfirmationScreen
import mx.edu.ita.mapita.feature.auth.recover.RecoverPasswordScreen

private const val DURACION_MS = 280

/**
 * Flujo de acceso: Onboarding (solo primera vez) → Iniciar Sesión →
 * Recuperar contraseña → Confirmación, o Crear cuenta → Términos. Al iniciar sesión o entrar como
 * invitado, [mx.edu.ita.mapita.AppViewModel] cambia a la app principal.
 */
@Composable
fun AuthNavHost(
    mostrarOnboarding: Boolean,
    onOnboardingTerminado: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = if (mostrarOnboarding) OnboardingRoute else LoginRoute,
        modifier = modifier,
        enterTransition = { fadeIn(tween(DURACION_MS)) + slideIntoContainer(SlideDirection.Start, tween(DURACION_MS)) },
        exitTransition = { fadeOut(tween(DURACION_MS)) },
        popEnterTransition = { fadeIn(tween(DURACION_MS)) },
        popExitTransition = { fadeOut(tween(DURACION_MS)) + slideOutOfContainer(SlideDirection.End, tween(DURACION_MS)) },
    ) {
        composable<OnboardingRoute> {
            OnboardingScreen(onFinish = {
                onOnboardingTerminado()
                nav.navigate(LoginRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
            })
        }
        composable<LoginRoute> {
            LoginScreen(
                onForgotPassword = { nav.navigate(RecuperarRoute) { launchSingleTop = true } },
                onRegister = { nav.navigate(RegistroRoute) { launchSingleTop = true } },
            )
        }
        composable<RegistroRoute> {
            RegisterScreen(onBack = { nav.popBackStack() }, onVerTerminos = { nav.navigate(LegalRoute(0)) { launchSingleTop = true } })
        }
        composable<LegalRoute> { entry ->
            LegalScreen(inicial = entry.toRoute<LegalRoute>().pestana, onBack = { nav.popBackStack() }, onAyudaCompleta = null)
        }
        composable<RecuperarRoute> {
            RecoverPasswordScreen(
                onBack = { nav.popBackStack() },
                onSent = { correo ->
                    nav.navigate(RecuperarConfirmacionRoute(correo)) { popUpTo<RecuperarRoute> { inclusive = true } }
                },
            )
        }
        composable<RecuperarConfirmacionRoute> { entry ->
            RecoverConfirmationScreen(
                correo = entry.toRoute<RecuperarConfirmacionRoute>().correo,
                onBackToLogin = { nav.popBackStack(LoginRoute, inclusive = false) },
            )
        }
    }
}

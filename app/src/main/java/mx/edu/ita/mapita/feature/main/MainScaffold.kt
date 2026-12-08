package mx.edu.ita.mapita.feature.main

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import mx.edu.ita.mapita.core.model.Rol
import mx.edu.ita.mapita.core.model.Permiso
import mx.edu.ita.mapita.core.model.tiene
import mx.edu.ita.mapita.core.notifications.DestinoAviso
import mx.edu.ita.mapita.feature.clases.student.ExcuseFormScreen
import mx.edu.ita.mapita.feature.clases.student.RoomChangeOverlay
import mx.edu.ita.mapita.feature.clases.student.StudentClassesScreen
import mx.edu.ita.mapita.feature.events.EventDetailScreen
import mx.edu.ita.mapita.feature.events.EventsScreen
import mx.edu.ita.mapita.feature.location.LocationScreen
import mx.edu.ita.mapita.navigation.EventoDetalleRoute
import mx.edu.ita.mapita.navigation.JustificanteNuevoRoute
import mx.edu.ita.mapita.navigation.PaseListaRoute
import mx.edu.ita.mapita.navigation.AjustesRoute
import mx.edu.ita.mapita.navigation.BusquedaRoute
import mx.edu.ita.mapita.feature.search.SearchScreen
import mx.edu.ita.mapita.navigation.AyudaRoute
import mx.edu.ita.mapita.feature.settings.SettingsScreen
import mx.edu.ita.mapita.feature.settings.SupportScreen
import mx.edu.ita.mapita.navigation.EventoFormRoute
import mx.edu.ita.mapita.navigation.EventosAdminRoute
import mx.edu.ita.mapita.navigation.MapaAdminRoute
import mx.edu.ita.mapita.navigation.UsuarioEditarRoute
import mx.edu.ita.mapita.navigation.UsuariosAdminRoute
import mx.edu.ita.mapita.feature.admin.AdminDashboardScreen
import mx.edu.ita.mapita.feature.admin.AdminEventsScreen
import mx.edu.ita.mapita.feature.admin.EventFormScreen
import mx.edu.ita.mapita.feature.admin.MapAdminScreen
import mx.edu.ita.mapita.feature.admin.UserEditScreen
import mx.edu.ita.mapita.feature.admin.UsersScreen
import mx.edu.ita.mapita.navigation.ReporteDetalleRoute
import mx.edu.ita.mapita.navigation.ReporteNuevoRoute
import mx.edu.ita.mapita.feature.reports.ReportDetailScreen
import mx.edu.ita.mapita.feature.reports.ReportFormScreen
import mx.edu.ita.mapita.feature.reports.ReportsScreen
import mx.edu.ita.mapita.feature.clases.teacher.AttendanceScreen
import mx.edu.ita.mapita.feature.clases.teacher.TeacherClassesScreen
import java.time.LocalDate
import mx.edu.ita.mapita.navigation.UbicacionRoute
import mx.edu.ita.mapita.R
import mx.edu.ita.mapita.SesionActiva
import mx.edu.ita.mapita.core.designsystem.component.MapitaBottomBar
import mx.edu.ita.mapita.core.designsystem.component.MapitaNavRail
import mx.edu.ita.mapita.core.designsystem.component.MapitaNavItem
import mx.edu.ita.mapita.core.designsystem.component.SystemBarsAppearance
import mx.edu.ita.mapita.feature.home.HomeScreen
import mx.edu.ita.mapita.feature.profile.ProfileScreen
import mx.edu.ita.mapita.navigation.ClasesRoute
import mx.edu.ita.mapita.navigation.EventosRoute
import mx.edu.ita.mapita.navigation.InicioRoute
import mx.edu.ita.mapita.navigation.PanelRoute
import mx.edu.ita.mapita.navigation.PerfilRoute
import mx.edu.ita.mapita.navigation.ReportesRoute
import mx.edu.ita.mapita.navigation.TopLevelDestination
import mx.edu.ita.mapita.navigation.ContactoRoute
import mx.edu.ita.mapita.navigation.CreditosRoute
import mx.edu.ita.mapita.feature.creditos.CreditosScreen
import mx.edu.ita.mapita.navigation.EstadisticasRoute
import mx.edu.ita.mapita.navigation.LegalRoute
import mx.edu.ita.mapita.navigation.MapaRoute
import mx.edu.ita.mapita.feature.mapa.DestinoMapa
import mx.edu.ita.mapita.navigation.ValorarRoute
import mx.edu.ita.mapita.feature.contact.ContactScreen
import mx.edu.ita.mapita.feature.legal.LegalScreen
import mx.edu.ita.mapita.feature.rate.RateAppScreen
import mx.edu.ita.mapita.feature.stats.StatsScreen
import mx.edu.ita.mapita.core.designsystem.component.LocalAbrirMenu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Contenedor de la app autenticada (o invitado): barra inferior según el rol
 * y un NavHost por sección. Cada sección conserva su estado al cambiar de
 * pestaña (saveState/restoreState).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    sesion: SesionActiva,
    onCerrarSesion: () -> Unit,
    onIniciarSesion: () -> Unit,
    destino: DestinoAviso? = null,
    onDestinoAtendido: () -> Unit = {},
) {
    SystemBarsAppearance(darkBackground = false)
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val destinos = remember(sesion.rol) { TopLevelDestination.para(sesion.rol) }

    // Apertura desde una notificación (el aviso de cambio de salón aparece solo en Inicio).
    LaunchedEffect(destino) {
        when (destino) {
            is DestinoAviso.Reporte -> nav.navigate(ReporteDetalleRoute(destino.id)) { launchSingleTop = true }
            DestinoAviso.Inicio -> nav.navigate(InicioRoute) { popUpTo(nav.graph.findStartDestination().id); launchSingleTop = true }
            null -> return@LaunchedEffect
        }
        onDestinoAtendido()
    }

    val items = destinos.map { d ->
        MapitaNavItem(
            route = d.name,
            label = stringResource(d.label),
            icon = d.icon,
            selectedIcon = d.selectedIcon,
            locked = d.bloqueadaPara(sesion.rol),
        )
    }
    val actual = destinos.firstOrNull { d ->
        backStack?.destination?.hierarchy?.any { it.hasRoute(d.route::class) } == true
    }

    val irA: (MapitaNavItem) -> Unit = { item ->
        val destino = TopLevelDestination.valueOf(item.route)
        nav.navigate(destino.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // Panel de navegación (drawer): se abre con ☰ en las secciones principales.
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val abrirMenu: () -> Unit = { scope.launch { drawer.open() } }
    val irDesdeMenu: (Any) -> Unit = { ruta -> scope.launch { drawer.close() }; nav.navigate(ruta) { launchSingleTop = true } }

    // Teléfono en horizontal (poca altura): la navegación pasa a un riel lateral
    // para dejar el alto disponible al contenido (Material: layouts adaptativos).
    val alturaCompacta = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 480.dp
    val mostrarNavegacion = actual != null

    ModalNavigationDrawer(
        drawerState = drawer,
        // Solo se desliza desde las secciones principales; en las internas manda «Regresar».
        gesturesEnabled = drawer.isOpen || mostrarNavegacion,
        drawerContent = {
            MapitaDrawerContent(
                sesion = sesion,
                secciones = destinos,
                seccionActual = actual,
                onSeccion = { d -> scope.launch { drawer.close() }; irA(items.first { it.route == d.name }) },
                onDestino = irDesdeMenu,
            )
        },
    ) {
    CompositionLocalProvider(LocalAbrirMenu provides abrirMenu) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Solo en las secciones principales; las pantallas internas usan «Regresar».
            if (mostrarNavegacion && !alturaCompacta) {
                MapitaBottomBar(items = items, selectedRoute = actual.name, onSelect = irA)
            }
        },
        // Las pantallas internas aplican el inset superior; aquí solo el inferior (barra).
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { inner ->
      Row(Modifier.padding(inner).fillMaxSize()) {
        if (mostrarNavegacion && alturaCompacta) {
            MapitaNavRail(items = items, selectedRoute = actual.name, onSelect = irA)
        }
        NavHost(
            navController = nav,
            startDestination = InicioRoute,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
        ) {
            val verUbicacion: (String, String?) -> Unit = { edificio, salon ->
                nav.navigate(UbicacionRoute(edificio, salon)) { launchSingleTop = true }
            }
            val alumnoId = sesion.usuario?.id.takeIf { sesion.rol == Rol.ALUMNO }

            // ── Nivel 1: secciones de la barra inferior ──
            composable<InicioRoute> {
                HomeScreen(
                    sesion = sesion,
                    onVerSalon = verUbicacion,
                    onBuscar = { nav.navigate(BusquedaRoute) { launchSingleTop = true } },
                    onAjustes = { nav.navigate(AjustesRoute) { launchSingleTop = true } },
                    onMapa = { nav.navigate(MapaRoute()) { launchSingleTop = true } },
                )
            }
            composable<PanelRoute> {
                if (sesion.rol == Rol.ADMINISTRADOR) {
                    AdminDashboardScreen(
                        onVerReportes = {
                            nav.navigate(ReportesRoute) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onUsuarios = { nav.navigate(UsuariosAdminRoute) { launchSingleTop = true } },
                        onEventos = { nav.navigate(EventosAdminRoute) { launchSingleTop = true } },
                        onMapa = { nav.navigate(MapaAdminRoute) { launchSingleTop = true } },
                    )
                } else {
                    LoginRequiredScreen(TopLevelDestination.PANEL, onIniciarSesion)
                }
            }
            composable<ReportesRoute> {
                if (TopLevelDestination.REPORTES.bloqueadaPara(sesion.rol)) {
                    LoginRequiredScreen(TopLevelDestination.REPORTES, onIniciarSesion)
                } else if (sesion.usuario != null) {
                    ReportsScreen(
                        usuarioId = sesion.usuario.id,
                        esAdministrador = sesion.rol == Rol.ADMINISTRADOR,
                        onNuevo = { nav.navigate(ReporteNuevoRoute) { launchSingleTop = true } },
                        onVer = { nav.navigate(ReporteDetalleRoute(it)) { launchSingleTop = true } },
                    )
                }
            }
            composable<ClasesRoute> {
                when {
                    TopLevelDestination.CLASES.bloqueadaPara(sesion.rol) -> LoginRequiredScreen(TopLevelDestination.CLASES, onIniciarSesion)
                    alumnoId != null -> StudentClassesScreen(
                        alumnoId = alumnoId,
                        onVerSalon = verUbicacion,
                        onNuevoJustificante = { nav.navigate(JustificanteNuevoRoute) { launchSingleTop = true } },
                    )
                    sesion.rol == Rol.MAESTRO && sesion.usuario != null -> TeacherClassesScreen(
                        docenteId = sesion.usuario.id,
                        onPaseDeLista = { clase, fecha -> nav.navigate(PaseListaRoute(clase, fecha.toEpochDay())) { launchSingleTop = true } },
                        onVerSalon = verUbicacion,
                    )
                    else -> ComingSoonScreen(TopLevelDestination.CLASES)
                }
            }
            composable<EventosRoute> {
                EventsScreen(
                    onVerDetalle = { nav.navigate(EventoDetalleRoute(it)) { launchSingleTop = true } },
                    // El formulario solo está registrado para el administrador (ver bloque de administración).
                    onNuevo = if (sesion.rol.tiene(Permiso.GESTIONAR_EVENTOS)) {
                        { nav.navigate(EventoFormRoute()) { launchSingleTop = true } }
                    } else null,
                )
            }
            composable<PerfilRoute> {
                ProfileScreen(
                    sesion = sesion,
                    onCerrarSesion = onCerrarSesion,
                    onIniciarSesion = onIniciarSesion,
                    onAjustes = { nav.navigate(AjustesRoute) { launchSingleTop = true } },
                    onAyuda = { nav.navigate(AyudaRoute) { launchSingleTop = true } },
                    onDestino = { nav.navigate(it) { launchSingleTop = true } },
                )
            }

            // ── Niveles 2–3 ──
            composable<UbicacionRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                val r = entry.toRoute<UbicacionRoute>()
                LocationScreen(
                    edificioId = r.edificioId, salonId = r.salonId, onBack = { nav.popBackStack() },
                    onComoLlegar = { edificio, salon -> nav.navigate(MapaRoute(edificio, salon)) { launchSingleTop = true } },
                )
            }
            composable<EventoDetalleRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                EventDetailScreen(
                    eventoId = entry.toRoute<EventoDetalleRoute>().eventoId,
                    onBack = { nav.popBackStack() },
                    onComoLlegar = { e ->
                        if (e.elementoId != null) nav.navigate(MapaRoute(elementoId = e.elementoId, conRuta = true)) { launchSingleTop = true }
                        else verUbicacion(e.edificioId, null)
                    },
                )
            }
            composable<PaseListaRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                val r = entry.toRoute<PaseListaRoute>()
                AttendanceScreen(claseId = r.claseId, fecha = LocalDate.ofEpochDay(r.fechaEpochDay), onBack = { nav.popBackStack() })
            }
            composable<ReporteNuevoRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                sesion.usuario?.let { u ->
                    ReportFormScreen(
                        usuarioId = u.id,
                        onBack = { nav.popBackStack() },
                        onVerReporte = { id ->
                            nav.navigate(ReporteDetalleRoute(id)) { popUpTo<ReporteNuevoRoute> { inclusive = true } }
                        },
                    )
                }
            }
            composable<ReporteDetalleRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                ReportDetailScreen(
                    reporteId = entry.toRoute<ReporteDetalleRoute>().reporteId,
                    usuarioId = sesion.usuario?.id,
                    esAdministrador = sesion.rol == Rol.ADMINISTRADOR,
                    onBack = { nav.popBackStack() },
                    onVerUbicacion = { verUbicacion(it, null) },
                )
            }
            // Administración: solo se registran para el administrador (control de acceso por rol).
            if (sesion.rol == Rol.ADMINISTRADOR) {
                composable<UsuariosAdminRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                    UsersScreen(onBack = { nav.popBackStack() }, onEditar = { nav.navigate(UsuarioEditarRoute(it)) })
                }
                composable<UsuarioEditarRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                    UserEditScreen(usuarioId = entry.toRoute<UsuarioEditarRoute>().usuarioId, onBack = { nav.popBackStack() })
                }
                composable<EventosAdminRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                    AdminEventsScreen(
                        onBack = { nav.popBackStack() },
                        onNuevo = { nav.navigate(EventoFormRoute()) },
                        onEditar = { nav.navigate(EventoFormRoute(it)) },
                    )
                }
                composable<EventoFormRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                    EventFormScreen(eventoId = entry.toRoute<EventoFormRoute>().eventoId, onBack = { nav.popBackStack() })
                }
                composable<MapaAdminRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                    MapAdminScreen(onBack = { nav.popBackStack() })
                }
            }
            composable<BusquedaRoute>(enterTransition = { fadeIn(tween(200)) }, popExitTransition = { fadeOut(tween(200)) }) {
                SearchScreen(
                    usuarioId = sesion.usuario?.id,
                    rol = sesion.rol,
                    onBack = { nav.popBackStack() },
                    onElegir = { edificio, salon ->
                        nav.navigate(UbicacionRoute(edificio, salon)) { popUpTo<BusquedaRoute> { inclusive = false } }
                    },
                    onElegirLugar = { id -> nav.navigate(MapaRoute(elementoId = id)) { popUpTo<BusquedaRoute> { inclusive = false } } },
                )
            }
            composable<AjustesRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                SettingsScreen(rol = sesion.rol, usuarioId = sesion.usuario?.id, onBack = { nav.popBackStack() })
            }
            composable<AyudaRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                SupportScreen(onBack = { nav.popBackStack() }, onContacto = { nav.navigate(ContactoRoute) { launchSingleTop = true } })
            }
            composable<ContactoRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                ContactScreen(onBack = { nav.popBackStack() })
            }
            composable<ValorarRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                RateAppScreen(rol = sesion.rol, usuarioId = sesion.usuario?.id, onBack = { nav.popBackStack() })
            }
            composable<CreditosRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                CreditosScreen(onBack = { nav.popBackStack() })
            }
            composable<EstadisticasRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                StatsScreen(alumnoId = alumnoId, onBack = { nav.popBackStack() })
            }
            composable<LegalRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                LegalScreen(
                    inicial = entry.toRoute<LegalRoute>().pestana,
                    onBack = { nav.popBackStack() },
                    onAyudaCompleta = { nav.navigate(AyudaRoute) { launchSingleTop = true } },
                )
            }
            composable<MapaRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) { entry ->
                val r = entry.toRoute<MapaRoute>()
                MapaCampusScreen(
                    onBack = { nav.popBackStack() },
                    onBuscar = { nav.navigate(BusquedaRoute) { launchSingleTop = true } },
                    destino = when {
                        r.elementoId != null -> DestinoMapa(elementoId = r.elementoId, conRuta = r.conRuta)
                        r.edificioId != null -> DestinoMapa(r.edificioId, r.salonNombre)
                        else -> null
                    },
                )
            }
            composable<JustificanteNuevoRoute>(enterTransition = { slideIn() }, popExitTransition = { slideOut() }) {
                if (alumnoId != null) ExcuseFormScreen(alumnoId = alumnoId, onBack = { nav.popBackStack() })
            }
        }
      }
    }

    }
    }

    // Aviso global de cambio de salón (overlay sobre cualquier sección del alumno).
    sesion.usuario?.id?.takeIf { sesion.rol == Rol.ALUMNO }?.let { id ->
        RoomChangeOverlay(alumnoId = id, onTrazarRuta = { edificio, salon -> nav.navigate(UbicacionRoute(edificio, salon)) })
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideIn(): EnterTransition =
    fadeIn(tween(250)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(250))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideOut(): ExitTransition =
    fadeOut(tween(250)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(250))

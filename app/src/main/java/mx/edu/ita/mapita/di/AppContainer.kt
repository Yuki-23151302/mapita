package mx.edu.ita.mapita.di

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import mx.edu.ita.mapita.core.network.ConnectivityObserver
import mx.edu.ita.mapita.data.local.MapitaDatabase
import mx.edu.ita.mapita.core.storage.FotoStorage
import mx.edu.ita.mapita.core.map.MapFileStorage
import mx.edu.ita.mapita.core.notifications.MapitaNotifier
import mx.edu.ita.mapita.core.notifications.NotificationWatcher
import mx.edu.ita.mapita.data.repository.AcademicRepository
import mx.edu.ita.mapita.data.repository.AdminRepository
import mx.edu.ita.mapita.data.repository.AuthRepository
import mx.edu.ita.mapita.data.repository.CampusRepository
import mx.edu.ita.mapita.data.repository.EventRepository
import mx.edu.ita.mapita.data.repository.LocalAuthRepository
import mx.edu.ita.mapita.data.repository.ReportRepository
import mx.edu.ita.mapita.data.repository.SearchRepository
import mx.edu.ita.mapita.data.repository.SessionRepository
import mx.edu.ita.mapita.data.repository.SettingsRepository
import mx.edu.ita.mapita.data.repository.TeacherRepository
import mx.edu.ita.mapita.data.seed.DatabaseSeeder
import mx.edu.ita.mapita.data.remote.FirebaseReportUploader
import mx.edu.ita.mapita.data.remote.MapitaMessagingService
import mx.edu.ita.mapita.data.repository.SinServidor
import com.google.firebase.FirebaseApp

/**
 * Contenedor de dependencias manual (una instancia por proceso).
 * Al conectar Firebase solo cambian las implementaciones que se crean aquí.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Alcance de la aplicación para trabajo que no debe cancelarse al cambiar de pantalla. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: MapitaDatabase by lazy { MapitaDatabase.crear(appContext) }
    val seeder: DatabaseSeeder by lazy { DatabaseSeeder(database) }
    val connectivity: ConnectivityObserver by lazy { ConnectivityObserver(appContext, applicationScope) }
    val sessionRepository: SessionRepository by lazy { SessionRepository(appContext) }
    /** Se completa cuando la base local tiene datos (primera ejecución: siembra de prueba). */
    val datosListos: Deferred<Unit> = applicationScope.async { seeder.sembrarSiVacia() }

    val authRepository: AuthRepository by lazy {
        LocalAuthRepository(
            usuarioDao = database.usuarioDao(),
            esperarDatos = { datosListos.await() },
            hayConexion = { connectivity.estadoActual() },
        )
    }
    val academicRepository by lazy { AcademicRepository(database.academicoDao(), database.usuarioDao()) }
    val campusRepository by lazy { CampusRepository(database.campusDao()) }
    val eventRepository by lazy { EventRepository(database.eventoDao()) }
    val fotoStorage by lazy { FotoStorage(appContext) }
    val teacherRepository by lazy { TeacherRepository(database) }
    val reportRepository by lazy {
        // Con google-services.json los reportes se suben a Firebase; sin él quedan solo en el teléfono.
        val firebase = FirebaseApp.getApps(appContext).isNotEmpty()
        ReportRepository(database, if (firebase) FirebaseReportUploader() else SinServidor)
    }
    val adminRepository by lazy { AdminRepository(database) }
    val mapFileStorage by lazy { MapFileStorage(appContext) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val searchRepository by lazy { SearchRepository(appContext) }
    val notifier by lazy { MapitaNotifier(appContext) }

    init {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) MapitaMessagingService.suscribir()
        // Al recuperar la conexión se suben los reportes creados sin internet.
        applicationScope.launch {
            datosListos.await()
            connectivity.enLinea.filter { it }.collect { reportRepository.sincronizarPendientes() }
        }
        // Avisos locales para el usuario con sesión (complementan a los avisos remotos de FCM).
        applicationScope.launch {
            datosListos.await()
            NotificationWatcher(sessionRepository, authRepository, academicRepository, reportRepository, eventRepository, settingsRepository, notifier)
                .iniciar(applicationScope)
        }
    }
}

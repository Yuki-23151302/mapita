package mx.edu.ita.mapita.di

import mx.edu.ita.mapita.core.notifications.ProgramadorRecordatorios
import mx.edu.ita.mapita.core.notifications.AlarmasDeClase
import mx.edu.ita.mapita.data.remote.firestore.FirestoreCollection
import mx.edu.ita.mapita.data.remote.firestore.MapaCampusDto
import mx.edu.ita.mapita.core.map.PublicadorMapa
import mx.edu.ita.mapita.data.remote.FirebaseSesion
import mx.edu.ita.mapita.data.remote.FirestoreAcademico
import mx.edu.ita.mapita.data.repository.NubeAcademica
import mx.edu.ita.mapita.data.repository.SincronizacionNube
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
import mx.edu.ita.mapita.data.remote.firestore.FirestoreRemoto
import mx.edu.ita.mapita.data.repository.EventCloudSync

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
    val sessionRepository: SessionRepository by lazy { SessionRepository(appContext) { FirebaseSesion.salir() } }
    /** Se completa cuando la base local tiene datos (primera ejecución: siembra de prueba). */
    val datosListos: Deferred<Unit> = applicationScope.async { seeder.sembrarSiVacia() }

    val authRepository: AuthRepository by lazy {
        LocalAuthRepository(
            usuarioDao = database.usuarioDao(),
            esperarDatos = { datosListos.await() },
            hayConexion = { connectivity.estadoActual() },
            nube = if (firebase) FirebaseSesion else null,
        )
    }
    val academicRepository by lazy {
        AcademicRepository(database.academicoDao(), database.usuarioDao(), nubeAcademica, hayConexion = { connectivity.estadoActual() })
    }
    val campusRepository by lazy { CampusRepository(database.campusDao()) }
    /** Cloud Firestore disponible (la app se compiló con google-services.json). */
    private val firebase = FirebaseApp.getApps(appContext).isNotEmpty()
    /** Clases, asistencias y códigos QR en Firestore (null sin google-services.json). */
    private val nubeAcademica: NubeAcademica? by lazy { if (firebase) FirestoreAcademico(applicationScope) else null }
    val eventCloudSync by lazy {
        if (firebase) EventCloudSync(appContext, database.eventoDao(), FirestoreRemoto.eventos, applicationScope) { database.reporteDao().existeEdificio(it) > 0 } else null
    }
    val eventRepository by lazy { EventRepository(database.eventoDao(), eventCloudSync) }
    val fotoStorage by lazy { FotoStorage(appContext) }
    val teacherRepository by lazy { TeacherRepository(database, nubeAcademica, hayConexion = { connectivity.estadoActual() }) }
    val reportRepository by lazy {
        // Con google-services.json los reportes se suben a Firestore; sin él quedan solo en el teléfono.
        ReportRepository(database, if (firebase) FirebaseReportUploader(database.usuarioDao()) else SinServidor)
    }
    val adminRepository by lazy { AdminRepository(database, eventCloudSync) }
    /** El mapa que sube el administrador se publica en Firestore (`mapa/campus`) para todos los perfiles. */
    val mapFileStorage by lazy {
        MapFileStorage(
            appContext,
            publicador = if (!firebase) null else PublicadorMapa { texto, version, elementos ->
                val correo = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email }.getOrNull()
                FirestoreRemoto.mapa.guardar(MapaCampusDto.ID, MapaCampusDto(texto, version, correo, elementos)) ==
                    FirestoreCollection.Resultado.CONFIRMADO
            },
        )
    }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val searchRepository by lazy { SearchRepository(appContext) }
    val notifier by lazy { MapitaNotifier(appContext) }
    val alarmasDeClase by lazy { AlarmasDeClase(appContext) }
    /** Recordatorio exacto N minutos antes de cada clase (alumno y maestro). */
    val programadorRecordatorios by lazy {
        ProgramadorRecordatorios(sessionRepository, authRepository, academicRepository, teacherRepository, settingsRepository, alarmasDeClase)
    }

    init {
        if (firebase) MapitaMessagingService.suscribir()
        // Escucha en tiempo real de Firestore (eventos, reportes, clases, asistencias) → Room.
        eventCloudSync?.let { eventos ->
            applicationScope.launch {
                datosListos.await()
                SincronizacionNube(database, sessionRepository, eventos, mapFileStorage, applicationScope).iniciar()
            }
        }
        // Cartelera de prueba: si todos los eventos ya pasaron, se vuelven a publicar con fechas próximas.
        applicationScope.launch {
            datosListos.await()
            seeder.asegurarEventosDePrueba().forEach { eventCloudSync?.publicar(it) }
        }
        // Al recuperar la conexión se suben los reportes creados sin internet.
        applicationScope.launch {
            datosListos.await()
            connectivity.enLinea.filter { it }.collect { reportRepository.sincronizarPendientes() }
        }
        applicationScope.launch {
            datosListos.await()
            programadorRecordatorios.iniciar(applicationScope)
        }
        // Avisos locales para el usuario con sesión (complementan a los avisos remotos de FCM).
        applicationScope.launch {
            datosListos.await()
            NotificationWatcher(sessionRepository, authRepository, academicRepository, reportRepository, eventRepository, settingsRepository, notifier)
                .iniciar(applicationScope)
        }
    }
}

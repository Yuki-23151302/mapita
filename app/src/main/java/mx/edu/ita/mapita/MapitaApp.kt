package mx.edu.ita.mapita

import mx.edu.ita.mapita.core.notifications.RecordatoriosWorker
import android.app.Application
import mx.edu.ita.mapita.di.AppContainer

/** Punto de entrada: crea el contenedor de dependencias (que siembra la base local). */
class MapitaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notifier.crearCanales()
        // Recordatorios de clase y sincronización con la nube aun con la app cerrada.
        RecordatoriosWorker.programar(this)
    }

}

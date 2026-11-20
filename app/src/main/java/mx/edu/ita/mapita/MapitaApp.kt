package mx.edu.ita.mapita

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
    }

}

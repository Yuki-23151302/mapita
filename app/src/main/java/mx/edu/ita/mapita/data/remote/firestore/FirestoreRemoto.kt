package mx.edu.ita.mapita.data.remote.firestore

/** Colecciones de Cloud Firestore que usa mapITA (ver docs/firebase/firestore.rules). */
object FirestoreRemoto {
    val eventos = FirestoreCollection("eventos", EventoDto.serializer())
    val reportes = FirestoreCollection("reportes", ReporteDto.serializer())
    val valoraciones = FirestoreCollection("valoraciones", ValoracionDto.serializer())
    val clases = FirestoreCollection("clases", ClaseNubeDto.serializer())
    val asistencias = FirestoreCollection("asistencias", AsistenciaDto.serializer())
    val sesionesLista = FirestoreCollection("sesiones_lista", SesionListaDto.serializer())
    val mapa = FirestoreCollection("mapa", MapaCampusDto.serializer())
}

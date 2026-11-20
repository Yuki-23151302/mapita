package mx.edu.ita.mapita.core.ui

import mx.edu.ita.mapita.core.designsystem.component.BadgeTone
import mx.edu.ita.mapita.core.model.EstadoAsistencia
import mx.edu.ita.mapita.core.model.EstadoClase
import mx.edu.ita.mapita.core.model.EstadoReporte
import mx.edu.ita.mapita.core.model.EstadoSolicitud
import mx.edu.ita.mapita.core.model.NivelAsistencia

/*
 * Correspondencia única estado → color semántico, para que cada estado se vea
 * igual en todas las pantallas (Figura 13: amarillo retardo/pendiente, verde
 * presente/resuelto, rojo ausente/error).
 */

val EstadoClase.tono: BadgeTone get() = when (this) {
    EstadoClase.PROGRAMADA -> BadgeTone.Neutral
    EstadoClase.EN_CURSO -> BadgeTone.Success
    EstadoClase.FINALIZADA -> BadgeTone.Brand
    EstadoClase.CANCELADA -> BadgeTone.Danger
}

val EstadoAsistencia.tono: BadgeTone get() = when (this) {
    EstadoAsistencia.PRESENTE -> BadgeTone.Success
    EstadoAsistencia.AUSENTE -> BadgeTone.Danger
    EstadoAsistencia.RETARDO -> BadgeTone.Warning
    EstadoAsistencia.JUSTIFICADO -> BadgeTone.Info
}

val EstadoSolicitud.tono: BadgeTone get() = when (this) {
    EstadoSolicitud.PENDIENTE -> BadgeTone.Gold
    EstadoSolicitud.APROBADO -> BadgeTone.Success
    EstadoSolicitud.RECHAZADO -> BadgeTone.Danger
}

val EstadoReporte.tono: BadgeTone get() = when (this) {
    EstadoReporte.PENDIENTE -> BadgeTone.Gold
    EstadoReporte.EN_REVISION -> BadgeTone.Info
    EstadoReporte.EN_REPARACION -> BadgeTone.Warning
    EstadoReporte.RESUELTO -> BadgeTone.Success
    EstadoReporte.RECHAZADO -> BadgeTone.Danger
}

val NivelAsistencia.tono: BadgeTone get() = when (this) {
    NivelAsistencia.BUENA -> BadgeTone.Success
    NivelAsistencia.EN_RIESGO -> BadgeTone.Warning
    NivelAsistencia.CRITICA -> BadgeTone.Danger
}

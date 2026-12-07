package mx.edu.ita.mapita.data.local

import mx.edu.ita.mapita.core.model.Clase
import mx.edu.ita.mapita.core.model.Edificio
import mx.edu.ita.mapita.core.model.Evento
import mx.edu.ita.mapita.core.model.Reporte
import mx.edu.ita.mapita.core.model.Salon
import mx.edu.ita.mapita.core.model.SeguimientoReporte
import mx.edu.ita.mapita.core.model.Usuario
import mx.edu.ita.mapita.data.local.dao.ClaseDetalleRow
import mx.edu.ita.mapita.data.local.dao.ReporteRow
import mx.edu.ita.mapita.data.local.entity.EdificioEntity
import mx.edu.ita.mapita.data.local.entity.EventoEntity
import mx.edu.ita.mapita.data.local.entity.SalonEntity
import mx.edu.ita.mapita.data.local.entity.SeguimientoReporteEntity
import mx.edu.ita.mapita.data.local.entity.UsuarioEntity

/* Traducción entidad (Room) → modelo de dominio. */

fun UsuarioEntity.toModel() = Usuario(id, numControl, nombre, correo, rol, activo, carrera)

fun EdificioEntity.toModel() = Edificio(id, nombre, categoria, pisos, horaApertura, horaCierre, abiertoManual, alias)

fun SalonEntity.toModel() = Salon(id, edificioId, nombre, piso)

fun ClaseDetalleRow.toModel() = Clase(
    id = id,
    materia = materia,
    grupo = grupo,
    docenteId = docenteId,
    docenteNombre = docenteNombre,
    salon = Salon(salonId, edificioId, salonNombre, salonPiso),
    edificioNombre = edificioNombre,
    diaSemana = diaSemana,
    horaInicio = horaInicio,
    horaFin = horaFin,
    estado = estado,
)

fun EventoEntity.toModel() = Evento(id, titulo, categoria, tipo, descripcion, edificioId, lugar, inicio, fin, imagen, elementoId)

fun SeguimientoReporteEntity.toModel() = SeguimientoReporte(estado, fecha, nota)

fun ReporteRow.toModel(seguimiento: List<SeguimientoReporte> = emptyList()) = Reporte(
    id = id,
    autorId = autorId,
    autorNombre = autorNombre,
    tipo = tipo,
    edificioId = edificioId,
    edificioNombre = edificioNombre,
    piso = piso,
    area = area,
    descripcion = descripcion,
    fotos = fotos,
    estado = estado,
    creadoEn = creadoEn,
    sincronizado = sincronizado,
    seguimiento = seguimiento,
)

package mx.edu.ita.mapita.navigation

import kotlinx.serialization.Serializable

/*
 * Rutas tipadas de la app (Navigation Compose + kotlinx.serialization).
 * Profundidad máxima de los flujos clave: sección (nivel 1) → lista/formulario
 * (nivel 2) → detalle (nivel 3).
 */

// ── Flujo de acceso ──
@Serializable data object OnboardingRoute
@Serializable data object LoginRoute
@Serializable data object RecuperarRoute
@Serializable data class RecuperarConfirmacionRoute(val correo: String)
@Serializable data object RegistroRoute
/** Términos y privacidad; `pestana`: 0 términos, 1 privacidad, 2 licencia, 3 ayuda. */
@Serializable data class LegalRoute(val pestana: Int = 0)

// ── Secciones de la barra inferior (nivel 1) ──
@Serializable data object InicioRoute
@Serializable data object PanelRoute
@Serializable data object ReportesRoute
@Serializable data object ClasesRoute
@Serializable data object EventosRoute
@Serializable data object PerfilRoute

// ── Pantallas internas (nivel 2–3) ──
/** Ficha de ubicación: destino de «Ver salón», «Trazar nueva ruta» y «Cómo Llegar». */
@Serializable data class UbicacionRoute(val edificioId: String, val salonId: String? = null)
@Serializable data class EventoDetalleRoute(val eventoId: String)
@Serializable data object JustificanteNuevoRoute
/** Pase de lista de una clase en una fecha (epoch day para serializar sin conversores). */
@Serializable data class PaseListaRoute(val claseId: String, val fechaEpochDay: Long)
@Serializable data object ReporteNuevoRoute
@Serializable data class ReporteDetalleRoute(val reporteId: String)

// ── Administración (desde el Panel) ──
@Serializable data object UsuariosAdminRoute
@Serializable data class UsuarioEditarRoute(val usuarioId: String)
@Serializable data object EventosAdminRoute
/** `eventoId == null` crea un evento nuevo. */
@Serializable data class EventoFormRoute(val eventoId: String? = null)
@Serializable data object MapaAdminRoute

// ── Perfil y menú lateral ──
@Serializable data object AjustesRoute
@Serializable data object AyudaRoute
@Serializable data object ContactoRoute
@Serializable data object ValorarRoute
/** Créditos del equipo de desarrollo. */
@Serializable data object CreditosRoute
@Serializable data object EstadisticasRoute
/**
 * Mapa 3D del campus. Con [edificioId] (id del catálogo, p. ej. «A-10») abre el plano de ese
 * edificio, ubica [salonNombre] si está dibujado y traza la ruta desde un acceso del plantel.
 *
 * Con [elementoId] (id del GeoJSON, desde el buscador) muestra ese lugar.
 */
@Serializable data class MapaRoute(val edificioId: String? = null, val salonNombre: String? = null, val elementoId: String? = null, val conRuta: Boolean = false)

/** Buscador de clases, salones y edificios (nivel 2). */
@Serializable data object BusquedaRoute

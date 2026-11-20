# mapITA – Evidencia por criterio de la rúbrica

Cada criterio indica **dónde se cumple en el código** y **cómo verificarlo en la app**.
Rutas relativas a `app/src/main/java/mx/edu/ita/mapita/`.

---

## 1. Jerarquía clara y adaptación móvil
| Evidencia | Dónde |
|---|---|
| Lo esencial de cada rol arriba: saludo (H1) + buscador; para el alumno, «Próximas Clases» | `feature/home/HomeScreen.kt` |
| Panel del administrador: indicadores primero, gestión al final | `feature/admin/AdminDashboardScreen.kt` |
| Área táctil mínima de **48 dp** como token y en todos los componentes | `core/designsystem/theme/Dimens.kt` (`Sizing.MinTouchTarget`) |
| Jerarquía tipográfica H1–H3 + cuerpo | `core/designsystem/theme/Type.kt` |
| Ancho máximo de contenido en tabletas/horizontal | `Sizing.ContentMaxWidth` (600 dp) |

## 2. Rotulado comprensible y microcopia
- Todos los destinos de la barra inferior llevan **ícono + etiqueta** (`alwaysShowLabel = true`): `core/designsystem/component/MapitaBars.kt`.
- Etiquetas del prototipo y del protocolo: «Cómo Llegar», «Ver salón», «Pase de lista», «Trazar nueva ruta», «Reportar falla».
- Títulos de pantalla = contenido (`MapitaTopBar`, marcado como *heading* para TalkBack).
- Mensajes de error que dicen qué hacer: «El número de control tiene 8 dígitos», «Describe la falla con al menos 10 caracteres».

## 3. Navegación predecible y ergonomía (zona del pulgar)
- **Bottom Navigation** con 5 destinos por rol (`navigation/TopLevelDestination.kt`); el administrador cambia «Clases» por «Panel».
- Pestañas en Clases (Horario · Resumen · Justificantes) y en Clases del maestro.
- Botón **Regresar** siempre arriba a la izquierda (`MapitaScreen`), y el botón «atrás» del sistema funciona igual.
- Acciones principales a ancho completo y abajo (formularios, diálogos).

## 4. Alineación estratégica y flujos de tarea
| Flujo | Taps desde el inicio | Profundidad |
|---|---|---|
| Entrar como invitado | 1 | 1 |
| Ver dónde es mi clase | Clases → Ver salón (2) | 2 |
| Atender cambio de salón | Trazar nueva ruta (1) | 2 |
| Reportar una falla | Reportes → Reportar falla → Enviar | 2 |
| Pasar lista | Clases → Pase de lista → Guardar | 2 |
| Atender reporte (admin) | Reportes → Ver → Aceptar | 2 |
| Editar usuario (admin) | Panel → Usuarios → Editar | **3** (máximo) |

Retroalimentación: indicadores de carga en botones, barra de progreso al subir fotos, contador «Registrados» en vivo, cronología del reporte, confirmaciones con snackbar/diálogo.

## 5. Escalabilidad y gestión del contenido
- Capas MVVM: `data/local` (Room) → `data/repository` → ViewModel → pantalla.
- Catálogos como **enums/tablas**, no texto fijo: categorías, tipos de incidencia, estados.
- Nuevos edificios desde la app (Administración del mapa) y mapa del campus **reemplazable** con GeoJSON validado (`core/map/CampusGeoJson.kt`).
- Listas con `LazyColumn` y filtros que crecen con los datos (eventos, reportes, usuarios).

## 6. Fluidez de los flujos e interacción realista
- Los 4 roles conectados de punta a punta; las secciones que el rol no puede usar muestran **por qué** y cómo resolverlo (no hay pantallas huérfanas): `feature/main/SectionStates.kt`.
- Transiciones entre pantallas (deslizar/desvanecer), splash animado del sistema.
- Overlays: aviso de **Cambio de salón**, confirmaciones de acciones destructivas, explicación de permisos.

## 7. Estructura y organización del proyecto
```
core/        designsystem (theme, component, catalog) · model · network · notifications · map · storage · security · ui
data/        local (entity, dao, Room) · repository · seed
feature/     auth · home · clases (student, teacher, common) · events · reports · admin · location · search · settings · profile · main
navigation/  rutas tipadas, barra por rol, host de acceso
```
Nombres de pantallas alineados a los frames de Figma (`Inicio de Sesión`, `Recuperar Contraseña`, `Cambio de Salón`, `Panel Admin`…).

## 8. Arquitectura de componentes y consistencia visual
- **Design tokens**: `Color.kt` (paleta de la Figura 13), `Type.kt`, `Dimens.kt` (espaciado, radios, tamaños).
- **Componentes maestros** reutilizados en todas las pantallas: `MapitaButton` (5 estilos), `MapitaTextField`, `MapitaSearchBar`, `MapitaCard`, `MapitaStatusBadge`, `MapitaTopBar`, `MapitaBottomBar`, `MapitaDialog`, estados vacíos/error/carga, filtros, campos de fecha/hora/foto.
- **Un solo mapa estado → color** (`core/ui/StatusTones.kt`): retardo/pendiente amarillo, presente/resuelto verde, ausente/error rojo, justificado azul.
- Catálogo vivo del sistema de diseño: `core/designsystem/catalog/DesignSystemCatalog.kt` (con *Preview*).

## 9. Layout adaptativo y áreas seguras
- *Edge-to-edge* con `WindowInsets` (barra de estado, navegación, teclado `imePadding`).
- **Teléfono en horizontal**: la barra inferior se convierte en riel lateral (`MapitaNavRail`) y los selectores se desplazan con la lista, para no perder alto útil.
- **Texto grande** (130 %): las pestañas reducen su letra antes de partirse (`MapitaTabLabel`); tarjetas y botones crecen sin recortes.
- Íconos de la barra de estado adaptados al fondo de cada pantalla (`SystemBarsAppearance`).
- Contenido centrado con ancho máximo en pantallas anchas; textos con `maxLines`/`ellipsis`.

## 10. Estados del sistema y casos borde
| Caso | Dónde verlo |
|---|---|
| Sin conexión (banner global, guardado local, envío diferido) | Todas las pantallas · Reportes «Pendiente de envío» |
| Permisos de ubicación/cámara/notificaciones: pendiente, denegado, bloqueado | Ajustes · Tomar foto |
| Formularios incompletos | Login, justificante, reporte, evento, usuario |
| Botones activos / deshabilitados / cargando | `MapitaButton` |
| Estados vacíos (sin clases, sin reportes, sin resultados, sin eventos) | Clases, Reportes, Búsqueda, Eventos |
| Errores (credenciales, cuenta desactivada, evento inexistente, GeoJSON inválido) | Login, detalle de evento, Administración del mapa |
| Control de acceso por rol | Invitado (candados), rutas de administración solo para el rol administrador |
| Salir con cambios sin guardar | Justificante, reporte, pase de lista, evento |

---

## Casos de prueba del protocolo (Tabla 8)
| Caso | Estado | Cómo se verificó |
|---|---|---|
| CP-01 Iniciar sesión alumno | ✅ | Emulador |
| CP-02 Contraseña incorrecta | ✅ | Emulador |
| CP-03 Invitado abre Clases | ✅ | Emulador + prueba unitaria |
| CP-04 Buscar «Edificio A» | ✅ sugerencias con piso y categoría (distancia/tiempo llegan con el mapa) | Prueba unitaria + emulador |
| CP-05 Trazar ruta | ⏳ Etapa 4 (requiere GeoJSON) | — |
| CP-06 A* vs. cálculo manual | ⏳ Etapa 4 | — |
| CP-07 Mapa en modo avión | ⏳ Etapa 4 (datos ya son locales) | — |
| CP-08 Maestro cambia salón → aviso | ✅ | Emulador |
| CP-09 Pase de lista y contador | ✅ | Emulador + prueba unitaria |
| CP-10 Reporte completo | ✅ | Emulador + prueba unitaria |
| CP-11 Reporte sin descripción | ✅ | Emulador + prueba unitaria |
| CP-12 Admin resuelve reporte | ✅ (aviso al autor: local; FCM pendiente) | Emulador |
| CP-13 Usuario desactivado | ✅ | Emulador |

---

## Calidad (Etapa 10)
- **Android Lint**: 0 errores; las advertencias se corrigieron salvo la sugerencia de subir el BOM de Compose a 2026.11.01, que exige el SDK 37.1 (no instalado).
- **31 pruebas unitarias** (RBAC, contraseñas, asistencia, pase de lista, reportes, validador GeoJSON, eventos, avisos, búsqueda).
- **Build de release** con R8: 3.5 MB (vs. 22 MB de depuración), probado en emulador sin cierres.

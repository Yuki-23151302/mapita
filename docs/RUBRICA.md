# mapITA – Evidencia por criterio de la rúbrica

Cada criterio indica **dónde se cumple en el código** y **cómo verificarlo en la app**.
Rutas relativas a `app/src/main/java/mx/edu/ita/mapita/`.

---

## Rúbrica DAPDM (nivel Excelente, 100–95)

| # | Criterio | Estado | Evidencia |
|---|---|---|---|
| 1 | Diseño visual Material Design, texto legible y sin errores | ✅ | Material 3 + tokens (`core/designsystem`), tema claro **y oscuro** (`theme/Theme.kt`), textos revisados en `res/values*/strings.xml` |
| 2a | Ícono propio | ✅ | `res/mipmap-anydpi/ic_launcher*.xml` (adaptativo, con versión monocromática) |
| 2b | 3 pantallas en horizontal | ✅ | Registro, Contacto y Estadísticas a **dos columnas**; riel lateral (`MapitaNavRail`) en todas las secciones |
| 2c | 3 idiomas | ✅ | Español (`values`), inglés (`values-en`), francés (`values-fr`); 680+ cadenas; fechas y pisos según idioma (`core/ui/Formatters.kt`) |
| 2d | Cambio de idioma desde menú desplegable | ✅ | Ajustes › Idioma (`ExposedDropdownMenu`) y ícono 🌐 de la barra superior (`core/ui/IdiomaMenu.kt`); usa *per-app language* de AndroidX (`core/ui/Idiomas.kt`), también en Ajustes de Android |
| 3a | Sigue la arquitectura de información | ✅ | Secciones por rol (`navigation/TopLevelDestination.kt`), flujos de 1–3 taps (tabla de la sección 4) |
| 3b | Drawer + Bottom Navigation + Tabs | ✅ | Drawer `feature/main/MapitaDrawer.kt` (☰ en la barra superior) · barra inferior por rol · pestañas en Clases y en Términos |
| 3c | Íconos de acción rápida en la Top App Bar | ✅ | Inicio: menú, buscar, idioma y ajustes (`feature/home/HomeScreen.kt`); ☰ en cada sección principal |
| 3d | Intents externos | ✅ | `core/ui/AppsExternas.kt`: correo, WhatsApp, llamada, SMS, web/Facebook, mapas (`geo:`), compartir; cámara y Ajustes del sistema |
| 4 | Mínimo 14 pantallas | ✅ (31) | Ver tabla «Pantallas» abajo |
| 5 | Login biométrico | ✅ | `core/security/Biometria.kt` (BiometricPrompt, huella/rostro); se activa en Ajustes › Seguridad y aparece en Inicio de sesión |
| 6a | Sin ANR | ✅ | Room/DataStore en corrutinas, Firestore con límite de 10 s fuera del hilo principal, listas *lazy* |
| 6b | Sin librerías de depuración en release | ✅ | Solo `debugImplementation` (tooling, test-manifest); release con R8 (`isMinifyEnabled = true`) |
| 6c | Funciona en la última versión de Android | ✅ | `compileSdk`/`targetSdk` 37, *edge-to-edge*, permisos en tiempo de ejecución |
| 7 | Base de datos NoSQL en la nube, JSON, CRUD | ✅ | **Cloud Firestore** (ver «Firestore» abajo) |
| 8 | Control de versiones GitHub + Android Studio | ⚠️ acción del equipo | https://github.com/Yuki-23151302/mapita.git — hacer *commit* y *push* desde Android Studio (Git › Commit / Push) |
| — | Mapa 2.5D y rutas | ⏳ **Pendiente — GeoJSON por entregar después** | Pantalla provisional `MapPlaceholderScreen`; módulo listo para recibir `campus_ita.geojson` (`core/map/`) |

### Pantallas (31)
Splash · Onboarding · Inicio de sesión · Registro · Recuperar contraseña · Inicio (dashboard por rol) ·
Panel del administrador · Mapa (provisional, *Pendiente — GeoJSON*) · Búsqueda · Ubicación del edificio ·
Clases del alumno · Solicitar justificante · Clases del maestro · Pase de lista · Eventos · Detalle de evento ·
Reportes · Reportar falla · Detalle del reporte · Perfil · Ajustes (idioma, tema, biometría) · Ayuda ·
**Contacto** (correo, WhatsApp, llamada, SMS, Facebook) · **Valorar la app** · **Términos / Privacidad / Licencia / Ayuda** ·
**Estadísticas** · Usuarios · Editar usuario · Administración del mapa · Gestión de eventos · Formulario de evento.

### Firebase Authentication + Cloud Firestore en tiempo real
| Pieza | Archivo |
|---|---|
| Dependencia | `app/build.gradle.kts` (`firebase-auth` y `firebase-firestore` con BoM) · `google-services.json` (no se sube a git) |
| Autenticación | `data/remote/FirebaseSesion.kt` (correo/contraseña, anónimo para invitado, restablecer contraseña) usado por `LocalAuthRepository` |
| Tiempo real | `data/repository/SincronizacionNube.kt`: `addSnapshotListener` → Room según el rol (eventos, reportes, clases, asistencias) |
| JSON | `data/remote/firestore/FirestoreJson.kt` (kotlinx.serialization ↔ documento) · DTOs `@Serializable` en `FirestoreDtos.kt` |
| CRUD genérico | `data/remote/firestore/FirestoreCollection.kt`: `guardar` (crear/actualizar), `actualizar`, `obtener`, `listar`, `eliminar` |
| `eventos` | Crear/editar/eliminar desde Gestión de eventos; llegan en vivo a todos (`data/repository/EventCloudSync.kt`) |
| `reportes` | Crear al enviar un reporte (aparece en el panel del administrador) y actualizar su estado (`data/remote/FirebaseReportUploader.kt`) |
| `clases` · `asistencias` · `sesiones_lista` | Cambio de salón/estado y pase de lista con QR (`data/remote/FirestoreAcademico.kt`) |
| `valoraciones` | CRUD completo en Valorar la app (`feature/rate/RateAppScreen.kt`) |
| Reglas | [`docs/firebase/firestore.rules`](firebase/firestore.rules): rol por correo de Firebase Auth, cada alumno solo ve lo suyo |
| Pruebas | `FirestoreJsonTest` (ida y vuelta JSON ↔ mapa de Firestore) · `PaseDeListaQrTest` (código, QR, retardo, recordatorios) |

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
| Pase de lista con QR | Maestro: Pase de lista → Pase de lista con código QR → cupo → Generar · Alumno: Clases → Registrar asistencia → Escanear | 3 + 2 |
| Marcar a quien llegó tarde | Pase de lista → Buscar alumno → Presente/Retardo → Guardar | 3 |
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
core/        designsystem (theme, component, catalog) · model · network · notifications · map · storage · security · ui (idiomas, intents)
data/        local (entity, dao, Room) · repository · seed
feature/     auth (login, register, recover) · home · clases (student, teacher, common) · events · reports · admin · location · search · settings · profile · contact · rate · legal · stats · main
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
- **45 pruebas unitarias** (RBAC, contraseñas, asistencia, pase de lista y código QR, recordatorios, reportes, validador GeoJSON, eventos, avisos, búsqueda, registro, JSON de Firestore).
- **Build de release** con R8: 3.5 MB (vs. 22 MB de depuración), probado en emulador sin cierres.

# mapITA – Conectividad y Localización Inteligente

Aplicación nativa para Android del **Instituto Tecnológico de Aguascalientes**: mapa del campus,
búsqueda de salones, clases y asistencia, eventos, reporte de incidencias y panel
administrativo, con experiencia diferenciada por rol (Invitado, Alumno, Maestro, Administrador).

- Protocolo de investigación, reporte de la Unidad I y prototipo de Figma: documentos del equipo.
- Evidencia por criterio de la rúbrica: [`docs/RUBRICA.md`](docs/RUBRICA.md).
- Cuentas de prueba: [`design-assets/datos/USUARIOS_PRUEBA.md`](design-assets/datos/USUARIOS_PRUEBA.md).
- Contrato del mapa (geojson.io): [`design-assets/mapa/GEOJSON_CONTRATO.md`](design-assets/mapa/GEOJSON_CONTRATO.md).

## Stack
| Capa | Tecnología |
|---|---|
| Lenguaje / UI | Kotlin 2.4 · Jetpack Compose · Material 3 |
| Arquitectura | MVVM · repositorios · `AppContainer` (inyección manual) |
| Navegación | Navigation Compose con rutas tipadas (kotlinx.serialization) |
| Persistencia offline-first | Room (SQLite) · DataStore |
| Nube | Firebase: Firestore + Storage (reportes), Cloud Messaging (avisos) |
| Imágenes | Coil 3 |
| Mínimo / objetivo | Android 8.0 (API 26) / API 37 |

## Ejecutar
1. Abrir la carpeta en Android Studio y sincronizar Gradle.
2. Ejecutar la configuración **app** en un emulador o teléfono.
3. Entrar con una cuenta de prueba (ver arriba) o como invitado.

Pruebas unitarias: `./gradlew :app:testDebugUnitTest`

APK optimizado para presentar: `./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/app-release.apk`
(firmado con la llave de depuración solo para la demostración; para publicar se necesita una llave propia).

## Estructura
```
app/src/main/java/mx/edu/ita/mapita/
├── core/          designsystem (tokens + componentes), model, map, notifications, network, storage, security, ui
├── data/          local (Room: entidades, DAOs), repository, seed (datos de prueba)
├── feature/       auth, home, search, location, clases (student/teacher), events, reports, admin, settings, profile, main
├── navigation/    rutas, barra inferior por rol, host del flujo de acceso
├── MainActivity.kt · MapitaApp.kt · AppViewModel.kt
design-assets/     logotipos, plano oficial, contrato GeoJSON, cuentas de prueba
docs/              matriz de la rúbrica
```

## Estado
| Etapa | Contenido | Estado |
|---|---|---|
| 0–1 | Proyecto, sistema de diseño, íconos | ✅ |
| 2–3 | Room, datos de prueba, acceso por rol, invitado | ✅ |
| 4 | Mapa 2.5D, rutas A*, navegación paso a paso | ⏳ en espera del GeoJSON del campus |
| 5 | Alumno: horario, resumen, justificantes, cambio de salón, eventos | ✅ |
| 6 | Maestro: estado de clase, pase de lista, cambio de salón, justificantes | ✅ |
| 7 | Reportes de incidencias con fotos, seguimiento y atención | ✅ |
| 8 | Administración: panel, usuarios, eventos, mapa | ✅ |
| 9 | Ajustes, notificaciones locales, permisos, ayuda | ✅ |
| 10 | Revisión de calidad, búsqueda, build de release | ✅ |

### Firebase (proyecto `mapita-f86a6`)
- **Reportes**: se guardan primero en el teléfono y se suben a Firestore (`reportes/{id}`). Configurado en la consola: *Authentication › Anónimo* y *Firestore* (`us-central1`, reglas de [`docs/firebase/firestore.rules`](docs/firebase/firestore.rules)).
- **Fotos**: el proyecto está en el plan gratuito (Spark), que no incluye Storage; las fotos se quedan en el teléfono y el documento indica `fotosEnTelefono`. Si algún día se activa el plan Blaze y Storage (con [`docs/firebase/storage.rules`](docs/firebase/storage.rules)), los reportes nuevos suben sus fotos sin cambiar la app.
- **Avisos remotos**: Cloud Messaging, tema `avisos`. En la consola (Messaging › Nueva campaña) se puede agregar el dato `tipo` = `reportes` | `eventos` | `horario` | `clases`.
- El inicio de sesión sigue siendo local hasta que el instituto proporcione las cuentas reales.

### Pendiente
- **Mapa del campus**: `design-assets/mapa/campus_ita.geojson` (o subirlo desde Panel › Administración del mapa).
- **Catálogo de salones**: el edificio de los salones del horario real es provisional (`data/seed/SeedCampus.kt`).
- **Llave de firma** propia para publicar en Play Store.
- **Inglés**: los textos de pantalla deben moverse a `strings.xml` para traducirse.

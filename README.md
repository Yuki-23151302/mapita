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
| Nube | Firebase **Authentication** (correo/contraseña + anónimo) y **Cloud Firestore** en tiempo real (JSON con kotlinx.serialization) |
| Segundo plano | WorkManager (recordatorios de clase y sincronización cada 15 min, aun con la app cerrada) |
| Pase de lista QR | ZXing (genera el QR) · Google Code Scanner (lo lee sin pedir permiso de cámara) |
| Idiomas | Español, inglés y francés (*per-app language* de AndroidX) |
| Seguridad | Inicio de sesión biométrico (AndroidX Biometric) |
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
├── feature/       auth, home, search, location, clases (student/teacher), events, reports, admin, settings, profile,
│                  contact, rate, legal, stats, main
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
| 4 | Mapa 3D (MapLibre, sin conexión) con ficha por elemento · rutas y navegación paso a paso | ✅ Mapa 3D listo con rutas pendientes |
| 5 | Alumno: horario, resumen, justificantes, cambio de salón, eventos | ✅ |
| 6 | Maestro: estado de clase, pase de lista, cambio de salón, justificantes | ✅ |
| 7 | Reportes de incidencias con fotos, seguimiento y atención | ✅ |
| 8 | Administración: panel, usuarios, eventos, mapa | ✅ |
| 9 | Ajustes, notificaciones locales, permisos, ayuda | ✅ |
| 10 | Revisión de calidad, búsqueda, build de release | ✅ |
| 11 | Rúbrica DAPDM: 3 idiomas, tema oscuro, drawer, registro, biometría, contacto, valoración, legales, estadísticas, CRUD en Firestore | ✅ |

### Firebase (proyecto `mapita-f86a6`, plan Spark)
**Authentication** — activar *Correo electrónico/contraseña* y *Anónimo*.
- Al iniciar sesión con internet, la app entra también a Firebase con `l<control>@aguascalientes.tecnm.mx` (si la cuenta no existe, la crea). Sin internet entra solo con la cuenta local.
- Invitado = sesión anónima (solo lee la cartelera). «Olvidé mi contraseña» envía el correo de Firebase.
- Las reglas deducen el rol del correo: administrador `l99000001@…`, maestros `l90010001@…`–`l90010007@…`. Conviene crear esas cuentas en la consola (Authentication › Agregar usuario) para que nadie más las reclame.

**Cloud Firestore** (`us-central1`) — escucha en tiempo real (`data/repository/SincronizacionNube.kt`) → Room; las pantallas leen de Room, así que sin internet se ve lo último descargado.

| Colección | Escribe | Recibe al instante |
|---|---|---|
| `eventos/{id}` | Administrador (Gestión de eventos) | Todos: la cartelera |
| `reportes/{id}` | Alumno o maestro (Reportar falla); el administrador cambia el estado | Administrador: reportes nuevos (con notificación) · autor: el estado |
| `clases/{claseId}` | Maestro: estado de la clase y cambio de salón | Alumnos del grupo: aviso «Cambio de salón» y notificación |
| `asistencias/{clase}_{fecha}_{alumno}` | Maestro (lista) o alumno (código QR) | Maestro: lista en vivo · alumno: sus estadísticas |
| `sesiones_lista/{clase}_{fecha}_{código}` | Maestro: genera el QR con un **cupo** (alumnos presentes); vence en 10 min, al llenarse el cupo o al cerrarlo | Maestro: contador de escaneos. Cada escaneo descuenta el cupo en una transacción; se necesita internet (sin registros «en cola») |
| `mapa/campus` | Administrador: «Subir mapa actualizado» publica el GeoJSON validado (≤ 900 KB, versión creciente) | Todos, incluido el invitado: el mapa 3D se reemplaza al llegar una versión nueva; sin nube se usa el incluido en la app |
| `valoraciones/{uid}` | Cada cuenta, la suya (CRUD) | — |

- Reglas: copiar [`docs/firebase/firestore.rules`](docs/firebase/firestore.rules) en *Firestore Database › Reglas* y **Publicar**.
- Storage y Cloud Functions requieren el plan Blaze: las fotos se quedan en el teléfono y los avisos con la app cerrada los genera WorkManager (`core/notifications/RecordatoriosWorker.kt`). Cloud Messaging es opcional.

### Pendiente
- **Mapa del campus**: etiquetado en `design-assets/mapa/campus_etiquetado.geojson` (formato 2, ver `GEOJSON_CONTRATO.md`); la app lo trae incluido (`app/src/main/assets/mapa/campus_etiquetado.geojson`, con `colocacion_assets.csv` y los modelos en `mapa/modelos/`) y el administrador puede reemplazarlo desde Panel › Administración del mapa. Se dibuja en 3D con MapLibre sin internet (altura = pisos × 4 m o `altura_m`); los modelos `.glb` se convirtieron a prismas porque MapLibre Native no carga glTF. Al tocar un edificio se abre su plano por piso (1..N); el buscador ubica salones («Aula 34», «A6-134») con pin, y «Cómo llegar» calcula la ruta con A* sobre la red de andadores y escaleras. Créditos en el menú lateral.
- **Catálogo de salones**: el edificio de los salones del horario real es provisional (`data/seed/SeedCampus.kt`).
- **Llave de firma** propia para publicar en Play Store.
- **Datos de contacto**: el teléfono y WhatsApp de soporte son de ejemplo (`support_phone`, `support_whatsapp` en `strings.xml`).

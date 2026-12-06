# Contrato del mapa del campus (GeoJSON) – mapITA · formato 2

Cómo dibujar y etiquetar el campus en geojson.io para que la app lo acepte.
El validador está en `app/src/main/java/mx/edu/ita/mapita/core/map/CampusGeoJson.kt`
y se ejecuta al usar **Panel › Administración del mapa › Subir mapa actualizado**.

- **Archivo actual:** `design-assets/mapa/campus_etiquetado.geojson` (revisión en `ETIQUETAS_REVISION.md`).
- **Formato:** `FeatureCollection`, coordenadas WGS 84 `[longitud, latitud]` (lo que exporta geojson.io).
- **Colores (`fill`):** solo ayudan a dibujar en geojson.io; la app los ignora y usa `tipo`.

---

## 1. Propiedades de cada elemento

Todos los elementos llevan las mismas propiedades base:

```json
"properties": {
  "id": "esc_edifA_01",
  "tipo": "escalera",
  "nombre": "Escalera norte",
  "edificio": "edificio_A",
  "piso": 1,
  "conecta_con_pisos": [1, 2],
  "accesible": false,
  "actividades": []
}
```

| Propiedad | Dato | Obligatoria | Notas |
|---|---|---|---|
| `id` | texto | **Sí**, única | Ej. `edificio_A1`, `puerta_acceso_01`, `esc_edifA_01` |
| `tipo` | texto | **Sí** | Ver §2 |
| `nombre` | texto | Recomendada | Lo que se muestra en el mapa y el buscador |
| `edificio` | texto o `null` | Según el tipo | `id` del edificio al que pertenece |
| `piso` | número o `null` | Según el tipo | Planta baja = **1** |
| `conecta_con_pisos` | lista de números | Escaleras, rampas, elevadores | Ej. `[1, 2]` |
| `accesible` | `true` / `false` / `null` | Recomendada en rutas y conexiones | `false` = tiene escalones; `null` = sin confirmar |
| `actividades` | lista | No | `[{ "nombre", "horario", "responsable", "datos_prueba" }]` |

Propiedades extra de los edificios: `clave` (como en el plano: `A1`, `L10`), `pisos` (número desde 1; `null` = se usará 1),
`categoria`, `anio`, `uso_segun_croquis`. Se pueden agregar otras: la app ignora las que no conoce.

## 2. Tipos (`tipo`) y geometría

| `tipo` | Geometría | Para qué sirve |
|---|---|---|
| `edificio` | Polygon | Salones, oficinas, laboratorios: se levanta en 3D según `pisos` |
| `anexo` · `caseta` | Polygon | Construcciones pequeñas ligadas a un edificio o puerta |
| `area_verde` | Polygon | Jardines (verde en geojson.io) |
| `area_descanso` | Polygon | Bancas, comedores (magenta) |
| `estacionamiento` | Polygon | (gris) |
| `cancha` | Polygon | Canchas, pista, campos (azul) |
| `zona_camino` | Polygon | Delimita los caminos **para el 3D** (naranja). No se usa para rutas |
| `plaza` | Polygon | Explanadas |
| `ruta` | LineString | **Red de rutas**: líneas por el centro de pasillos y banquetas |
| `puerta` | Point | Entradas del plantel y de edificios; une edificios con las rutas |
| `escalera` · `rampa` · `elevador` | Point o LineString | Conexión entre pisos (`edificio`, `piso`, `conecta_con_pisos` obligatorios) |
| `cuarto` | Point o Polygon | Aula, oficina, sanitario… (`edificio` y `piso` obligatorios) |
| `ventana` | Point o LineString | (`edificio` y `piso` obligatorios) |
| `limite` | LineString o Polygon | Perímetro del plantel |
| `poi` | Point | Otros puntos de interés |

## 3. Qué revisa la app

**Errores (el archivo no se instala):**
- No es un `FeatureCollection` válido.
- Elementos sin `id`, con `id` repetido o con un `tipo` que no está en la tabla.
- Elementos sin geometría o con una geometría que no corresponde al tipo (p. ej. una `puerta` dibujada como polígono).
- `piso` o `pisos` que no son números, `accesible` que no es `true`/`false`/`null`, o `conecta_con_pisos` que no es una lista de números.
- Escaleras, rampas o elevadores sin `edificio`, sin `piso` o con menos de dos pisos en `conecta_con_pisos`.
- Cuartos y ventanas sin `edificio` o sin `piso`.

**Advertencias (se instala, pero falta información):**
- Edificios sin `pisos` (se dibujan con 1).
- Edificios sin ninguna `puerta`: todavía no se pueden trazar rutas hacia ellos.
- Elementos que apuntan a un `edificio` que no existe.
- Conexiones a un piso mayor que los `pisos` del edificio.
- No hay ninguna `ruta` o ningún `limite`.
- Actividades sin `nombre`.

## 4. Reglas para las rutas (líneas)

1. Dibujen cada `ruta` por el centro del pasillo o banqueta, nunca por dentro de un edificio.
2. Donde dos rutas se unen, terminen una línea **sobre un vértice** de la otra; la app unirá los extremos a menos de 2 m.
3. Cada `puerta` debe quedar sobre el muro del edificio y a pocos metros de una `ruta`.
4. Marquen `accesible: false` en tramos con escalones para que la ruta accesible los evite.

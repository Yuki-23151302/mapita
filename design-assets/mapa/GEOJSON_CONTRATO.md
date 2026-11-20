# Contrato del mapa del campus (GeoJSON) – mapITA

Este documento explica **cómo dibujar el campus en geojson.io** para que la app
lo pueda leer sin cambios: con un solo archivo se generan el mapa 2.5D, el
buscador, las categorías y el grafo de rutas (A\*).

- **Archivo final:** `design-assets/mapa/campus_ita.geojson`
  (la app lo copia a `app/src/main/assets/mapa/campus_ita.geojson`).
- **Formato:** `FeatureCollection`, coordenadas WGS 84 `[longitud, latitud]`
  (es lo que geojson.io exporta por defecto).
- Mientras el archivo no exista, la app usa un mapa de ejemplo y nunca deja
  de compilar.

---

## 1. Tipos de elementos (`tipo`)

Cada elemento lleva la propiedad **`tipo`**. Se escribe en la tabla de
propiedades de geojson.io (pestaña *Table*, o clic en la figura → *Properties*).

| `tipo` | Geometría | Para qué sirve | Obligatorio |
|---|---|---|---|
| `campus` | Polygon | Perímetro del instituto (límite de desplazamiento del mapa) | 1 |
| `edificio` | Polygon | Huella del edificio; se extruye en 2.5D | Sí |
| `area` | Polygon | Explanadas, canchas, estacionamientos, jardines (sin volumen) | Sí |
| `andador` | LineString | Caminos peatonales; con ellos se forma el **grafo de rutas** | Sí |
| `entrada` | Point | Puerta de un edificio; une el edificio con los andadores | ≥ 1 por edificio |
| `poi` | Point | Punto de interés: baños, cafetería, accesos, escaleras, etc. | Opcional |

### 1.1 `campus`
| Propiedad | Ejemplo |
|---|---|
| `tipo` | `campus` |
| `nombre` | `Instituto Tecnológico de Aguascalientes` |

### 1.2 `edificio`
| Propiedad | Tipo | Ejemplo | Notas |
|---|---|---|---|
| `tipo` | texto | `edificio` | |
| `id` | texto | `L-2` | **Igual que en el plano oficial.** Único. |
| `nombre` | texto | `Edificio L-2` | Lo que se muestra en el mapa y en el buscador |
| `categoria` | texto | `laboratorios` | Ver lista de categorías (§2) |
| `pisos` | número | `2` | Planta baja = 1 piso |
| `altura_m` | número | `7` | Opcional. Si falta: `pisos × 3.5` |
| `horario` | texto | `07:00-21:00` | Opcional. Formato `HH:MM-HH:MM` |
| `alias` | texto | `Centro de cómputo; CC` | Opcional. Sinónimos separados por `;` para el buscador |
| `carreras` | texto | `TIC; ISC` | Opcional |

### 1.3 `area`
| Propiedad | Ejemplo |
|---|---|
| `tipo` | `area` |
| `id` | `E-5` |
| `nombre` | `Estacionamiento E-5` |
| `categoria` | `estacionamiento` · `explanada` · `deportes` · `jardin` |

### 1.4 `andador` (red peatonal → rutas)
| Propiedad | Tipo | Ejemplo | Notas |
|---|---|---|---|
| `tipo` | texto | `andador` | |
| `accesible` | sí/no | `true` | `false` si tiene escalones (para la ruta accesible a futuro) |
| `techado` | sí/no | `false` | Opcional |

**Reglas para que las rutas funcionen:**
1. Dibuja los andadores **por el centro del pasillo o banqueta**, no por dentro de los edificios.
2. Donde dos andadores se cruzan o se unen, **termina una línea exactamente sobre un vértice de la otra**. La app une los puntos que queden a menos de **3 m**, pero mientras más precisos, mejor.
3. No hace falta partir las líneas en cada cruce: la app las divide sola en sus vértices.
4. Cada `entrada` debe quedar a **menos de 15 m** de algún andador.

### 1.5 `entrada`
| Propiedad | Ejemplo | Notas |
|---|---|---|
| `tipo` | `entrada` | |
| `edificio` | `L-2` | `id` del edificio al que pertenece |
| `nombre` | `Entrada principal` | Opcional |
| `piso` | `0` | 0 = planta baja |

### 1.6 `poi`
| Propiedad | Ejemplo | Notas |
|---|---|---|
| `tipo` | `poi` | |
| `id` | `banos-l2` | Único |
| `nombre` | `Baños L-2` | |
| `categoria` | `banos` | Ver §2 |
| `edificio` | `L-2` | Opcional |
| `piso` | `0` | Opcional |

---

## 2. Categorías permitidas (`categoria`)

Son las del menú «Categorías» del prototipo, más las que hacen falta para el plano.
La app asigna el color; **no hace falta colorear en geojson.io**.

| Valor | Se muestra como | Uso |
|---|---|---|
| `aulas` | Aulas | Edificios A-1 … A-10, UA-1, UA-2 |
| `laboratorios` | Laboratorios | L-1 … L-11, LM |
| `oficinas` | Oficinas | Edificios administrativos |
| `banos` | Baños | `poi` |
| `cafeteria` | Cafeterías | Edificio o `poi` |
| `carreras` | Carreras | Coordinaciones / departamentos académicos |
| `deportes` | Canchas | D-1 … D-5 |
| `estacionamiento` | Estacionamientos | E-1 … E-9 |
| `explanada` | Explanadas | Explanada principal |
| `acceso` | Accesos | Principal, López Mateos, Av. Tecnológico, Paseo de la Cruz |
| `servicios` | Servicios | Biblioteca, enfermería, centro de cómputo, etc. |
| `jardin` | — | Áreas verdes (solo dibujo) |

---

## 3. Lista de control según el plano oficial

Marquen cada elemento cuando quede dibujado. **Confirmen la categoría** de los
edificios con letra (en el plano aparecen en rosa sin leyenda).

- **Aulas:** A-1, A-2, A-3, A-4, A-5, A-6, A-7, A-8, A-9, A-10, UA-1, UA-2
- **Laboratorios:** L-1, L-2, L3, L-4, L-5, L-6, L-7, L8, L-9, L-10, L-11, LM
- **Edificios con letra (categoría por confirmar):** B, C, F, G, H, I, J, K, M, N, O, P, Q, R, T, U, V
- **Deportes:** D-1, D-2, D-3, D-4, D-5 (+ Tribunas)
- **Estacionamientos:** E-1 … E-9
- **Áreas:** Explanada principal, Explanada
- **Accesos (`poi`, categoría `acceso`):** Acceso principal (18 de Septiembre), Acceso López Mateos, Acceso Av. Tecnológico, Accesos Paseo de la Cruz

> Usen el mismo `id` que el plano (con guion: `L-3`, `L-8`), aunque el plano a
> veces lo escriba sin guion. Así los horarios y salones se enlazan sin errores.

---

## 4. Ejemplo mínimo

```json
{
  "type": "FeatureCollection",
  "features": [
    {
      "type": "Feature",
      "properties": { "tipo": "edificio", "id": "L-2", "nombre": "Edificio L-2",
                      "categoria": "laboratorios", "pisos": 2, "horario": "07:00-21:00" },
      "geometry": { "type": "Polygon", "coordinates": [[[lon, lat], [lon, lat], [lon, lat], [lon, lat], [lon, lat]]] }
    },
    {
      "type": "Feature",
      "properties": { "tipo": "entrada", "edificio": "L-2", "piso": 0 },
      "geometry": { "type": "Point", "coordinates": [lon, lat] }
    },
    {
      "type": "Feature",
      "properties": { "tipo": "andador", "accesible": true },
      "geometry": { "type": "LineString", "coordinates": [[lon, lat], [lon, lat], [lon, lat]] }
    }
  ]
}
```
(`lon, lat` son números reales; geojson.io los escribe solo al dibujar.)

---

## 5. Antes de entregarlo
1. En geojson.io: *Save → GeoJSON* y nombren el archivo `campus_ita.geojson`.
2. Revisen que **todas** las figuras tengan `tipo` y que los `id` no se repitan.
3. Colóquenlo en `design-assets/mapa/` y avísenme: lo valido (ids, entradas
   conectadas, andadores sueltos) y les regreso una lista de lo que falte corregir.
4. Los **salones** (aula, piso, edificio) no se dibujan: irán en
   `design-assets/datos/salones.csv` con columnas `edificio,salon,piso`.

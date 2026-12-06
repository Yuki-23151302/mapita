# Etiquetas del mapa del campus (revisión)

Archivo: `campus_etiquetado.geojson`, generado a partir de `cc.geojson` y del croquis oficial del ITA (fotos 1–5).
`# original` es la posición del elemento en `cc.geojson`.

**Confianza**
- **alta**: el croquis muestra el edificio en esa posición, con forma y vecinos que coinciden.
- **media**: posición probable; conviene confirmarla en sitio.
- **color**: el tipo sale solo del color del polígono (verde, magenta, gris, azul o naranja).
- **—**: sin referencia en el croquis; queda pendiente.

**Pendiente de capturar**
- Número de pisos de cada edificio (`pisos: null`).
- Accesibilidad de puertas y rutas (`accesible: null`).
- Nombres de los edificios de la zona sureste, que son posteriores al croquis (2008).

Las `actividades` son **datos de prueba** (`datos_prueba: true`). La columna «uso_segun_croquis» sale de la leyenda del croquis, que puede estar desactualizada.

| # original | id | nombre | confianza |
|---|---|---|---|
| 0 | `verde_01` | Área verde | color |
| 1 | `verde_02` | Área verde | color |
| 2 | `verde_03` | Área verde | color |
| 3 | `edificio_A5` | Edificio A5 | alta |
| 4 | `edificio_A4` | Edificio A4 | alta |
| 5 | `bancas_01` | Bancas (área de descanso) | color |
| 6 | `edificio_L6` | Edificio L6 | media |
| 7 | `caseta_01` | Caseta / estructura de Puerta Av. Tecnológico | media |
| 8 | `edificio_A7` | Edificio A7 | alta |
| 9 | `anexo_M_01` | Anexo del edificio M | media |
| 10 | `—` | descartado (geometría vacía) |  |
| 11 | `edificio_J` | Edificio J | media |
| 12 | `anexo_J_01` | Anexo del edificio J | media |
| 13 | `anexo_J_02` | Anexo del edificio J | media |
| 14 | `bancas_02` | Bancas (área de descanso) | color |
| 15 | `—` | descartado (geometría vacía) |  |
| 16 | `—` | descartado (geometría vacía) |  |
| 17 | `bancas_03` | Bancas (área de descanso) | color |
| 18 | `edificio_A3` | Edificio A3 | alta |
| 19 | `edificio_N` | Edificio N | alta |
| 20 | `anexo_N_01` | Anexo del edificio N | media |
| 21 | `edificio_O` | Edificio O | alta |
| 22 | `edificio_L11` | Edificio L11 | alta |
| 23 | `—` | descartado (geometría vacía) |  |
| 24 | `—` | descartado (geometría vacía) |  |
| 25 | `edificio_D2` | Edificio D2 | alta |
| 26 | `—` | descartado (geometría vacía) |  |
| 27 | `bancas_04` | Bancas (área de descanso) | color |
| 28 | `edificio_L5` | Edificio L5 | media |
| 29 | `edificio_L9` | Edificio L9 | alta |
| 30 | `bancas_05` | Bancas (área de descanso) | color |
| 31 | `edificio_D1` | Edificio D1 | alta |
| 32 | `caseta_02` | Caseta / estructura de Puerta 9 | media |
| 33 | `edificio_S` | Edificio S | alta |
| 34 | `edificio_D3` | Edificio D3 | alta |
| 35 | `bancas_06` | Bancas (área de descanso) | color |
| 36 | `—` | descartado (geometría vacía) |  |
| 37 | `anexo_L4_01` | Anexo del edificio L4 | media |
| 38 | `edificio_L4` | Edificio L4 | media |
| 39 | `edificio_L3` | Edificio L3 | media |
| 40 | `edificio_G` | Edificio G | media |
| 41 | `edif_pendiente_01` | Edificio sin identificar (zona noroeste (Av. López Mateos)) | — |
| 42 | `edificio_L8` | Edificio L8 | alta |
| 43 | `edificio_A6` | Edificio A6 | alta |
| 44 | `edificio_V` | Edificio V | alta |
| 45 | `edificio_A9` | Edificio A9 | alta |
| 46 | `edificio_L1` | Edificio L1 | alta |
| 47 | `edificio_A1` | Edificio A1 | alta |
| 48 | `edificio_B` | Edificio B | alta |
| 49 | `edificio_A2` | Edificio A2 | alta |
| 50 | `bancas_07` | Bancas (área de descanso) | color |
| 51 | `edificio_M` | Edificio M | alta |
| 52 | `edificio_K` | Edificio K | media |
| 53 | `edificio_C` | Edificio C | alta |
| 54 | `edificio_U` | Edificio U | alta |
| 55 | `edificio_A8` | Edificio A8 | alta |
| 56 | `anexo_ALBERCA_01` | Anexo del edificio ALBERCA | media |
| 57 | `edif_pendiente_02` | Edificio sin identificar (zona sureste) | — |
| 58 | `edif_pendiente_03` | Edificio sin identificar (zona sureste) | — |
| 59 | `edif_pendiente_04` | Edificio sin identificar (zona sureste) | — |
| 60 | `cancha_D4_01` | Campo de fútbol | alta |
| 61 | `cancha_D5_01` | Campo de béisbol | alta |
| 62 | `edif_pendiente_05` | Edificio sin identificar (junto al campo de béisbol (¿gradas?)) | — |
| 63 | `edificio_R` | Edificio R | alta |
| 64 | `cancha_CANCHA_E_01` | Cancha (por confirmar) | color |
| 65 | `edificio_T` | Edificio T | media |
| 66 | `edificio_L7` | Edificio L7 | media |
| 67 | `edificio_PORTICOS` | Pórticos (Puerta 1) | media |
| 68 | `puerta_acceso_01` | Puerta 9 (por confirmar) | media |
| 69 | `puerta_acceso_02` | Puerta 10 (por confirmar) | media |
| 70 | `caseta_03` | Caseta / estructura de Puerta 10 | media |
| 71 | `puerta_edif_01` | Puerta de edificio (por confirmar) | — |
| 72 | `caseta_04` | Caseta / estructura de Puerta 4 | media |
| 73 | `caseta_05` | Caseta / estructura de Puerta 4 | media |
| 74 | `puerta_acceso_03` | Puerta 4 | media |
| 75 | `caseta_06` | Caseta / estructura de Puerta 7-B | media |
| 76 | `puerta_acceso_04` | Puerta 7-B (por confirmar) | media |
| 77 | `caseta_07` | Caseta / estructura de Puerta 7 | media |
| 78 | `puerta_acceso_05` | Puerta 7 | media |
| 79 | `caseta_08` | Caseta / estructura de Puerta 8 | media |
| 80 | `puerta_acceso_06` | Puerta 8 (por confirmar) | media |
| 81 | `caseta_09` | Caseta / estructura de Puerta 8 | media |
| 82 | `cancha_CANCHA_NE_01` | Cancha (por confirmar) | color |
| 83 | `puerta_edif_02` | Puerta de edificio (por confirmar) | — |
| 84 | `puerta_acceso_07` | Puerta Av. Tecnológico (por confirmar) | media |
| 85 | `caseta_10` | Caseta / estructura de Puerta Av. Tecnológico | media |
| 86 | `limite_campus` | Límite del plantel | alta |
| 87 | `verde_04` | Área verde | color |
| 88 | `edif_pendiente_06` | Edificio sin identificar (junto a Puerta 9) | — |
| 89 | `puerta_acceso_08` | Puerta 1 | media |
| 90 | `estac_E2` | Est. alumnos (Av. López Mateos) | media |
| 91 | `puerta_acceso_09` | Puerta 2 | media |
| 92 | `estac_E3` | Est. directivos, autobuses y abastecimiento almacén (por confirmar) | media |
| 93 | `puerta_acceso_10` | Puerta 3 | media |
| 94 | `bancas_08` | Bancas (área de descanso) | color |
| 95 | `cancha_D4_02` | Pista de atletismo | alta |
| 96 | `edificio_ALBERCA` | Alberca | alta |
| 97 | `puerta_edif_03` | Puerta de edificio (por confirmar) | — |
| 98 | `—` | descartado (geometría vacía) |  |
| 99 | `puerta_edif_04` | Puerta de edificio (por confirmar) | — |
| 100 | `puerta_edif_05` | Puerta de edificio (por confirmar) | — |
| 101 | `puerta_edif_06` | Puerta de edificio (por confirmar) | — |
| 102 | `puerta_edif_07` | Puerta de edificio (por confirmar) | — |
| 103 | `puerta_edif_08` | Puerta de edificio (por confirmar) | — |
| 104 | `puerta_edif_09` | Puerta de edificio (por confirmar) | — |
| 105 | `puerta_edif_10` | Puerta de edificio (por confirmar) | — |
| 106 | `ruta_01` | Tramo de ruta (zona sureste) | — |
| 107 | `ruta_02` | Tramo de ruta (zona sureste) | — |
| 108 | `ruta_03` | Tramo de ruta (zona sureste) | — |
| 109 | `edif_pendiente_07` | Edificio sin identificar (zona sureste) | — |
| 110 | `edif_pendiente_08` | Edificio sin identificar (zona sureste) | — |
| 111 | `edif_pendiente_09` | Edificio sin identificar (zona sureste) | — |
| 112 | `—` | descartado (geometría vacía) |  |
| 113 | `—` | descartado (geometría vacía) |  |
| 114 | `estac_E6-E10` | Estacionamientos sobre Av. Paseo de la Cruz y Av. Tecnológico (E6, E7, E9, E10) | media |
| 115 | `ruta_04` | Tramo de ruta (zona sureste) | — |
| 116 | `—` | descartado (geometría vacía) |  |
| 117 | `—` | descartado (geometría vacía) |  |
| 118 | `verde_05` | Área verde | color |
| 119 | `verde_06` | Área verde | color |
| 120 | `verde_07` | Área verde | color |
| 121 | `—` | descartado (geometría vacía) |  |
| 122 | `—` | descartado (geometría vacía) |  |
| 123 | `edificio_I` | Edificio I | media |
| 124 | `edificio_F` | Edificio F | alta |
| 125 | `—` | descartado (geometría vacía) |  |
| 126 | `edificio_X` | Edificio X | media |
| 127 | `edificio_L2` | Edificio L2 | alta |
| 128 | `caseta_11` | Caseta / estructura de Puerta 1 | media |
| 129 | `edif_pendiente_10` | Edificio sin identificar (junto a L1) | — |
| 130 | `edificio_G1` | Edificio G1 | media |
| 131 | `edificio_W` | Edificio W | media |
| 132 | `zona_camino_01` | Caminos (zona 3D) | color |
| 133 | `edificio_A10` | Edificio A10 | alta |
| 134 | `bancas_09` | Bancas (área de descanso) | color |
| 135 | `edificio_L10` | Edificio L10 | alta |
| 136 | `estac_E1` | Estacionamiento principal | alta |
| 137 | `edif_pendiente_11` | Edificio sin identificar (junto al estacionamiento principal) | — |
| 138 | `—` | descartado (geometría vacía) |  |
| 139 | `verde_08` | Área verde | color |
| 140 | `—` | descartado (geometría vacía) |  |
| 141 | `verde_09` | Área verde | color |
| 142 | `verde_10` | Área verde | color |
| 143 | `verde_11` | Área verde | color |
| 144 | `verde_12` | Área verde | color |
| 145 | `verde_13` | Área verde | color |
| 146 | `verde_14` | Área verde | color |
| 147 | `edificio_H` | Edificio H | media |
| 148 | `zona_camino_02` | Caminos (zona 3D) | color |
| 149 | `zona_camino_03` | Caminos (zona 3D) | color |

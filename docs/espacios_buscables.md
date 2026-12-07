# Espacios que se pueden buscar en mapITA

Generado con el código de la app (catálogo `SeedCampus` y mapa `campus_etiquetado.geojson`).
La búsqueda ignora acentos, mayúsculas, espacios y guiones: «aula34», «Aula 34» y «AULA-34» dan lo mismo.

## 1. Barra de búsqueda principal (lupa de Inicio)

Busca, en este orden: **tus clases** (por materia o grupo; dependen de cada usuario), **edificios del catálogo**, **salones del catálogo** y **lugares del mapa**.

**Desde la unificación, la barra principal también encuentra todo lo de la sección 2** (salones, laboratorios, oficinas, baños y edificios dibujados en el mapa). Los salones dibujados salen con el chip *Aulas*, los laboratorios con *Laboratorios* y las oficinas con *Oficinas*. Los edificios del mapa que no están en el catálogo (S, Vinculación, X, W, Alberca…) salen escribiendo su nombre o clave. Un salón del catálogo que ya está dibujado (por ejemplo CCB o Aula 12) aparece una sola vez: el del mapa, que abre su ubicación exacta.

### 1.1 Edificios del catálogo (56)
Se encuentran por clave, nombre o alias, y con los chips de categoría.

**Aulas** (12): Edificio A-1, Edificio A-2, Edificio A-3, Edificio A-4, Edificio A-5, Edificio A-6, Edificio A-7, Edificio A-8, Edificio A-9, Edificio A-10, Unidad Académica UA-1, Unidad Académica UA-2

**Laboratorios** (12): Edificio L-1, Edificio L-2, Edificio L-3, Edificio L-4, Edificio L-5, Edificio L-6, Edificio L-7, Edificio L-8, Edificio L-9, Edificio L-10, Edificio L-11, Edificio LM (también «Laboratorio de Mecatrónica»)

**Oficinas** (17): Edificio B, Edificio C, Edificio F, Edificio G, Edificio H, Edificio I, Edificio J, Edificio K, Edificio M, Edificio N, Edificio O, Edificio P, Edificio Q, Edificio R, Edificio T, Edificio U, Edificio V

**Canchas / deportes** (5): Deportes D-1, Deportes D-2, Deportes D-3, Deportes D-4, Deportes D-5

**Estacionamientos** (9): Estacionamiento E-1, Estacionamiento E-2, Estacionamiento E-3, Estacionamiento E-4, Estacionamiento E-5, Estacionamiento E-6, Estacionamiento E-7, Estacionamiento E-8, Estacionamiento E-9

**Explanadas** (1): Explanada Principal (también «Plaza cívica»)

### 1.2 Salones del catálogo (21)
Se encuentran por nombre o clave (hay que escribir algo; no salen solo con el chip).

| Salón | Edificio | Clave |
|---|---|---|
| Aula 12 | A-1 | `A-1-12` |
| Salón 1060 | A-10 | `A-10-1060` |
| Salón 1061 | A-10 | `A-10-1061` |
| Aula 31 | A-3 | `A-3-31` |
| Salón 053 | A-5 | `A-5-053` |
| Salón 054 | A-5 | `A-5-054` |
| Salón 0851 | A-8 | `A-8-0851` |
| Salón 0953 | A-9 | `A-9-0953` |
| Salón 0955 | A-9 | `A-9-0955` |
| Servicios Escolares | B | `B-01` |
| Cancha de fútbol | D-3 | `D-3-01` |
| Explanada Principal | EXP | `EXP-01` |
| Centro de cómputo A | L-1 | `L-1-CCA` |
| Centro de cómputo B (CCB) | L-1 | `L-1-CCB` |
| Centro de cómputo G (CCG) | L-1 | `L-1-CCG` |
| Centro de cómputo M (CCM) | L-1 | `L-1-CCM` |
| Laboratorio de redes (LRA) | L-1 | `L-1-LRA` |
| Aula 60 | L-2 | `L-2-60` |
| Aula 61 | L-2 | `L-2-61` |
| Laboratorio de Química 41 | L-4 | `L-4-41` |
| Laboratorio de Mecatrónica | LM | `LM-01` |

### 1.3 Lugares del mapa por categoría (67)
Salen completos al tocar el chip de la categoría, y también por texto. Al tocarlos se abre el mapa en ese lugar.

**Baños** (22)

| Lugar | Edificio | Piso | Id en el mapa |
|---|---|---|---|
| Baño hombres | Edificio A2 | 1 | `bano_A2_1_01` |
| Baño mujeres | Edificio A2 | 1 | `bano_A2_1_02` |
| Baño hombres | Edificio A7 | 1 | `bano_A7_1_01` |
| Baño mujeres | Edificio A7 | 1 | `bano_A7_1_02` |
| Baño hombres | Edificio A9 | 1 | `bano_A9_1_01` |
| Baño mujeres | Edificio A9 | 1 | `bano_A9_1_02` |
| Servicio sanitario | Edificio D2 |  | `edificio_D2` |
| Baño | Edificio H | 1 | `bano_H_1_02` |
| Baño | Edificio H | 1 | `bano_H_1_01` |
| Baño hombres | Edificio K | 1 | `bano_K_1_01` |
| Baño mujeres | Edificio K | 1 | `bano_K_1_02` |
| Baño hombres | Edificio L1 | 1 | `bano_L1_1_01` |
| Baño mujeres | Edificio L1 | 1 | `bano_L1_1_02` |
| Baño hombres | Edificio L10 | 1 | `bano_L10_1_01` |
| Baño mujeres | Edificio L10 | 1 | `bano_L10_1_02` |
| Baño hombres (personal) | Edificio L10 | 2 | `bano_L10_2_01` |
| Baño mujeres (personal) | Edificio L10 | 2 | `bano_L10_2_02` |
| Baños (personal) | Edificio L7 | 1 | `bano_L7_1_01` |
| Baño hombres | Edificio T | 1 | `bano_T_1_01` |
| Baño mujeres | Edificio T | 1 | `bano_T_1_02` |
| Baño hombres | Ingeniería Industrial Norte | 1 | `bano_IIN_1_01` |
| Baño mujeres | Ingeniería Industrial Norte | 1 | `bano_IIN_1_02` |

**Cafeterías** (2)

| Lugar | Edificio | Piso | Id en el mapa |
|---|---|---|---|
| Cafetería | Edificio S |  | `edificio_S` |
| Aulas de Ing. Industrial y cafetería | Ingeniería Industrial Sur |  | `edificio_IIS` |

**Carreras** (9)

| Lugar | Edificio | Piso | Id en el mapa |
|---|---|---|---|
| Depto. Económico-Administrativo, cubículos | Edificio F |  | `edificio_F` |
| Unidad de posgrado e investigación | Edificio N |  | `edificio_N` |
| Coordinaciones de carrera y Planeación | Edificio R | 1 | `ofic_R_101` |
| Depto. Ing. Química, consejo estudiantil y servicio sanitario | Edificio T |  | `edificio_T` |
| Depto. de Ing. Química | Edificio T | 1 | `ofic_T_102` |
| Depto. Ing. Industrial | Edificio U |  | `edificio_U` |
| Depto. Sistemas y Computación | Edificio V |  | `edificio_V` |
| Depto. Sistemas y Computación | Edificio V | 1 | `ofic_V_101` |
| Depto. de Ciencias Básicas, cubículos Ing. Mecánica, almacén y lab. de física | Edificio X |  | `edificio_X` |

**Accesos** (10)

| Lugar | Edificio | Piso | Id en el mapa |
|---|---|---|---|
| Puerta 1 |  |  | `puerta_acceso_08` |
| Puerta 10 |  |  | `puerta_acceso_02` |
| Puerta 2 |  |  | `puerta_acceso_09` |
| Puerta 3 |  |  | `puerta_acceso_10` |
| Puerta 4 |  |  | `puerta_acceso_03` |
| Puerta 7 |  |  | `puerta_acceso_05` |
| Puerta 7-B |  |  | `puerta_acceso_04` |
| Puerta 8 |  |  | `puerta_acceso_06` |
| Puerta 9 |  |  | `puerta_acceso_01` |
| Puerta Av. Tecnológico |  |  | `puerta_acceso_07` |

**Servicios** (24)

| Lugar | Edificio | Piso | Id en el mapa |
|---|---|---|---|
| Bancas (Centro de Cómputo) |  |  | `poi_bancas_cc` |
| Caseta de vigilancia (Puerta 4) |  |  | `poi_caseta` |
| Audiovisual y sistema abierto | Edificio B |  | `edificio_B` |
| Biblioteca | Edificio H |  | `edificio_H` |
| Depto. de Recursos Humanos | Edificio I |  | `edificio_I` |
| Recursos Humanos 1 | Edificio I | 1 | `ofic_I_101` |
| Recursos Humanos 2 | Edificio I | 1 | `ofic_I_102` |
| Recursos Humanos 3 | Edificio I | 1 | `ofic_I_103` |
| Centro de Idiomas y Educación a Distancia | Edificio K |  | `edificio_K` |
| Administración Centro de Cómputo | Edificio L10 | 1 | `ofic_L10_101` |
| Coordinación Centro de Cómputo | Edificio L10 | 2 | `ofic_L10_201` |
| Centro de idiomas | Edificio M |  | `edificio_M` |
| Unidad administrativa (servicios escolares, planeación, subdirecciones) | Edificio R |  | `edificio_R` |
| Coordinaciones de carrera y Planeación | Edificio R | 1 | `ofic_R_101` |
| Servicios escolares, Dirección y Subdirección | Edificio R | 1 | `ofic_R_102` |
| Depto. Ing. Química, consejo estudiantil y servicio sanitario | Edificio T |  | `edificio_T` |
| Consejo estudiantil | Edificio T | 1 | `ofic_T_101` |
| Depto. de Extraescolares | Edificio V | 1 | `ofic_V_102` |
| Vinculación: servicio social, facturación y compras, desarrollo académico | Edificio de Vinculación |  | `edificio_VIN` |
| Facturación y compras | Edificio de Vinculación | 1 | `ofic_VIN_101` |
| Jefatura de Vinculación | Edificio de Vinculación | 1 | `ofic_VIN_102` |
| Servicio social | Edificio de Vinculación | 1 | `ofic_VIN_105` |
| Desarrollo Académico | Edificio de Vinculación | 2 | `ofic_VIN_201` |
| Oficinas de Vinculación | Edificio de Vinculación | 2 | `ofic_VIN_202` |

## 2. Barra de búsqueda dentro del mapa 3D (y también la principal)

Busca lo que está dibujado en el mapa: salones, laboratorios, oficinas y baños por id, nombre, número de aula («34») o clave corta («A6-134»), y los edificios del mapa por clave o nombre.

### 2.1 Salones (70)

| Nombre | Edificio | Piso | Clave corta | Id |
|---|---|---|---|---|
| Aula 2 | Edificio A1 | 1 | A1-102 | `salon_A1_102` |
| Aula 3 | Edificio A1 | 1 | A1-103 | `salon_A1_103` |
| Aula 4 | Edificio A1 | 1 | A1-104 | `salon_A1_104` |
| Aula 5 | Edificio A1 | 1 | A1-105 | `salon_A1_105` |
| Aula 6 | Edificio A1 | 1 | A1-106 | `salon_A1_106` |
| Aula 53 | Edificio A10 | 1 | A10-153 | `salon_A10_153` |
| Aula 54 | Edificio A10 | 1 | A10-154 | `salon_A10_154` |
| Aula 55 | Edificio A10 | 1 | A10-155 | `salon_A10_155` |
| Aula 56 | Edificio A10 | 1 | A10-156 | `salon_A10_156` |
| Aula 8 | Edificio A2 | 1 | A2-108 | `salon_A2_108` |
| Aula 9 | Edificio A2 | 1 | A2-109 | `salon_A2_109` |
| Aula 11 | Edificio A3 | 1 | A3-111 | `salon_A3_111` |
| Aula 12 | Edificio A3 | 1 | A3-112 | `salon_A3_112` |
| Aula 13 | Edificio A3 | 1 | A3-113 | `salon_A3_113` |
| Aula 14 | Edificio A3 | 1 | A3-114 | `salon_A3_114` |
| Aula 15 | Edificio A3 | 1 | A3-115 | `salon_A3_115` |
| Aula 20 | Edificio A4 | 1 | A4-120 | `salon_A4_120` |
| Aula 21 | Edificio A4 | 1 | A4-121 | `salon_A4_121` |
| Aula 22 | Edificio A4 | 1 | A4-122 | `salon_A4_122` |
| Aula 23 | Edificio A4 | 1 | A4-123 | `salon_A4_123` |
| Aula 24 | Edificio A4 | 1 | A4-124 | `salon_A4_124` |
| Aula 25 | Edificio A4 | 1 | A4-125 | `salon_A4_125` |
| Aula 26 | Edificio A4 | 1 | A4-126 | `salon_A4_126` |
| Aula 27 | Edificio A4 | 1 | A4-127 | `salon_A4_127` |
| Aula 28 | Edificio A5 | 1 | A5-128 | `salon_A5_128` |
| Aula 29 | Edificio A5 | 1 | A5-129 | `salon_A5_129` |
| Aula 30 | Edificio A5 | 1 | A5-130 | `salon_A5_130` |
| Aula 31 | Edificio A5 | 1 | A5-131 | `salon_A5_131` |
| Aula 32 | Edificio A5 | 1 | A5-132 | `salon_A5_132` |
| Aula 33 | Edificio A5 | 1 | A5-133 | `salon_A5_133` |
| Aula 34 | Edificio A6 | 1 | A6-134 | `salon_A6_134` |
| Aula 35 | Edificio A6 | 1 | A6-135 | `salon_A6_135` |
| Aula 36 | Edificio A6 | 1 | A6-136 | `salon_A6_136` |
| Aula 37 | Edificio A6 | 1 | A6-137 | `salon_A6_137` |
| Aula 38 | Edificio A6 | 1 | A6-138 | `salon_A6_138` |
| Aula 39 | Edificio A6 | 1 | A6-139 | `salon_A6_139` |
| Aula 41 | Edificio A7 | 1 | A7-141 | `salon_A7_141` |
| Aula 42 | Edificio A7 | 1 | A7-142 | `salon_A7_142` |
| Aula 43 | Edificio A7 | 1 | A7-143 | `salon_A7_143` |
| Aula 44 | Edificio A7 | 1 | A7-144 | `salon_A7_144` |
| Aula 45 | Edificio A8 | 1 | A8-145 | `salon_A8_145` |
| Aula 46 | Edificio A8 | 1 | A8-146 | `salon_A8_146` |
| Aula 47 | Edificio A8 | 1 | A8-147 | `salon_A8_147` |
| Aula 48 | Edificio A8 | 1 | A8-148 | `salon_A8_148` |
| Aula 49 | Edificio A8 | 1 | A8-149 | `salon_A8_149` |
| Aula 50 | Edificio A9 | 1 | A9-150 | `salon_A9_150` |
| Aula 51 | Edificio A9 | 1 | A9-151 | `salon_A9_151` |
| Sala audiovisual | Edificio B | 1 | B-101 | `salon_B_101` |
| Salón de Sistemas 1 | Edificio B | 1 | B-102 | `salon_B_102` |
| Salón de Sistemas 2 | Edificio B | 1 | B-103 | `salon_B_103` |
| Salón 1 Econ.-Admin. | Edificio F | 1 | F-101 | `salon_F_101` |
| Salón 2 Econ.-Admin. | Edificio F | 1 | F-102 | `salon_F_102` |
| Salas de Ciencias Básicas | Edificio G | 1 | G-101 | `salon_G_101` |
| Salón 1 Ciencias Básicas | Edificio G | 1 | G-102 | `salon_G_102` |
| Salón 2 Ciencias Básicas | Edificio G | 1 | G-103 | `salon_G_103` |
| Biblioteca Sala de lectura | Edificio H | 1 | H-101 | `salon_H_101` |
| Educación a distancia | Edificio K | 1 | K-101 | `salon_K_101` |
| Sala de conferencias A | Edificio K | 1 | K-102 | `salon_K_102` |
| Sala de conferencias B | Edificio K | 1 | K-103 | `salon_K_103` |
| Salón de idiomas 1 | Edificio K | 1 | K-104 | `salon_K_104` |
| Salón de idiomas 2 | Edificio K | 1 | K-105 | `salon_K_105` |
| CCA Aula A | Edificio L10 | 1 | L10-101 | `salon_L10_101` |
| CCB Aula B | Edificio L10 | 1 | L10-102 | `salon_L10_102` |
| CCC Aula C | Edificio L10 | 1 | L10-103 | `salon_L10_103` |
| CCD Aula D | Edificio L10 | 1 | L10-104 | `salon_L10_104` |
| Cómputo de libre uso | Edificio L10 | 1 | L10-105 | `salon_L10_105` |
| CCF Aula F | Edificio L10 | 2 | L10-201 | `salon_L10_201` |
| CCG Aula G | Edificio L10 | 2 | L10-202 | `salon_L10_202` |
| CCM Aula M | Edificio L10 | 2 | L10-203 | `salon_L10_203` |
| Sala de juntas | Edificio de Vinculación | 1 | VIN-101 | `salon_VIN_101` |

### 2.2 Laboratorios (7)

| Nombre | Edificio | Piso | Clave corta | Id |
|---|---|---|---|---|
| Taller de Ciencias Básicas | Edificio G | 1 | G-101 | `lab_G_101` |
| Laboratorio de aguas | Edificio L1 | 1 | L1-101 | `lab_L1_101` |
| Lab. análisis clínicos | Edificio L8 | 1 | L8-101 | `lab_L8_101` |
| Lab. análisis cuali/cuantitativo | Edificio L8 | 1 | L8-102 | `lab_L8_102` |
| LRA Lab. Redes A | Edificio L9 | 1 | L9-101 | `lab_L9_101` |
| LRB Lab. Redes B | Edificio L9 | 1 | L9-102 | `lab_L9_102` |
| LRC Lab. Redes C | Edificio L9 | 1 | L9-103 | `lab_L9_103` |

### 2.3 Oficinas (53)

| Nombre | Edificio | Piso | Clave corta | Id |
|---|---|---|---|---|
| Oficinas Econ.-Admin. | Edificio F | 1 | F-101 | `ofic_F_101` |
| Cubículos de maestros | Edificio G | 1 | G-101 | `ofic_G_101` |
| Oficinas Ciencias Básicas | Edificio G | 1 | G-102 | `ofic_G_102` |
| Recursos Humanos 1 | Edificio I | 1 | I-101 | `ofic_I_101` |
| Recursos Humanos 2 | Edificio I | 1 | I-102 | `ofic_I_102` |
| Recursos Humanos 3 | Edificio I | 1 | I-103 | `ofic_I_103` |
| Oficina del Lab. de aguas | Edificio L1 | 1 | L1-101 | `ofic_L1_101` |
| Administración Centro de Cómputo | Edificio L10 | 1 | L10-101 | `ofic_L10_101` |
| Coordinación Centro de Cómputo | Edificio L10 | 2 | L10-201 | `ofic_L10_201` |
| Coordinación SIE | Edificio L10 | 2 | L10-202 | `ofic_L10_202` |
| Jefatura | Edificio L7 | 1 | L7-101 | `ofic_L7_101` |
| Oficina 1 | Edificio L7 | 1 | L7-102 | `ofic_L7_102` |
| Oficina 2 | Edificio L7 | 1 | L7-103 | `ofic_L7_103` |
| Oficina 3 | Edificio L7 | 1 | L7-104 | `ofic_L7_104` |
| Oficina 4 | Edificio L7 | 1 | L7-105 | `ofic_L7_105` |
| Oficina 5 | Edificio L7 | 1 | L7-106 | `ofic_L7_106` |
| Oficina 6 | Edificio L7 | 1 | L7-107 | `ofic_L7_107` |
| Oficina 7 | Edificio L7 | 1 | L7-108 | `ofic_L7_108` |
| Oficina 8 | Edificio L7 | 1 | L7-109 | `ofic_L7_109` |
| Subjefatura | Edificio L7 | 1 | L7-110 | `ofic_L7_110` |
| Administración Lab. Redes | Edificio L9 | 1 | L9-101 | `ofic_L9_101` |
| Rack de servidores | Edificio L9 | 1 | L9-102 | `ofic_L9_102` |
| Coordinaciones de carrera y Planeación | Edificio R | 1 | R-101 | `ofic_R_101` |
| Servicios escolares, Dirección y Subdirección | Edificio R | 1 | R-102 | `ofic_R_102` |
| Consejo estudiantil | Edificio T | 1 | T-101 | `ofic_T_101` |
| Depto. de Ing. Química | Edificio T | 1 | T-102 | `ofic_T_102` |
| Oficina de Ing. Química | Edificio T | 1 | T-103 | `ofic_T_103` |
| Cubículo 1 | Edificio U | 1 | U-101 | `ofic_U_101` |
| Cubículo 2 | Edificio U | 1 | U-102 | `ofic_U_102` |
| Cubículo 3 | Edificio U | 1 | U-103 | `ofic_U_103` |
| Cubículo 4 | Edificio U | 1 | U-104 | `ofic_U_104` |
| Cubículo 5 | Edificio U | 1 | U-105 | `ofic_U_105` |
| Cubículo 6 | Edificio U | 1 | U-106 | `ofic_U_106` |
| Cubículo 7 | Edificio U | 1 | U-107 | `ofic_U_107` |
| Cubículo 8 | Edificio U | 1 | U-108 | `ofic_U_108` |
| Cubículo 9 | Edificio U | 1 | U-109 | `ofic_U_109` |
| Jefatura de Departamento | Edificio U | 1 | U-110 | `ofic_U_110` |
| Recepción | Edificio U | 1 | U-111 | `ofic_U_111` |
| Depto. Sistemas y Computación | Edificio V | 1 | V-101 | `ofic_V_101` |
| Depto. de Extraescolares | Edificio V | 1 | V-102 | `ofic_V_102` |
| Oficina de maestros | Edificio V | 1 | V-103 | `ofic_V_103` |
| Facturación y compras | Edificio de Vinculación | 1 | VIN-101 | `ofic_VIN_101` |
| Jefatura de Vinculación | Edificio de Vinculación | 1 | VIN-102 | `ofic_VIN_102` |
| Oficina 1 | Edificio de Vinculación | 1 | VIN-103 | `ofic_VIN_103` |
| Oficina 2 | Edificio de Vinculación | 1 | VIN-104 | `ofic_VIN_104` |
| Servicio social | Edificio de Vinculación | 1 | VIN-105 | `ofic_VIN_105` |
| Área de personal | Edificio de Vinculación | 1 | VIN-106 | `ofic_VIN_106` |
| Desarrollo Académico | Edificio de Vinculación | 2 | VIN-201 | `ofic_VIN_201` |
| Oficinas de Vinculación | Edificio de Vinculación | 2 | VIN-202 | `ofic_VIN_202` |
| Almacén | Edificio de Vinculación | 3 | VIN-301 | `ofic_VIN_301` |
| Depósito de vehículos | Edificio W | 1 | W-101 | `ofic_W_101` |
| Inventarios | Edificio W | 1 | W-102 | `ofic_W_102` |
| Mantenimiento | Edificio W | 1 | W-103 | `ofic_W_103` |

### 2.4 Baños (21)

| Nombre | Edificio | Piso | Clave corta | Id |
|---|---|---|---|---|
| Baño hombres | Edificio A2 | 1 | A2-01 | `bano_A2_1_01` |
| Baño mujeres | Edificio A2 | 1 | A2-02 | `bano_A2_1_02` |
| Baño hombres | Edificio A7 | 1 | A7-01 | `bano_A7_1_01` |
| Baño mujeres | Edificio A7 | 1 | A7-02 | `bano_A7_1_02` |
| Baño hombres | Edificio A9 | 1 | A9-01 | `bano_A9_1_01` |
| Baño mujeres | Edificio A9 | 1 | A9-02 | `bano_A9_1_02` |
| Baño | Edificio H | 1 | H-02 | `bano_H_1_02` |
| Baño | Edificio H | 1 | H-01 | `bano_H_1_01` |
| Baño hombres | Ingeniería Industrial Norte | 1 | IIN-01 | `bano_IIN_1_01` |
| Baño mujeres | Ingeniería Industrial Norte | 1 | IIN-02 | `bano_IIN_1_02` |
| Baño hombres | Edificio K | 1 | K-01 | `bano_K_1_01` |
| Baño mujeres | Edificio K | 1 | K-02 | `bano_K_1_02` |
| Baño hombres | Edificio L1 | 1 | L1-01 | `bano_L1_1_01` |
| Baño mujeres | Edificio L1 | 1 | L1-02 | `bano_L1_1_02` |
| Baño hombres | Edificio L10 | 1 | L10-01 | `bano_L10_1_01` |
| Baño mujeres | Edificio L10 | 1 | L10-02 | `bano_L10_1_02` |
| Baño hombres (personal) | Edificio L10 | 2 | L10-01 | `bano_L10_2_01` |
| Baño mujeres (personal) | Edificio L10 | 2 | L10-02 | `bano_L10_2_02` |
| Baños (personal) | Edificio L7 | 1 | L7-01 | `bano_L7_1_01` |
| Baño hombres | Edificio T | 1 | T-01 | `bano_T_1_01` |
| Baño mujeres | Edificio T | 1 | T-02 | `bano_T_1_02` |

### 2.5 Edificios del mapa (54)

| Nombre | Clave | Pisos | Id |
|---|---|---|---|
| Edificio A1 | A1 | 1 | `edificio_A1` |
| Edificio A10 | A10 | 1 | `edificio_A10` |
| Edificio A2 | A2 | 1 | `edificio_A2` |
| Edificio A3 | A3 | 1 | `edificio_A3` |
| Edificio A4 | A4 | 1 | `edificio_A4` |
| Edificio A5 | A5 | 1 | `edificio_A5` |
| Edificio A6 | A6 | 1 | `edificio_A6` |
| Edificio A7 | A7 | 1 | `edificio_A7` |
| Edificio A8 | A8 | 1 | `edificio_A8` |
| Edificio A9 | A9 | 1 | `edificio_A9` |
| Alberca | ALBERCA | 1 | `edificio_ALBERCA` |
| Edificio B | B | 1 | `edificio_B` |
| Edificio C | C | 1 | `edificio_C` |
| Edificio D1 | D1 | 1 | `edificio_D1` |
| Edificio D2 | D2 | 1 | `edificio_D2` |
| Edificio D3 | D3 | 1 | `edificio_D3` |
| Depósito de agua | DA | 1 | `edificio_DA` |
| Edificio F | F | 1 | `edificio_F` |
| Edificio G | G | 1 | `edificio_G` |
| Edificio G1 | G1 | 1 | `edificio_G1` |
| Gradas del campo de béisbol | GRB | 1 | `edificio_GRB` |
| Edificio H | H | 1 | `edificio_H` |
| Edificio I | I | 1 | `edificio_I` |
| Núcleo de escaleras y elevador (Ing. Industrial) | IIC | 3 | `edificio_IIC` |
| Ingeniería Industrial Norte | IIN | 3 | `edificio_IIN` |
| Ingeniería Industrial Sur | IIS | 3 | `edificio_IIS` |
| Edificio J | J | 1 | `edificio_J` |
| Edificio K | K | 3 | `edificio_K` |
| Edificio L1 | L1 | 1 | `edificio_L1` |
| Edificio L10 | L10 | 2 | `edificio_L10` |
| Edificio L11 | L11 | 1 | `edificio_L11` |
| Edificio L2 | L2 | 1 | `edificio_L2` |
| Edificio L3 | L3 | 2 | `edificio_L3` |
| Edificio L4 | L4 | 2 | `edificio_L4` |
| Edificio L5 | L5 | 1 | `edificio_L5` |
| Edificio L6 | L6 | 1 | `edificio_L6` |
| Edificio L7 | L7 | 1 | `edificio_L7` |
| Edificio L8 | L8 | 1 | `edificio_L8` |
| Edificio L9 | L9 | 1 | `edificio_L9` |
| Laboratorio de Control de Calidad | LIC | 1 | `edificio_LIC` |
| Laboratorio de Manufactura y Métodos | LII | 2 | `edificio_LII` |
| Edificio M | M | 1 | `edificio_M` |
| Edificio N | N | 2 | `edificio_N` |
| Edificio O | O | 2 | `edificio_O` |
| Pórticos (Puerta 1) | PORTICOS | 1 | `edificio_PORTICOS` |
| Edificio R | R | 2 | `edificio_R` |
| Edificio S | S | 1 | `edificio_S` |
| Edificio T | T | 1 | `edificio_T` |
| Taller de Procesos Industriales | TII | 1 | `edificio_TII` |
| Edificio U | U | 1 | `edificio_U` |
| Edificio V | V | 1 | `edificio_V` |
| Edificio de Vinculación | VIN | 3 | `edificio_VIN` |
| Edificio W | W | 1 | `edificio_W` |
| Edificio X | X | 1 | `edificio_X` |

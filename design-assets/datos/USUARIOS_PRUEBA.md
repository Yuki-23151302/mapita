# Cuentas de prueba (modo local)

El inicio de sesión todavía usa una base de datos local (Firebase solo recibe
los reportes y envía avisos). Las cuentas se crean la primera vez que se abre la
app (`data/seed/DatabaseSeeder.kt`).

**Cuentas personales** (Elvia, Natalia, maestro Fernando Robles y administrador):
la contraseña de cada una está en `cuentas.properties`, en la raíz del proyecto.
Ese archivo no se sube a git; la app solo guarda un hash.

**Resto de las cuentas:** `Mapita2026`

| Rol | Número de control | Nombre | Uso en pruebas |
|---|---|---|---|
| Alumna 🔑 | `23151302` | Elvia Yuridia Flores Dueñas (horario real de 7.º semestre ITIC) | CP-01, horario, asistencia, aviso de cambio de salón, justificantes, reportes |
| Alumna 🔑 | `23151271` | Natalia Macías Puentes | Mismo grupo que Elvia |
| Alumno | `20150003` … `20150008` | Compañeros ficticios | Pase de lista (8 alumnos en total) |
| Alumno **inactivo** | `20150099` | Carlos Méndez Ruiz | CP-13: no puede iniciar sesión |
| Maestro | `90010001` | M.C. María Magdalena Becerra López | Taller de Investigación II |
| Maestro 🔑 | `90010002` | M.C. Fernando Robles Casillas | Desarrollo de Aplicaciones para Dispositivos |
| Maestro | `90010003` | Lic. Ruth Mayeli Ponce Rosales | Sistemas Operativos II (tiene el aviso de cambio de salón) |
| Maestro | `90010004` | Lic. Jorge Humberto Dzul Bermejo | Cómputo en la Nube |
| Maestro | `90010005` | Lic. Cynthia Vanessa Tejeda Pérez | Negocios Electrónicos I |
| Maestro | `90010006` | Dr. Héctor Jesús Macías Figueroa | Redes Emergentes |
| Maestro | `90010007` | Doc. Ricardo Mendoza González | Interacción Humano Computadora |
| Administrador 🔑 | `99000001` | Coordinación mapITA | Panel, usuarios, eventos, reportes, mapa |

- Correo institucional de cada cuenta: `l<número de control>@aguascalientes.tecnm.mx`
  (sirve para probar «¿Olvidaste tu contraseña?»).
- Para volver a los datos iniciales: *Ajustes del sistema → Apps → mapITA →
  Almacenamiento → Borrar datos*.
- Los números de control son de prueba; estas cuentas **no existen** en ningún servidor.

🔑 = contraseña personal en `cuentas.properties` (si el archivo no existe al compilar, esas cuentas usan `Mapita2026`).

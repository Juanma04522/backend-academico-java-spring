# Reto U10 — "mi expediente" con acceso por objeto

## Regla de acceso (se define antes de implementar)

1. **La identidad sale del principal autenticado**, nunca de un dato que envía el cliente.
   `GET /api/v1/mi-expediente` no recibe usuario ni matrícula: usa `Authentication.getName()`.
   Un parámetro como `?matricula=OTRO` se ignora (la prueba lo demuestra).
2. **Acceso a un expediente concreto** (`GET /api/v1/expedientes/{matricula}`):
   se permite si el solicitante es **el propietario** (su nombre de usuario coincide con la matrícula,
   sin distinguir mayúsculas) **o** tiene el rol `ADMIN`. En cualquier otro caso: **403**.
3. Convención del laboratorio: el nombre de usuario de una cuenta ALUMNO es su matrícula. Las
   cuentas de ejemplo están en `SecurityConfig` (`alumno`, `docente`, `admin`).

El rol solo dice *qué tipo de usuario es*; la regla por objeto dice *si ese recurso es suyo*.
Por eso `hasRole("ALUMNO")` no basta: cualquier alumno vería el expediente de cualquier otro.

## Qué se agregó

| Archivo | Cambio |
|---|---|
| `controller/ExpedienteController.java` | Nuevo. Dos GET con la regla de arriba. |
| `service/AlumnoService.java` | Método `buscarPorMatricula` (canónica: sin espacios y en mayúsculas). |
| `config/SecurityConfig.java` | Línea nueva: esos GET solo exigen estar autenticado; la regla por objeto va en el controlador. |
| `test/.../ExpedienteSeguridadTest.java` | Casos: sin credenciales (401), propietario (200), ajeno (403), docente no propietario (403), admin (200), identidad por principal. |

## Decisiones y límites

- Responde **403** al ajeno. Devolver 404 ocultaría que el expediente existe; es una decisión de
  política (aquí se prefirió ser explícito).
- La comprobación de propiedad vive en el controlador para no depender de seguridad por método
  (`@PreAuthorize`), que no está activada en el proyecto.
- `buscarPorMatricula` filtra la lista completa: basta para el laboratorio, pero con muchos alumnos
  convendría una consulta por matrícula en el repositorio.
- Credenciales de ejemplo solo para laboratorio; no son apropiadas para producción.

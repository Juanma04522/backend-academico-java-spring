# Reto U05 — filtro opcional de estatus

## Qué se agregó

| Archivo | Cambio |
|---|---|
| `controller/AlumnoController.java` | `GET /api/v1/alumnos` acepta `?estatus=ACTIVO` o `?estatus=BAJA` (opcional). |
| `service/AlumnoService.java` | `listar(EstatusAlumno estatus)`: filtra con un `Stream` sobre la lista del repositorio. |
| `test/.../service/FiltroEstatusTest.java` | Cuatro pruebas: sin filtro, ACTIVO, BAJA y que consultar no modifica el repositorio. |
| `requests.http` | Tres peticiones `### Reto:`. |

## Contrato

- **Sin filtro:** igual que antes, 200 con todos los alumnos. `listar(null)` devuelve exactamente lo mismo que `listar()`.
- **Con filtro:** 200 con los alumnos de ese estatus; si no hay, 200 con `[]` (una colección vacía no es un error).
- **Valor inválido** (`?estatus=OTRO`): Spring no puede convertirlo al enum y responde 400.

## Por qué consultar no modifica el repositorio

`buscarTodos()` devuelve una copia inmutable (`List.copyOf`) y el `Stream` solo lee y crea una lista nueva
con `toList()`. La prueba `consultarNoModificaElRepositorio` compara el contenido antes y después de filtrar.

## Resultados esperados de las tres peticiones

Después de crear A001 (y, si quieres, otro alumno) con `requests.http`:

1. `GET /alumnos` → 200 con todos los alumnos creados.
2. `GET /alumnos?estatus=ACTIVO` → 200 con los mismos alumnos, porque todo alumno nuevo nace `ACTIVO`.
3. `GET /alumnos?estatus=BAJA` → 200 con `[]`. En esta etapa la API no tiene una operación para dar de baja,
   así que no hay alumnos en `BAJA` por HTTP. La prueba `filtraBajas` sí cubre ese caso guardando un alumno
   `BAJA` directamente en el repositorio.

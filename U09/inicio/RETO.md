# Reto U09 — dos pruebas que detectan problemas distintos

## Qué se agregó

| Archivo | Qué comprueba |
|---|---|
| `src/test/java/.../controller/CreacionHttpTest.java` | `POST /api/v1/alumnos` responde **201** con `Location: /api/v1/alumnos/{id}` correcto. |
| `src/test/java/.../repository/UnicidadPostgresTest.java` | La restricción `uk_alumnos_matricula` de **PostgreSQL real** rechaza una matrícula repetida y se traduce a `MatriculaDuplicadaException`. |

La segunda requiere Docker iniciado (Testcontainers).

## Por qué detectan problemas distintos

- **`CreacionHttpTest`** vive en la frontera HTTP: el servicio está simulado (`@MockitoBean`). Si el
  controlador devolviera 200 en vez de 201, o armara mal el `Location`, falla. No toca la base.
- **`UnicidadPostgresTest`** vive en la frontera con la base: llama directo al adaptador JPA y se
  salta la comprobación previa `existePorMatricula` del servicio. Solo falla si la restricción única
  del esquema o su traducción a excepción de dominio se rompen. No pasa por HTTP.

Un test con datos simulados jamás vería una restricción de PostgreSQL; un test de base jamás vería
un `Location` mal armado. Cada uno cubre una falla que el otro no puede ver.

## Demostración de que cada prueba falla por la razón esperada

Hazlo tú, una a la vez, y restaura después (`git checkout .` o deshaciendo el cambio):

1. **HTTP.** En `AlumnoController.crear`, cambia `"/api/v1/alumnos/"` por `"/alumnos/"`.
   Ejecuta `./mvnw test -Dtest=CreacionHttpTest`: falla en `header().string("Location", ...)`.
   `UnicidadPostgresTest` sigue pasando. Restaura.
2. **Unicidad.** En `AlumnoJpaAdapter.guardar`, cambia `"uk_alumnos_matricula"` por otro nombre.
   Ejecuta `./mvnw test -Dtest=UnicidadPostgresTest`: falla porque llega `DataIntegrityViolationException`
   y no `MatriculaDuplicadaException`. `CreacionHttpTest` sigue pasando. Restaura.

Anota el mensaje de fallo de cada caso: esa es la evidencia que pide el reto.

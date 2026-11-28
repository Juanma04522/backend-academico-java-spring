# Reto U11 — clave de idempotencia para crear alumnos

## Diseño

**Problema.** Si el cliente reintenta un `POST` (timeout, doble clic), no debe crear dos alumnos
ni recibir un error confuso. Con la misma clave debe obtener el resultado de la primera vez.

**Tabla** (`V3__idempotencia_creacion.sql`):

| Columna | Papel |
|---|---|
| `clave` (PK) | Valor del encabezado `Idempotency-Key`. **La restricción única es la PK.** |
| `huella` | SHA-256 del contenido canónico (matrícula en mayúsculas y sin espacios, nombre, correo). |
| `alumno_id` | Alumno creado por la primera solicitud (FK, `ON DELETE CASCADE`). |
| `creada` | Marca de tiempo, útil para una futura limpieza por antigüedad. |

**Huella.** Distingue "reintento legítimo" de "reutilizar la clave para otra cosa". Mismo contenido
canónico → reintento; distinto → error.

**Transacción** (`CreacionIdempotenteService.crear`, una sola `@Transactional`):

1. `INSERT ... ON CONFLICT (clave) DO NOTHING` **reclama** la clave.
2. Si insertó 1 fila, esta solicitud es la dueña: crea el alumno, guarda su id en la fila y confirma.
3. Si insertó 0, la clave ya existe: lee la fila. Si la huella difiere lanza
   `ClaveIdempotenciaReutilizadaException`; si coincide devuelve el alumno ya creado.

**Dos solicitudes simultáneas.** La segunda `INSERT` sobre la misma PK **espera dentro de PostgreSQL**
a que la primera transacción confirme o revierta. Si confirma, la segunda recibe 0 filas y repite el
resultado. Si la primera falla (por ejemplo matrícula duplicada) y revierte, la fila desaparece y la
segunda intenta crear por su cuenta. No depende de memoria de la aplicación.

**Respuesta de una repetición** (diseño para el controlador): mismo cuerpo que la creación original,
estado `200 OK` en lugar de `201` y encabezado `Idempotency-Replayed: true`. Clave reutilizada con otro
contenido: `409` con código propio, por ejemplo `CLAVE_IDEMPOTENCIA_REUTILIZADA`.

## Por qué no una variable singleton en memoria

Un `Map` estático se pierde al reiniciar, no se comparte entre instancias y no es atómico frente a la
base: dos instancias crearían dos alumnos. La unicidad debe vivir donde viven los datos.

## Qué se agregó

| Archivo | Cambio |
|---|---|
| `db/migration/V3__idempotencia_creacion.sql` | Tabla de claves. |
| `exception/ClaveIdempotenciaReutilizadaException.java` | Clave con contenido distinto. |
| `service/CreacionIdempotenteService.java` | Lógica descrita arriba. |
| `test/.../IdempotenciaConcurrenteTest.java` | Dos solicitudes simultáneas con la misma clave; misma clave con distinto contenido; repetición secuencial. |

La prueba usa `CountDownLatch` y PostgreSQL real (Docker iniciado).

## Pendiente (siguiente paso, no incluido)

Conectar el encabezado `Idempotency-Key` en `AlumnoController.crear` y mapear la excepción a 409 en
`GlobalExceptionHandler`. Se dejó fuera para no alterar el contrato publicado ni las pruebas de
controlador existentes; el reto pide diseñar y probar primero.

Limitación: dos hilos y una ejecución no demuestran todos los entrelazados posibles.

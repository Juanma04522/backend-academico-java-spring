# Reto U04 — dos altas simultáneas con la misma matrícula

## Qué se agregó

| Archivo | Para qué |
|---|---|
| `src/test/java/.../service/AltaConcurrenteTest.java` | Dos tareas Java intentan crear la matrícula `A001` al mismo tiempo. |

## Cómo funciona la prueba

- Cada tarea avisa que está lista (`listos.countDown()`) y espera la señal de salida (`salida.await()`).
  Cuando las dos están listas, la prueba abre `salida` y ambas llaman a `AlumnoService.crear` casi a la vez.
- La prueba espera con `await` y `Future.get` con tiempo límite, no con `Thread.sleep`.
- **Evidencia:** los resultados ordenados son exactamente `["CONFLICTO", "CREADO"]` y el repositorio
  tiene **un solo** registro.

## Por qué hay exactamente un registro

`AlumnoService.crear` revisa primero `existePorMatricula` y luego llama a `guardar`. Esa revisión previa no
es atómica: las dos tareas pueden pasarla. Lo que protege la regla es que `AlumnoRepositoryEnMemoria.guardar`
es `synchronized` y vuelve a comprobar la matrícula **dentro** del mismo bloqueo en el que inserta. La
segunda tarea entra cuando la primera ya guardó y recibe `MatriculaDuplicadaException`.

## Por qué un contador atómico aislado no lo demostraría

Un `AtomicInteger` solo garantiza que *un número* se incremente sin perder actualizaciones. La propiedad
que importa es otra: *comprobar que la matrícula no existe y guardarla* debe ocurrir como una sola operación
sobre el mismo estado. Contar "intentos" con un atómico no dice nada de si quedaron uno o dos alumnos con
la misma matrícula; hay que observar el repositorio.

## Límite

La prueba ejercita **un** entrelazado de dos hilos. Que pase no demuestra que todos los entrelazados posibles
sean correctos; la garantía viene del diseño (`synchronized` con comprobación y escritura juntas), y la
prueba solo da evidencia de que ese diseño se comporta como se espera en este caso.

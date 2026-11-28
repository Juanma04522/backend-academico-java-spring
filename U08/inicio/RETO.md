# Reto U08 — admisiones simultáneas con un solo lugar

## Qué se agregó

| Archivo | Para qué |
|---|---|
| `pom.xml` | Dependencias de prueba `testcontainers-junit-jupiter` y `testcontainers-postgresql` (2.0.5), las mismas que usa U09. |
| `src/test/java/.../service/InscripcionConcurrenteTest.java` | Prueba de dos hilos contra PostgreSQL real. |

Requiere Docker iniciado: la prueba levanta un PostgreSQL efímero.

## Cómo funciona la prueba

1. Se crean dos alumnos distintos y una materia con **cupo 1**.
2. Dos tareas Java llaman al bean real `InscripcionService.inscribir`.
3. Un `CountDownLatch` (`listos`) asegura que ambas ya están en marcha y otro (`salida`) las
   suelta al mismo tiempo, sin `Thread.sleep`.
4. Resultado esperado: una devuelve `OK`, la otra `SIN_CUPO`, y `countByMateriaId` vale 1.

## Dónde esperan los hilos

`InscripcionService.inscribir` empieza con `materias.bloquearPorId(...)`, que ejecuta un
`SELECT ... FOR UPDATE` (`PESSIMISTIC_WRITE`) sobre la fila de la materia. La transacción que
llega segunda **espera dentro de PostgreSQL**, en esa consulta, hasta que la primera hace commit.
Cuando se libera, ya ve la inscripción confirmada, `count >= cupo` y responde `SIN_CUPO`.

## Qué distingue exclusión en PostgreSQL de un bloqueo local de Java

- Un `synchronized` o un `ReentrantLock` solo excluye hilos **de la misma JVM**. Con dos
  instancias de la aplicación, ambas entrarían a la vez.
- El bloqueo de fila vive en la base de datos y excluye a **cualquier cliente**: otro proceso,
  otra instancia o una consola SQL. La evidencia es que el hilo espera en la consulta
  (en `pg_stat_activity` aparece `wait_event_type = Lock`) y que el resultado correcto se
  mantiene aunque el código Java no use ningún monitor.
- Además, el bloqueo se libera con commit o rollback de la transacción, no con salir de un método.

Limitación: dos hilos y una ejecución no prueban todos los entrelazados posibles; demuestran el
mecanismo en este caso.

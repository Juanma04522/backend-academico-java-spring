# Entrega U12 — Backend académico

Sistema Spring Boot 4.1.0 + PostgreSQL 17, empaquetado con Docker Compose.
Todo lo de este documento se repite desde una terminal, sin depender de un IDE.

## 1. Requisitos

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | **25** (el proyecto compila para **Java 21**: `maven.compiler.release=21`) | Compilar y probar |
| Docker Desktop | iniciado | Pruebas con Testcontainers y `docker compose` |
| PowerShell | 5.1 o superior (Windows) | Script de demostración |

Comprobación: `java -version` debe mostrar 25 y `docker version` debe mostrar cliente y servidor.

## 2. Carpeta limpia y construcción

```powershell
git clone <url-del-repositorio> entrega-u12
cd entrega-u12\U12\inicio
.\mvnw.cmd clean test package
```

Debe terminar con `BUILD SUCCESS` y generar `target\backend-academico-0.0.12-SNAPSHOT.jar`.
El `Dockerfile` copia ese JAR, por eso la construcción Maven va **antes** de `docker compose build`.

## 3. Inicio

```powershell
docker compose build
docker compose up -d
docker compose ps
docker compose logs app
```

`docker compose ps` debe mostrar `postgres` como `healthy` y `app` en ejecución en el puerto 8080.
En los logs de `app` debe verse `Started BackendAcademicoApplication`.

## 4. Evidencia repetible

Con la aplicación arriba:

```powershell
Start-Transcript -Path evidencia-u12.txt
.\entrega\demostracion.ps1 -ConFallaPostgres
Stop-Transcript
```

Si PowerShell bloquea el script: `powershell -ExecutionPolicy Bypass -File .\entrega\demostracion.ps1 -ConFallaPostgres`.

El script imprime una línea por observación (`esperado`, `obtenido`, `OK` o `FALLO`) y un resumen final.

| Observación | Código esperado |
|---|---|
| Éxito: crear alumno | 201 |
| Validación: datos inválidos | 400 |
| Ausencia: alumno inexistente | 404 |
| Conflicto: matrícula repetida | 409 |
| Seguridad 1: sin credenciales | 401 |
| Seguridad 2: rol insuficiente (ALUMNO crea) | 403 |
| Seguridad 3: sin token CSRF (DOCENTE) | 403 |
| Métricas sin rol ADMIN | 403 |
| Expediente ajeno como ALUMNO / como ADMIN | 403 / 200 |

Los dos rechazos de seguridad de **causa distinta** son el 403 por rol (el token CSRF es correcto,
falta el rol) y el 403 por CSRF (el rol es correcto, falta el token). El 401 es una tercera causa:
no hay identidad.

## 5. Falla controlada de PostgreSQL y readiness

Con `-ConFallaPostgres` el script ejecuta `docker compose stop postgres`, observa y vuelve a iniciarlo.
Manualmente:

```powershell
docker compose stop postgres
curl.exe -i http://localhost:8080/actuator/health/readiness
curl.exe -i http://localhost:8080/actuator/health/liveness
docker compose start postgres
```

**Qué ocurre.**

- **Readiness** incluye el indicador `db` (`management.endpoint.health.group.readiness.include=readinessState,db`).
  Sin PostgreSQL pasa a **DOWN** (HTTP 503): la instancia deja de ser candidata a recibir tráfico.
- **Liveness** sigue en **UP** (200): el proceso está sano y no tiene sentido reiniciarlo.
  Si liveness dependiera de la base, una caída de PostgreSQL reiniciaría todas las instancias a la vez
  sin resolver la causa.
- Al volver PostgreSQL, el pool de conexiones se restablece y readiness regresa a **UP** sin reiniciar la app.

El tiempo de recuperación depende del pool y de la red; por eso el script espera hasta 2 minutos.

## 6. Decisión sobre la caché

**Decisión:** conservar la caché local solo para lecturas del catálogo de alumnos (`buscar`, `listar`)
y mantener **fuera** de ella la inscripción y el cupo.

Argumento:

- `@CacheEvict(allEntries = true)` en cada escritura mantiene la lista coherente en una sola instancia.
- **Riesgos que no resuelve:** es una caché por JVM (con dos contenedores cada uno tiene la suya, y
  una escritura en uno no invalida la otra), no tiene TTL ni tamaño máximo, y una lectura concurrente puede
  publicar un valor antiguo en ciertos entrelazados.
- Por eso **no** se usa para decidir cupo: `InscripcionService` consulta la base bajo bloqueo de fila.
- No se cachea nada dependiente del solicitante (`mi-expediente`, `expedientes/{matricula}`): la clave
  tendría que incluir la identidad y un error mezclaría datos entre personas.
- Para producción con varias instancias: quitar la caché o usar una con TTL y límite (por ejemplo Caffeine)
  o una compartida, y revisar la política de invalidación.

## 7. Mejora de acceso por propietario

Se agregó `GET /api/v1/mi-expediente` y `GET /api/v1/expedientes/{matricula}`
(`controller/ExpedienteController.java`):

- La identidad sale del **principal autenticado**, no de un parámetro.
- Un expediente concreto solo lo ve su **propietario** (usuario = matrícula) o un **ADMIN**; el resto recibe 403.
- Convención del laboratorio: el nombre de usuario de una cuenta ALUMNO es su matrícula.
- Cubierto por `ExpedienteSeguridadTest` (propietario, ajeno, docente no propietario, admin).

## 8. Cierre

```powershell
docker compose down
```

**No uses `-v`** si quieres conservar los datos: el volumen `datos_academicos` es persistencia, **no** un backup.
Un respaldo real exige una copia recuperable y una prueba de restauración.

## 9. Credenciales de laboratorio

`alumno/alumno123`, `docente/docente123` y `admin/admin123`, y la base `academico/academico`, son cuentas
públicas de práctica. No son apropiadas para producción.

## Límites de esta entrega

- La caché y las tareas programadas se comportan por instancia: `@Scheduled` no garantiza ejecución
  única en un clúster.
- Un health `UP` demuestra las condiciones de sus indicadores, no que todas las reglas académicas funcionen.
- TLS y la propiedad por recurso en el resto de operaciones siguen requiriendo decisiones propias.

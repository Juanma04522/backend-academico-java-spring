# Reto U07 — migración nueva sin reescribir V1

## Qué se agregó

| Archivo | Para qué |
|---|---|
| `src/main/resources/db/migration/V2__nombre_no_vacio.sql` | Agrega `CHECK (LENGTH(TRIM(nombre)) > 0)` con `ALTER TABLE`. |

`V1__crear_alumnos.sql` no se tocó. No hay pruebas nuevas: `./mvnw test` sigue sin requerir Docker,
como diseña el manual para esta unidad. La comprobación se hace contra PostgreSQL real, como
indica "Comprobación del resultado".

## Por qué no se edita V1

Flyway guarda en `flyway_schema_history` el checksum de cada migración aplicada. Si se
edita V1 después de aplicarla, `validate` falla (checksum distinto). Un cambio de esquema
nuevo es una versión nueva (V2). Así la base con datos sigue siendo la misma: `ALTER TABLE`
modifica la tabla existente, no la recrea.

## Cómo comprobarlo (Docker Desktop iniciado, en `U07\inicio`)

```powershell
docker compose up -d
docker compose ps
.\mvnw.cmd spring-boot:run
```

Con la app corriendo en otra terminal:

1. **Historial de Flyway:**
   ```powershell
   docker compose exec postgres psql -U academico -d academico -c "SELECT installed_rank, version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
   ```
   Debe mostrar V1 y V2 con `success = t`.
2. **Los datos se conservan (la tabla no se recreó).** Antes de agregar V2 crea un alumno por HTTP
   (`requests.http`), luego arranca con V2 y consúltalo: sigue ahí con el mismo `id`.
   Para ver el efecto más claramente, usa una copia de laboratorio: arranca primero sin el archivo V2
   (muévelo fuera de la carpeta), crea el alumno, detén la app, devuelve V2 y arranca otra vez.
3. **La restricción funciona:**
   ```powershell
   docker compose exec postgres psql -U academico -d academico -c "INSERT INTO alumnos(matricula,nombre,correo,estatus) VALUES ('Z1','   ','z@u.mx','ACTIVO');"
   ```
   Debe responder `violates check constraint "ck_nombre_no_vacio"`.

## Qué pasa si ya existen filas incompatibles

El `ALTER TABLE ... ADD CONSTRAINT CHECK` revisa las filas existentes y **falla** si alguna
tiene el nombre en blanco. Flyway no corrige datos por sí solo.

- En PostgreSQL el DDL es transaccional: la migración se revierte por completo y no queda registrada
  como aplicada. La aplicación no arranca hasta resolverlo.
- En motores sin DDL transaccional Flyway la registra como fallida y hay que repararla.
- La salida es limpiar los datos en una migración previa (`UPDATE`) o agregar la restricción con
  `NOT VALID` y validarla después de corregir (`ALTER TABLE ... VALIDATE CONSTRAINT`, solo PostgreSQL).

Trabaja sobre una copia de laboratorio, como pide el manual.
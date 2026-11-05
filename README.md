# Backend Académico · Java 21 + Spring Boot

Prácticas del curso de **Desarrollo Web Back-end**, organizadas por unidad.
Referencia del curso: https://gustavoordz.github.io/manual-backend-java-spring/

**Entorno:** JDK 25 (compila a Java 21) · Spring Boot 4.1.0 · Maven

## Estructura

Cada unidad tiene dos proyectos Maven independientes:

```
U0X/
├── inicio/      proyecto de trabajo de la unidad
└── solucion/    proyecto resuelto de la unidad
```

| Unidad | Proyectos |
|--------|-----------|
| U01 | [`inicio`](U01/inicio) · [`solucion`](U01/solucion) |
| U02 | [`inicio`](U02/inicio) · [`solucion`](U02/solucion) |
| U03 | [`inicio`](U03/inicio) · [`solucion`](U03/solucion) |
| U04 | [`inicio`](U04/inicio) · [`solucion`](U04/solucion) |
| U05 | [`inicio`](U05/inicio) · [`solucion`](U05/solucion) |
| U06 | [`inicio`](U06/inicio) · [`solucion`](U06/solucion) — validación y contrato de errores |

Cada unidad parte de lo construido en la anterior.

## Ejecutar un proyecto

```bash
cd U06/inicio
./mvnw test                # Windows: .\mvnw.cmd test
./mvnw spring-boot:run     # Windows: .\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080/api/v1/alumnos`. Las peticiones de prueba
están en `requests.http` de cada proyecto (VS Code con REST Client o IntelliJ).

> U01 no es un proyecto web: es una clase de verificación del entorno.

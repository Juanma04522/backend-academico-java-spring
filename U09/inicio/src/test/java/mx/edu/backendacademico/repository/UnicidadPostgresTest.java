package mx.edu.backendacademico.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import mx.edu.backendacademico.exception.MatriculaDuplicadaException;
import mx.edu.backendacademico.repository.jpa.AlumnoJpaAdapter;
import mx.edu.backendacademico.repository.jpa.AlumnoSpringDataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
class UnicidadPostgresTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired AlumnoJpaAdapter adaptador;
    @Autowired AlumnoSpringDataRepository alumnos;

    @Test
    void laRestriccionUnicaDePostgresRechazaLaMatriculaRepetida() {
        adaptador.guardar(new Alumno(null, "UNI1", "Ada", "ada@u.mx", EstatusAlumno.ACTIVO));

        var error = assertThrows(MatriculaDuplicadaException.class, () ->
            adaptador.guardar(new Alumno(null, "UNI1", "Otra", "otra@u.mx", EstatusAlumno.ACTIVO)));

        assertTrue(error.getMessage().contains("UNI1"));
        assertEquals(1, alumnos.findAll().stream()
            .filter(a -> a.toDomain().matricula().equals("UNI1")).count());
    }
}

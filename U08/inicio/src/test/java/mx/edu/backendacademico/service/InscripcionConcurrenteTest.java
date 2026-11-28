package mx.edu.backendacademico.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import mx.edu.backendacademico.exception.OperacionAcademicaException;
import mx.edu.backendacademico.repository.jpa.AlumnoEntity;
import mx.edu.backendacademico.repository.jpa.AlumnoSpringDataRepository;
import mx.edu.backendacademico.repository.jpa.InscripcionRepository;
import mx.edu.backendacademico.repository.jpa.MateriaEntity;
import mx.edu.backendacademico.repository.jpa.MateriaRepository;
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
class InscripcionConcurrenteTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired AlumnoSpringDataRepository alumnos;
    @Autowired MateriaRepository materias;
    @Autowired InscripcionRepository inscripciones;
    @Autowired InscripcionService servicio;

    private Callable<String> intento(Long alumnoId, Long materiaId,
                                     CountDownLatch listos, CountDownLatch salida) {
        return () -> {
            listos.countDown();
            salida.await();
            try {
                servicio.inscribir(alumnoId, materiaId);
                return "OK";
            } catch (OperacionAcademicaException ex) {
                return ex.getCodigo();
            }
        };
    }

    @Test
    void dosAdmisionesSimultaneasParaUnSoloLugarPersistenUnaYRechazanOtra() throws Exception {
        var ada = alumnos.saveAndFlush(new AlumnoEntity(
            new Alumno(null, "CONC1", "Ada", "ada@u.mx", EstatusAlumno.ACTIVO)));
        var emmy = alumnos.saveAndFlush(new AlumnoEntity(
            new Alumno(null, "CONC2", "Emmy", "emmy@u.mx", EstatusAlumno.ACTIVO)));
        var materia = materias.saveAndFlush(new MateriaEntity("CONC101", "Concurrencia", 4, 1));

        var listos = new CountDownLatch(2);
        var salida = new CountDownLatch(1);
        List<String> resultados = new ArrayList<>();

        try (var pool = Executors.newFixedThreadPool(2)) {
            Future<String> a = pool.submit(intento(ada.getId(), materia.getId(), listos, salida));
            Future<String> b = pool.submit(intento(emmy.getId(), materia.getId(), listos, salida));
            listos.await(10, TimeUnit.SECONDS);
            salida.countDown();
            resultados.add(a.get(30, TimeUnit.SECONDS));
            resultados.add(b.get(30, TimeUnit.SECONDS));
        }

        Collections.sort(resultados);
        assertEquals(List.of("OK", "SIN_CUPO"), resultados);
        assertEquals(1, inscripciones.countByMateriaId(materia.getId()));
    }
}

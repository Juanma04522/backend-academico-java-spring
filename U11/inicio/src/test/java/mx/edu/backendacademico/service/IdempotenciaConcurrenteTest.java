package mx.edu.backendacademico.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import mx.edu.backendacademico.exception.ClaveIdempotenciaReutilizadaException;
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
class IdempotenciaConcurrenteTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired CreacionIdempotenteService servicio;
    @Autowired AlumnoSpringDataRepository alumnos;

    private long contarPorMatricula(String matricula) {
        return alumnos.findAll().stream()
            .filter(a -> a.toDomain().matricula().equals(matricula)).count();
    }

    private Callable<CreacionIdempotenteService.Resultado> intento(
            String clave, String matricula, String nombre,
            CountDownLatch listos, CountDownLatch salida) {
        return () -> {
            listos.countDown();
            salida.await();
            return servicio.crear(clave, matricula, nombre, "idem@u.mx");
        };
    }

    @Test
    void dosSolicitudesSimultaneasConLaMismaClaveCreanUnSoloAlumno() throws Exception {
        var listos = new CountDownLatch(2);
        var salida = new CountDownLatch(1);

        CreacionIdempotenteService.Resultado primero;
        CreacionIdempotenteService.Resultado segundo;
        try (var pool = Executors.newFixedThreadPool(2)) {
            Future<CreacionIdempotenteService.Resultado> a =
                pool.submit(intento("clave-simultanea", "IDEM1", "Ada", listos, salida));
            Future<CreacionIdempotenteService.Resultado> b =
                pool.submit(intento("clave-simultanea", "IDEM1", "Ada", listos, salida));
            listos.await(10, TimeUnit.SECONDS);
            salida.countDown();
            primero = a.get(30, TimeUnit.SECONDS);
            segundo = b.get(30, TimeUnit.SECONDS);
        }

        assertEquals(primero.alumno().id(), segundo.alumno().id());
        assertEquals(1, List.of(primero, segundo).stream().filter(r -> !r.repetida()).count());
        assertEquals(1, contarPorMatricula("IDEM1"));
    }

    @Test
    void mismaClaveConOtroContenidoSeRechazaSinCrearOtroAlumno() {
        var original = servicio.crear("clave-distinta", "IDEM2", "Ada", "ada@u.mx");
        assertFalse(original.repetida());

        assertThrows(ClaveIdempotenciaReutilizadaException.class, () ->
            servicio.crear("clave-distinta", "IDEM2", "Otro nombre", "ada@u.mx"));

        assertEquals(1, contarPorMatricula("IDEM2"));
    }

    @Test
    void unaRepeticionSecuencialDevuelveElMismoAlumno() {
        var primera = servicio.crear("clave-secuencial", "IDEM3", "Ada", "ada@u.mx");
        var repeticion = servicio.crear("clave-secuencial", "idem3", " Ada ", "ada@u.mx");

        assertFalse(primera.repetida());
        assertTrue(repeticion.repetida());
        assertEquals(primera.alumno().id(), repeticion.alumno().id());
        assertEquals(1, contarPorMatricula("IDEM3"));
    }
}

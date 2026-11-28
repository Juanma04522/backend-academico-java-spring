package mx.edu.backendacademico.service;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import mx.edu.backendacademico.exception.MatriculaDuplicadaException;
import mx.edu.backendacademico.repository.AlumnoRepositoryEnMemoria;
import org.junit.jupiter.api.Test;

class AltaConcurrenteTest {

    @Test
    void dosAltasSimultaneasConLaMismaMatriculaDejanUnRegistroYUnConflicto() throws Exception {
        var repository = new AlumnoRepositoryEnMemoria();
        var service = new AlumnoService(repository);
        var listos = new CountDownLatch(2);
        var salida = new CountDownLatch(1);

        Callable<String> alta = () -> {
            listos.countDown();
            salida.await();
            try {
                service.crear("A001", "Ada Lovelace", "ada@universidad.mx");
                return "CREADO";
            } catch (MatriculaDuplicadaException ex) {
                return "CONFLICTO";
            }
        };

        var pool = Executors.newFixedThreadPool(2);
        try {
            var primera = pool.submit(alta);
            var segunda = pool.submit(alta);
            assertTrue(listos.await(5, SECONDS));
            salida.countDown();

            var resultados = new ArrayList<>(List.of(primera.get(5, SECONDS), segunda.get(5, SECONDS)));
            Collections.sort(resultados);

            assertEquals(List.of("CONFLICTO", "CREADO"), resultados);
            assertEquals(1, repository.buscarTodos().size());
        } finally {
            pool.shutdownNow();
        }
    }
}

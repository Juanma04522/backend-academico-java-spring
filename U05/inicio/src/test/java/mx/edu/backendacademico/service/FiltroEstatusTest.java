package mx.edu.backendacademico.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import mx.edu.backendacademico.repository.AlumnoRepositoryEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FiltroEstatusTest {
    private AlumnoRepositoryEnMemoria repository;
    private AlumnoService service;

    @BeforeEach
    void preparar() {
        repository = new AlumnoRepositoryEnMemoria();
        service = new AlumnoService(repository);
        service.crear("A001", "Ada Lovelace", "ada@universidad.mx");
        service.crear("A002", "Alan Turing", "alan@universidad.mx");
        repository.guardar(new Alumno(null, "A003", "Grace Hopper", "grace@universidad.mx", EstatusAlumno.BAJA));
    }

    @Test
    void sinFiltroDevuelveTodosComoAntes() {
        assertEquals(service.listar(), service.listar(null));
        assertEquals(3, service.listar(null).size());
    }

    @Test
    void filtraActivos() {
        assertEquals(List.of("A001", "A002"), matriculas(service.listar(EstatusAlumno.ACTIVO)));
    }

    @Test
    void filtraBajas() {
        assertEquals(List.of("A003"), matriculas(service.listar(EstatusAlumno.BAJA)));
    }

    @Test
    void consultarNoModificaElRepositorio() {
        var antes = repository.buscarTodos();
        service.listar(EstatusAlumno.ACTIVO);
        service.listar(EstatusAlumno.BAJA);
        assertEquals(antes, repository.buscarTodos());
    }

    private static List<String> matriculas(List<Alumno> alumnos) {
        return alumnos.stream().map(Alumno::matricula).toList();
    }
}

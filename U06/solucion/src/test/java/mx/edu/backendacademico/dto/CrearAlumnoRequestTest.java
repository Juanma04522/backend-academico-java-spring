package mx.edu.backendacademico.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import org.junit.jupiter.api.Test;

class CrearAlumnoRequestTest {
    private static final Validator VALIDATOR =
        Validation.buildDefaultValidatorFactory().getValidator();

    private Set<ConstraintViolation<CrearAlumnoRequest>> validar(String matricula) {
        return VALIDATOR.validate(
            new CrearAlumnoRequest(matricula, "Ada Lovelace", "ada@universidad.mx"));
    }

    @Test void rechazaEspacioInternoEnMatricula() {
        var errores = validar("A 001");
        assertEquals(1, errores.size());
        assertTrue(errores.stream()
            .anyMatch(e -> e.getPropertyPath().toString().equals("matricula")));
    }

    @Test void rechazaTabuladorInternoEnMatricula() {
        assertEquals(1, validar("A\t001").size());
    }

    @Test void aceptaMatriculaSinEspacios() {
        assertTrue(validar("A001").isEmpty());
    }

    @Test void aceptaEspaciosEnLosExtremos() {
        assertTrue(validar(" A001 ").isEmpty());
    }

    @Test void matriculaVaciaSoloFallaPorNotBlank() {
        assertEquals(1, validar("").size());
    }

    @Test void dominioGuardaRepresentacionCanonica() {
        var alumno = new Alumno(null, " a001 ", "Ada", "ada@u.mx", EstatusAlumno.ACTIVO);
        assertEquals("A001", alumno.matricula());
    }
}

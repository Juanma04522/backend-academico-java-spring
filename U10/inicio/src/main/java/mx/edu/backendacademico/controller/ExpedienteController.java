package mx.edu.backendacademico.controller;

import mx.edu.backendacademico.dto.AlumnoMapper;
import mx.edu.backendacademico.dto.AlumnoResponse;
import mx.edu.backendacademico.service.AlumnoService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class ExpedienteController {
    private final AlumnoService service;

    public ExpedienteController(AlumnoService service) {
        this.service = service;
    }

    @GetMapping("/mi-expediente")
    public AlumnoResponse miExpediente(Authentication autenticacion) {
        return consultar(autenticacion.getName());
    }

    @GetMapping("/expedientes/{matricula}")
    public AlumnoResponse expediente(@PathVariable String matricula, Authentication autenticacion) {
        boolean administrador = autenticacion.getAuthorities().stream()
            .anyMatch(autoridad -> autoridad.getAuthority().equals("ROLE_ADMIN"));
        boolean propietario = autenticacion.getName().equalsIgnoreCase(matricula.strip());
        if (!administrador && !propietario) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El expediente pertenece a otra persona");
        }
        return consultar(matricula);
    }

    private AlumnoResponse consultar(String matricula) {
        return service.buscarPorMatricula(matricula)
            .map(AlumnoMapper::toResponse)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el expediente"));
    }
}

package mx.edu.backendacademico.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import mx.edu.backendacademico.config.SecurityConfig;
import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import mx.edu.backendacademico.service.AlumnoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ExpedienteController.class)
@Import(SecurityConfig.class)
class ExpedienteSeguridadTest {
    @Autowired MockMvc mvc;
    @MockitoBean AlumnoService service;

    @BeforeEach
    void preparar() {
        when(service.buscarPorMatricula(anyString())).thenReturn(Optional.of(
            new Alumno(1L, "ALUMNO", "Ada Lovelace", "ada@u.mx", EstatusAlumno.ACTIVO)));
    }

    @Test void sinCredencialesRecibe401() throws Exception {
        mvc.perform(get("/api/v1/mi-expediente")).andExpect(status().isUnauthorized());
    }

    @Test void miExpedienteUsaLaIdentidadDelPrincipalYNoUnParametro() throws Exception {
        mvc.perform(get("/api/v1/mi-expediente").param("matricula", "OTRO")
                .with(httpBasic("alumno", "alumno123")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.matricula").value("ALUMNO"));
        verify(service).buscarPorMatricula("alumno");
    }

    @Test void propietarioConsultaSuExpediente() throws Exception {
        mvc.perform(get("/api/v1/expedientes/ALUMNO").with(httpBasic("alumno", "alumno123")))
            .andExpect(status().isOk());
    }

    @Test void usuarioAjenoRecibe403() throws Exception {
        mvc.perform(get("/api/v1/expedientes/OTRO").with(httpBasic("alumno", "alumno123")))
            .andExpect(status().isForbidden());
    }

    @Test void docenteQueNoEsPropietarioRecibe403() throws Exception {
        mvc.perform(get("/api/v1/expedientes/ALUMNO").with(httpBasic("docente", "docente123")))
            .andExpect(status().isForbidden());
    }

    @Test void administradorPuedeConsultarCualquierExpediente() throws Exception {
        mvc.perform(get("/api/v1/expedientes/OTRO").with(httpBasic("admin", "admin123")))
            .andExpect(status().isOk());
    }
}

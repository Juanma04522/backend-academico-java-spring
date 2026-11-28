package mx.edu.backendacademico.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.domain.EstatusAlumno;
import mx.edu.backendacademico.service.AlumnoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AlumnoController.class)
@AutoConfigureMockMvc(addFilters = false)
class CreacionHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean AlumnoService service;

    @Test
    void crearDevuelve201ConLocationDelRecursoCreado() throws Exception {
        when(service.crear(anyString(), anyString(), anyString())).thenReturn(
            new Alumno(7L, "H001", "Ada Lovelace", "ada@u.mx", EstatusAlumno.ACTIVO));

        mvc.perform(post("/api/v1/alumnos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"matricula\":\"h001\",\"nombre\":\"Ada Lovelace\",\"correo\":\"ada@u.mx\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/api/v1/alumnos/7"))
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.matricula").value("H001"));
    }
}

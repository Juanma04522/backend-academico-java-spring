package mx.edu.backendacademico.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import mx.edu.backendacademico.domain.Alumno;
import mx.edu.backendacademico.exception.ClaveIdempotenciaReutilizadaException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreacionIdempotenteService {
    private final JdbcTemplate jdbc;
    private final AlumnoService alumnos;

    public CreacionIdempotenteService(JdbcTemplate jdbc, AlumnoService alumnos) {
        this.jdbc = jdbc;
        this.alumnos = alumnos;
    }

    @Transactional
    public Resultado crear(String clave, String matricula, String nombre, String correo) {
        String huella = huella(matricula, nombre, correo);

        int reclamada = jdbc.update("""
            INSERT INTO idempotencia_creacion(clave, huella, creada)
            VALUES (?, ?, now())
            ON CONFLICT (clave) DO NOTHING
            """, clave, huella);

        if (reclamada == 1) {
            Alumno creado = alumnos.crear(matricula, nombre, correo);
            jdbc.update("UPDATE idempotencia_creacion SET alumno_id = ? WHERE clave = ?",
                creado.id(), clave);
            return new Resultado(creado, false);
        }

        var previo = jdbc.queryForMap(
            "SELECT huella, alumno_id FROM idempotencia_creacion WHERE clave = ?", clave);
        if (!huella.equals(previo.get("huella"))) {
            throw new ClaveIdempotenciaReutilizadaException(clave);
        }
        Long alumnoId = ((Number) previo.get("alumno_id")).longValue();
        return new Resultado(alumnos.buscar(alumnoId), true);
    }

    static String huella(String matricula, String nombre, String correo) {
        String canonico = matricula.strip().toUpperCase(Locale.ROOT) + "\n"
            + nombre.strip() + "\n" + correo.strip();
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256")
                .digest(canonico.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }

    public record Resultado(Alumno alumno, boolean repetida) { }
}

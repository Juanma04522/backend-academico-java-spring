CREATE TABLE idempotencia_creacion (
    clave VARCHAR(80) PRIMARY KEY,
    huella VARCHAR(64) NOT NULL,
    alumno_id BIGINT,
    creada TIMESTAMP NOT NULL,
    CONSTRAINT fk_idempotencia_alumno FOREIGN KEY (alumno_id)
        REFERENCES alumnos(id) ON DELETE CASCADE
);

-- Devuelve las columnas de texto del esquema legacy a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- legacy.history_read_model
ALTER TABLE legacy.history_read_model ALTER COLUMN patient_id SET DATA TYPE VARCHAR(100);
ALTER TABLE legacy.history_read_model ALTER COLUMN content SET DATA TYPE TEXT;
ALTER TABLE legacy.history_read_model ALTER COLUMN source SET DATA TYPE VARCHAR(20);

-- legacy.job_state
ALTER TABLE legacy.job_state ALTER COLUMN name SET DATA TYPE VARCHAR(100);

-- legacy.outbox
ALTER TABLE legacy.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE legacy.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE legacy.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE legacy.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

-- Devuelve las columnas de texto del esquema scheduling a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- scheduling.slot
ALTER TABLE scheduling.slot ALTER COLUMN id SET DATA TYPE VARCHAR(26);
ALTER TABLE scheduling.slot ALTER COLUMN specialist_id SET DATA TYPE VARCHAR(100);
ALTER TABLE scheduling.slot ALTER COLUMN booking_id SET DATA TYPE VARCHAR(26);
ALTER TABLE scheduling.slot ALTER COLUMN patient_id SET DATA TYPE VARCHAR(100);
ALTER TABLE scheduling.slot ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);

-- scheduling.outbox
ALTER TABLE scheduling.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE scheduling.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE scheduling.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE scheduling.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

-- Devuelve las columnas de texto del esquema episode a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- episode.episode
ALTER TABLE episode.episode ALTER COLUMN id SET DATA TYPE VARCHAR(26);
ALTER TABLE episode.episode ALTER COLUMN patient_id SET DATA TYPE VARCHAR(100);
ALTER TABLE episode.episode ALTER COLUMN slot_id SET DATA TYPE VARCHAR(26);
ALTER TABLE episode.episode ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);
ALTER TABLE episode.episode ALTER COLUMN status SET DATA TYPE VARCHAR(20);

-- episode.care_value
ALTER TABLE episode.care_value ALTER COLUMN episode_id SET DATA TYPE VARCHAR(26);
ALTER TABLE episode.care_value ALTER COLUMN field SET DATA TYPE VARCHAR(20);
ALTER TABLE episode.care_value ALTER COLUMN text SET DATA TYPE VARCHAR(4000);
ALTER TABLE episode.care_value ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);

-- episode.attachment
ALTER TABLE episode.attachment ALTER COLUMN episode_id SET DATA TYPE VARCHAR(26);
ALTER TABLE episode.attachment ALTER COLUMN id SET DATA TYPE VARCHAR(26);
ALTER TABLE episode.attachment ALTER COLUMN type SET DATA TYPE VARCHAR(20);
ALTER TABLE episode.attachment ALTER COLUMN storage_key SET DATA TYPE VARCHAR(300);
ALTER TABLE episode.attachment ALTER COLUMN sha256 SET DATA TYPE VARCHAR(64);

-- episode.sync_receipt
ALTER TABLE episode.sync_receipt ALTER COLUMN idempotency_key SET DATA TYPE VARCHAR(100);
ALTER TABLE episode.sync_receipt ALTER COLUMN batch_hash SET DATA TYPE VARCHAR(64);
ALTER TABLE episode.sync_receipt ALTER COLUMN result SET DATA TYPE TEXT;

-- episode.outbox
ALTER TABLE episode.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE episode.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE episode.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE episode.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

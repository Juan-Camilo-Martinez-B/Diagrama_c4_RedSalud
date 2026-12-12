-- Devuelve las columnas de texto del esquema prescription a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- prescription.prescription
ALTER TABLE prescription.prescription ALTER COLUMN id SET DATA TYPE VARCHAR(26);
ALTER TABLE prescription.prescription ALTER COLUMN episode_id SET DATA TYPE VARCHAR(26);
ALTER TABLE prescription.prescription ALTER COLUMN prescriber_id SET DATA TYPE VARCHAR(100);
ALTER TABLE prescription.prescription ALTER COLUMN signer_id SET DATA TYPE VARCHAR(100);
ALTER TABLE prescription.prescription ALTER COLUMN signature_value SET DATA TYPE VARCHAR(4000);

-- prescription.medication
ALTER TABLE prescription.medication ALTER COLUMN prescription_id SET DATA TYPE VARCHAR(26);
ALTER TABLE prescription.medication ALTER COLUMN name SET DATA TYPE VARCHAR(200);
ALTER TABLE prescription.medication ALTER COLUMN dose SET DATA TYPE VARCHAR(200);
ALTER TABLE prescription.medication ALTER COLUMN instructions SET DATA TYPE VARCHAR(500);

-- prescription.pharmacy_dispatch
ALTER TABLE prescription.pharmacy_dispatch ALTER COLUMN prescription_id SET DATA TYPE VARCHAR(26);

-- prescription.outbox
ALTER TABLE prescription.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE prescription.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE prescription.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE prescription.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

-- prescription.inbox
ALTER TABLE prescription.inbox ALTER COLUMN id SET DATA TYPE VARCHAR(250);
ALTER TABLE prescription.inbox ALTER COLUMN consumer SET DATA TYPE VARCHAR(100);

-- Devuelve las columnas de texto del esquema identity a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.
--
-- Versión 1100 y no 2: en Aurora identity ya aplicó V1000 y V1001 (usuarios de ejemplo); una versión menor
-- quedaría fuera de orden y Flyway rechazaría el arranque.

-- identity.user_account
ALTER TABLE identity.user_account ALTER COLUMN id SET DATA TYPE VARCHAR(100);
ALTER TABLE identity.user_account ALTER COLUMN role SET DATA TYPE VARCHAR(20);
ALTER TABLE identity.user_account ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);
ALTER TABLE identity.user_account ALTER COLUMN specialty SET DATA TYPE VARCHAR(100);

-- identity.related_patient
ALTER TABLE identity.related_patient ALTER COLUMN user_id SET DATA TYPE VARCHAR(100);
ALTER TABLE identity.related_patient ALTER COLUMN patient_id SET DATA TYPE VARCHAR(100);

-- identity.outbox
ALTER TABLE identity.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE identity.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE identity.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE identity.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

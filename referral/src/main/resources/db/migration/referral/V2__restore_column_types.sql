-- Devuelve las columnas de texto del esquema referral a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- referral.referral
ALTER TABLE referral.referral ALTER COLUMN id SET DATA TYPE VARCHAR(26);
ALTER TABLE referral.referral ALTER COLUMN origin_episode_id SET DATA TYPE VARCHAR(26);
ALTER TABLE referral.referral ALTER COLUMN patient_id SET DATA TYPE VARCHAR(100);
ALTER TABLE referral.referral ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);
ALTER TABLE referral.referral ALTER COLUMN specialty SET DATA TYPE VARCHAR(100);
ALTER TABLE referral.referral ALTER COLUMN reason SET DATA TYPE VARCHAR(1000);
ALTER TABLE referral.referral ALTER COLUMN status SET DATA TYPE VARCHAR(20);
ALTER TABLE referral.referral ALTER COLUMN slot_id SET DATA TYPE VARCHAR(26);
ALTER TABLE referral.referral ALTER COLUMN attention_episode_id SET DATA TYPE VARCHAR(26);

-- referral.alert
ALTER TABLE referral.alert ALTER COLUMN referral_id SET DATA TYPE VARCHAR(26);
ALTER TABLE referral.alert ALTER COLUMN type SET DATA TYPE VARCHAR(30);

-- referral.outbox
ALTER TABLE referral.outbox ALTER COLUMN context SET DATA TYPE VARCHAR(50);
ALTER TABLE referral.outbox ALTER COLUMN aggregate_id SET DATA TYPE VARCHAR(200);
ALTER TABLE referral.outbox ALTER COLUMN type SET DATA TYPE VARCHAR(100);
ALTER TABLE referral.outbox ALTER COLUMN payload SET DATA TYPE TEXT;

-- referral.inbox
ALTER TABLE referral.inbox ALTER COLUMN id SET DATA TYPE VARCHAR(250);
ALTER TABLE referral.inbox ALTER COLUMN consumer SET DATA TYPE VARCHAR(100);

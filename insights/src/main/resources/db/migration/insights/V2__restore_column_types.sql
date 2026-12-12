-- Devuelve las columnas de texto del esquema insights a los tipos que declara V1.
--
-- Una revisión de la tarea ECS creada a mano (Monolito:6) arrancó con SPRING_JPA_HIBERNATE_DDL_AUTO=update y
-- Hibernate convirtió todas las columnas String a varchar(255): se perdieron los TEXT (outbox.payload,
-- contenidos) y los límites de 26, 100, 1000 o 4000. Flyway es el único dueño del esquema; esta migración lo
-- restablece. En una base nueva los tipos ya coinciden y cada ALTER no cambia nada.

-- insights.access_record
ALTER TABLE insights.access_record ALTER COLUMN type SET DATA TYPE VARCHAR(30);
ALTER TABLE insights.access_record ALTER COLUMN user_id SET DATA TYPE VARCHAR(100);
ALTER TABLE insights.access_record ALTER COLUMN resource SET DATA TYPE VARCHAR(300);
ALTER TABLE insights.access_record ALTER COLUMN reason SET DATA TYPE VARCHAR(1000);
ALTER TABLE insights.access_record ALTER COLUMN detail SET DATA TYPE VARCHAR(4000);

-- insights.usage_indicator
ALTER TABLE insights.usage_indicator ALTER COLUMN id SET DATA TYPE VARCHAR(120);
ALTER TABLE insights.usage_indicator ALTER COLUMN center_id SET DATA TYPE VARCHAR(100);
ALTER TABLE insights.usage_indicator ALTER COLUMN period SET DATA TYPE VARCHAR(7);

-- insights.inbox
ALTER TABLE insights.inbox ALTER COLUMN id SET DATA TYPE VARCHAR(250);
ALTER TABLE insights.inbox ALTER COLUMN consumer SET DATA TYPE VARCHAR(100);

-- Usuarios de Aurora con permisos minimos para el monolito. Lo ejecuta el usuario maestro con psql; es
-- idempotente: se puede repetir para rotar contrasenas o volver a aplicar los permisos.
--
--   redsalud_migrator  Flyway, al arrancar: dueno de los siete esquemas, crea y modifica tablas.
--   redsalud_app       La aplicacion: lee y escribe datos, sin cambiar la estructura.
--
-- Las contrasenas llegan por las variables de entorno MIGRATOR_PASSWORD y APP_PASSWORD, nunca en el archivo.
\set ON_ERROR_STOP on
\set QUIET on
\getenv migrator_password MIGRATOR_PASSWORD
\getenv app_password APP_PASSWORD

BEGIN;
SET LOCAL lock_timeout = '10s';

SELECT format('CREATE ROLE %I LOGIN', name)
FROM unnest(ARRAY['redsalud_migrator', 'redsalud_app']) AS name
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = name) \gexec

ALTER ROLE redsalud_migrator LOGIN NOCREATEDB NOCREATEROLE PASSWORD :'migrator_password';
ALTER ROLE redsalud_app LOGIN NOCREATEDB NOCREATEROLE PASSWORD :'app_password';

-- El maestro no es superusuario en Aurora: necesita ser miembro de redsalud_migrator para cederle las
-- tablas (SET) y para seguir leyendolas despues (INHERIT), por ejemplo en un rollback a una revision vieja.
GRANT redsalud_migrator TO CURRENT_USER WITH INHERIT TRUE, SET TRUE;

-- Conectarse y, solo el migrador, crear el esquema de un modulo nuevo.
SELECT format('GRANT CONNECT ON DATABASE %I TO redsalud_app, redsalud_migrator', current_database()) \gexec
SELECT format('GRANT CREATE ON DATABASE %I TO redsalud_migrator', current_database()) \gexec

CREATE TEMP TABLE module_schema ON COMMIT DROP AS
SELECT nspname AS name FROM pg_namespace
WHERE nspname IN ('identity', 'scheduling', 'episode', 'prescription', 'referral', 'legacy', 'insights');

-- Flyway debe ser dueno de lo que modifica. Las secuencias de identidad siguen a su tabla.
SELECT format('ALTER SCHEMA %I OWNER TO redsalud_migrator', name) FROM module_schema \gexec
SELECT format('ALTER TABLE %I.%I OWNER TO redsalud_migrator', schemaname, tablename)
FROM pg_tables JOIN module_schema ON name = schemaname WHERE tableowner <> 'redsalud_migrator' \gexec

-- La aplicacion solo lee y escribe filas: sin CREATE, ALTER, DROP ni TRUNCATE.
SELECT format('GRANT USAGE ON SCHEMA %I TO redsalud_app', name) FROM module_schema \gexec
SELECT format('GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA %I TO redsalud_app', name)
FROM module_schema \gexec
SELECT format('GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA %I TO redsalud_app', name) FROM module_schema \gexec

-- El historial de migraciones es solo de Flyway.
SELECT format('REVOKE ALL ON %I.flyway_schema_history FROM redsalud_app', schemaname)
FROM pg_tables JOIN module_schema ON name = schemaname WHERE tablename = 'flyway_schema_history' \gexec

-- Lo que creen las proximas migraciones queda accesible para la aplicacion sin repetir este script.
ALTER DEFAULT PRIVILEGES FOR ROLE redsalud_migrator GRANT USAGE ON SCHEMAS TO redsalud_app;
ALTER DEFAULT PRIVILEGES FOR ROLE redsalud_migrator GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO redsalud_app;
ALTER DEFAULT PRIVILEGES FOR ROLE redsalud_migrator GRANT USAGE, SELECT ON SEQUENCES TO redsalud_app;

COMMIT;

\echo Roles aplicados. Tablas por dueno:
SELECT tableowner, count(*) FROM pg_tables
WHERE schemaname IN ('identity', 'scheduling', 'episode', 'prescription', 'referral', 'legacy', 'insights')
GROUP BY tableowner;

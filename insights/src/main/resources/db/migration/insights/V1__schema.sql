-- Esquema del servicio insights. Flyway lo aplica solo en este proceso.

CREATE SCHEMA IF NOT EXISTS insights;


CREATE TABLE insights.access_record (
    id          UUID                     PRIMARY KEY,
    type        VARCHAR(30)              NOT NULL,
    user_id     VARCHAR(100)             NOT NULL,
    resource    VARCHAR(300)             NOT NULL,
    reason      VARCHAR(1000)            NOT NULL,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    detail      VARCHAR(4000)            NOT NULL
);

CREATE INDEX access_record_by_resource ON insights.access_record (resource);

-- Indicadores de uso seudonimizados (por centro y mes), fuera del modelo transaccional.

CREATE TABLE insights.usage_indicator (
    id                  VARCHAR(120) PRIMARY KEY,
    center_id           VARCHAR(100) NOT NULL,
    period              VARCHAR(7)   NOT NULL,
    teleconsultations   BIGINT       NOT NULL,
    bookings            BIGINT       NOT NULL,
    total_wait_seconds  BIGINT       NOT NULL,
    referrals_requested BIGINT       NOT NULL,
    referrals_closed    BIGINT       NOT NULL
);

-- Outbox transaccional por contexto (mismo esquema y transaccion que el agregado) e inbox por
-- consumidor (deduplica eventos entregados al menos una vez).

CREATE TABLE insights.inbox (
    id          VARCHAR(250)             PRIMARY KEY,
    consumer    VARCHAR(100)             NOT NULL,
    event_id    UUID                     NOT NULL,
    received_at TIMESTAMP WITH TIME ZONE NOT NULL
);

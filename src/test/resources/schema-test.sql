-- H2-compatible schema for the test profile.
-- Mirrors the PostgreSQL migration in src/main/resources/db/migration/postgresql/V1__init.sql
-- but uses H2 syntax (BIGSERIAL → BIGINT AUTO_INCREMENT; TIMESTAMPTZ → TIMESTAMP).

CREATE TABLE IF NOT EXISTS items (
    id         BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

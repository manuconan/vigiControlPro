-- =====================================================================
-- V2: integridad de datos, estados como valores cerrados e índices
-- para los filtros y la paginación.
-- Funciona tanto sobre una base de datos nueva (tras V1) como sobre
-- una creada antes por Hibernate.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Limpieza de datos heredados
-- ---------------------------------------------------------------------

-- El antiguo PATCH /incidents/{id}/status recibía el estado como texto
-- plano y guardaba las comillas del JSON ("CERRADA"). Los de turnos e
-- intervenciones eran texto libre: se normalizan a mayúsculas.
UPDATE incidents     SET status = UPPER(TRIM(BOTH '"' FROM TRIM(status)));
UPDATE interventions SET status = UPPER(TRIM(BOTH '"' FROM TRIM(status)));
UPDATE shifts        SET status = UPPER(TRIM(BOTH '"' FROM TRIM(status))) WHERE status IS NOT NULL;
UPDATE shifts        SET status = 'PROGRAMADO' WHERE status IS NULL;
UPDATE users         SET role   = UPPER(TRIM(role));

-- Si quedan valores que no corresponden a ningún estado, se detiene la
-- migración con un mensaje claro en lugar de perder datos en silencio.
DO $$
DECLARE
    invalid TEXT;
BEGIN
    SELECT string_agg(DISTINCT 'incidents.status=' || status, ', ') INTO invalid
      FROM incidents WHERE status NOT IN ('ABIERTA', 'EN_CURSO', 'RESUELTA', 'CERRADA');
    IF invalid IS NOT NULL THEN
        RAISE EXCEPTION 'V2: estados de incidencia no reconocidos: %. Corrígelos a mano y vuelve a arrancar.', invalid;
    END IF;

    SELECT string_agg(DISTINCT 'interventions.status=' || status, ', ') INTO invalid
      FROM interventions WHERE status NOT IN ('ABIERTA', 'EN_CURSO', 'FINALIZADA', 'CANCELADA');
    IF invalid IS NOT NULL THEN
        RAISE EXCEPTION 'V2: estados de intervención no reconocidos: %. Corrígelos a mano y vuelve a arrancar.', invalid;
    END IF;

    SELECT string_agg(DISTINCT 'shifts.status=' || status, ', ') INTO invalid
      FROM shifts WHERE status NOT IN ('PROGRAMADO', 'EN_CURSO', 'FINALIZADO', 'CANCELADO');
    IF invalid IS NOT NULL THEN
        RAISE EXCEPTION 'V2: estados de turno no reconocidos: %. Corrígelos a mano y vuelve a arrancar.', invalid;
    END IF;

    SELECT string_agg(username, ', ') INTO invalid
      FROM (SELECT username FROM users GROUP BY username HAVING COUNT(*) > 1) d;
    IF invalid IS NOT NULL THEN
        RAISE EXCEPTION 'V2: nombres de usuario duplicados: %. Renómbralos antes de migrar.', invalid;
    END IF;

    SELECT string_agg(id::TEXT, ', ') INTO invalid FROM shifts WHERE end_time <= start_time;
    IF invalid IS NOT NULL THEN
        RAISE EXCEPTION 'V2: turnos con fin anterior o igual al inicio (ids: %). Corrígelos antes de migrar.', invalid;
    END IF;

    IF EXISTS (SELECT 1 FROM users WHERE username IS NULL OR password IS NULL OR role IS NULL) THEN
        RAISE EXCEPTION 'V2: hay usuarios sin username, password o role. Corrígelos antes de migrar.';
    END IF;
END $$;

-- ---------------------------------------------------------------------
-- 2. Usuarios
-- ---------------------------------------------------------------------
ALTER TABLE users
    ALTER COLUMN username TYPE VARCHAR(50),
    ALTER COLUMN username SET NOT NULL,
    ALTER COLUMN password SET NOT NULL,
    ALTER COLUMN role     TYPE VARCHAR(30),
    ALTER COLUMN role     SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_users_username ON users (username);

-- ---------------------------------------------------------------------
-- 3. Turnos
-- ---------------------------------------------------------------------
ALTER TABLE shifts
    ALTER COLUMN status TYPE VARCHAR(50),
    ALTER COLUMN status SET NOT NULL;

-- ---------------------------------------------------------------------
-- 4. Valores permitidos (CHECK)
-- Hibernate creaba sus propias restricciones sin nombre fijo para algunos
-- enums: se eliminan y se crean con nombre, para poder modificarlas en
-- futuras migraciones cuando se añada un valor nuevo a un enum.
-- ---------------------------------------------------------------------
ALTER TABLE users     DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE incidents DROP CONSTRAINT IF EXISTS incidents_priority_check;
ALTER TABLE incidents DROP CONSTRAINT IF EXISTS incidents_type_check;
ALTER TABLE incidents DROP CONSTRAINT IF EXISTS incidents_zone_check;
ALTER TABLE incidents DROP CONSTRAINT IF EXISTS incidents_status_check;
ALTER TABLE interventions DROP CONSTRAINT IF EXISTS interventions_status_check;
ALTER TABLE shifts    DROP CONSTRAINT IF EXISTS shifts_zone_check;
ALTER TABLE shifts    DROP CONSTRAINT IF EXISTS shifts_status_check;

ALTER TABLE users ADD CONSTRAINT ck_users_role
    CHECK (role IN ('ROLE_ADMIN', 'ROLE_SUPERVISOR', 'ROLE_VIGILANTE'));

ALTER TABLE incidents ADD CONSTRAINT ck_incidents_status
    CHECK (status IN ('ABIERTA', 'EN_CURSO', 'RESUELTA', 'CERRADA'));
ALTER TABLE incidents ADD CONSTRAINT ck_incidents_priority
    CHECK (priority IN ('BAJA', 'MEDIA', 'ALTA', 'CRITICA'));
ALTER TABLE incidents ADD CONSTRAINT ck_incidents_type
    CHECK (type IN ('ROBO', 'VANDALISMO', 'INTRUSION', 'EMERGENCIA_MEDICA', 'INCENDIO',
                    'ACCIDENTE_LABORAL', 'DISTURBIO_CLIENTE', 'FALLO_TECNICO', 'OBJETO_PERDIDO', 'OTRO'));
ALTER TABLE incidents ADD CONSTRAINT ck_incidents_zone
    CHECK (zone IN ('ENTRADA_PRINCIPAL', 'SALIDA_EMERGENCIA', 'ALMACEN', 'ZONA_CARGA_DESCARGA', 'CAJAS',
                    'ATENCION_AL_CLIENTE', 'PASILLO_VENTA', 'PARKING', 'JARDINERIA_EXTERIOR',
                    'OFICINA_SEGURIDAD', 'SALA_TECNICA', 'OTRA'));

ALTER TABLE interventions ADD CONSTRAINT ck_interventions_status
    CHECK (status IN ('ABIERTA', 'EN_CURSO', 'FINALIZADA', 'CANCELADA'));

ALTER TABLE shifts ADD CONSTRAINT ck_shifts_status
    CHECK (status IN ('PROGRAMADO', 'EN_CURSO', 'FINALIZADO', 'CANCELADO'));
ALTER TABLE shifts ADD CONSTRAINT ck_shifts_zone
    CHECK (zone IN ('ENTRADA_PRINCIPAL', 'SALIDA_EMERGENCIA', 'ALMACEN', 'ZONA_CARGA_DESCARGA', 'CAJAS',
                    'ATENCION_AL_CLIENTE', 'PASILLO_VENTA', 'PARKING', 'JARDINERIA_EXTERIOR',
                    'OFICINA_SEGURIDAD', 'SALA_TECNICA', 'OTRA'));
ALTER TABLE shifts ADD CONSTRAINT ck_shifts_time_range
    CHECK (end_time > start_time);

-- ---------------------------------------------------------------------
-- 5. Índices para los listados paginados y filtros
-- (PostgreSQL no indexa automáticamente las claves foráneas)
-- ---------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS ix_incidents_created_at   ON incidents (created_at);
CREATE INDEX IF NOT EXISTS ix_incidents_status       ON incidents (status);
CREATE INDEX IF NOT EXISTS ix_incidents_user_id      ON incidents (user_id);

CREATE INDEX IF NOT EXISTS ix_interventions_incident ON interventions (incident_id);
CREATE INDEX IF NOT EXISTS ix_interventions_user_id  ON interventions (user_id);
CREATE INDEX IF NOT EXISTS ix_interventions_created  ON interventions (created_at);

CREATE INDEX IF NOT EXISTS ix_shifts_user_start      ON shifts (user_id, start_time);
CREATE INDEX IF NOT EXISTS ix_shifts_start_time      ON shifts (start_time);

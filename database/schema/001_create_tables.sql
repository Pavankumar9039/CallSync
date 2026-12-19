-- ============================================================================
-- CallBridge canonical schema — Neon PostgreSQL (SRS §11, DB-1..DB-9)
-- File: 001_create_tables.sql
-- Scope: exactly the 10 tables requested in build task; single-tenant pilot
-- (SRS assumption A-5 keeps SaaS multi-tenancy out — see database/schema/README.md).
-- Conventions: UUID PKs, TIMESTAMPTZ everywhere, citext for phone/email,
-- forward-only migrations, no destructive statements anywhere in prod path.
-- ============================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS citext;

-- updated_at maintenance: every table below carries (created_at, updated_at)
CREATE OR REPLACE FUNCTION set_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ============================================================================
-- 1. users — employee / admin identity (call metadata owner)
-- ============================================================================
CREATE TABLE users (
    user_id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email               citext NOT NULL UNIQUE,
    display_name        text NOT NULL,
    phone_number_e164   text,
    password_hash       text NOT NULL,
    mfa_secret_enc      bytea,
    role                text NOT NULL DEFAULT 'employee'
                        CHECK (role IN ('employee','manager','admin','super_admin')),
    status              text NOT NULL DEFAULT 'active'
                        CHECK (status IN ('active','suspended','offboarded')),
    locale              text NOT NULL DEFAULT 'en',
    timezone            text NOT NULL DEFAULT 'UTC',
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT users_email_format CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$'),
    CONSTRAINT users_phone_e164 CHECK (phone_number_e164 IS NULL OR phone_number_e164 ~ '^\+[1-9][0-9]{4,14}$')
);

CREATE UNIQUE INDEX users_phone_e164_uidx
    ON users (phone_number_e164)
    WHERE phone_number_e164 IS NOT NULL;

CREATE INDEX users_role_status_idx ON users (role, status) WHERE status = 'active';

CREATE TRIGGER users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 2. user_settings — 1:1 privacy/behavior preferences
-- ============================================================================
CREATE TABLE user_settings (
    user_id                     uuid PRIMARY KEY
                                REFERENCES users (user_id) ON DELETE CASCADE,
    privacy_mode                boolean NOT NULL DEFAULT false,
    contact_matching_enabled    boolean NOT NULL DEFAULT false,
    notify_outside_working_hours boolean NOT NULL DEFAULT false,
    email_digest_enabled        boolean NOT NULL DEFAULT false,
    digest_after_minutes        integer NOT NULL DEFAULT 30
                                CHECK (digest_after_minutes BETWEEN 5 AND 1440),
    sms_auto_reply_enabled      boolean NOT NULL DEFAULT false,
    created_at                  timestamptz NOT NULL DEFAULT now(),
    updated_at                  timestamptz NOT NULL DEFAULT now()
);

CREATE TRIGGER user_settings_updated_at BEFORE UPDATE ON user_settings
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 3. devices — employee phones (multiple per user; one primary detector)
-- ============================================================================
CREATE TABLE devices (
    device_id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    device_label        text NOT NULL,
    manufacturer        text,
    model               text,
    os_version          text,
    app_version         text,
    install_serial      text,
    is_primary_detector boolean NOT NULL DEFAULT false,
    state               text NOT NULL DEFAULT 'pending_pairing'
                        CHECK (state IN ('pending_pairing','paired','active','stale','revoked')),
    last_heartbeat_at   timestamptz,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT devices_heartbeat_order CHECK (last_heartbeat_at IS NULL OR last_heartbeat_at >= created_at)
);

CREATE UNIQUE INDEX devices_user_install_uidx
    ON devices (user_id, install_serial)
    WHERE install_serial IS NOT NULL;

CREATE UNIQUE INDEX devices_one_primary_detector_uidx
    ON devices (user_id)
    WHERE is_primary_detector AND state IN ('paired','active','stale');

CREATE INDEX devices_user_idx ON devices (user_id, created_at DESC);

-- stale-device sweep worker (BE-7): partial index on stale/revoked
CREATE INDEX devices_stale_idx ON devices (last_heartbeat_at)
    WHERE state IN ('active','stale');

CREATE TRIGGER devices_updated_at BEFORE UPDATE ON devices
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 4. working_hours — multiple schedules per user (overrides, OOO, tz-aware)
-- ============================================================================
CREATE TABLE working_hours (
    schedule_id     uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    schedule_name   text NOT NULL,
    days            smallint[] NOT NULL DEFAULT '{1,2,3,4,5}'
                    CHECK (array_length(days, 1) BETWEEN 1 AND 7
                           AND days <@ ARRAY[1,2,3,4,5,6,7]::smallint[]),
    start_time_local time NOT NULL,
    end_time_local   time NOT NULL,
    timezone        text NOT NULL,
    is_active       boolean NOT NULL DEFAULT true,
    valid_from      date,
    valid_to        date,
    emergency_bypass boolean NOT NULL DEFAULT true,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT working_hours_window CHECK (start_time_local < end_time_local),
    CONSTRAINT working_hours_valid_window CHECK (valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from),
    CONSTRAINT working_hours_tz_iana CHECK (timezone <> '')
);

CREATE UNIQUE INDEX working_hours_user_name_uidx ON working_hours (user_id, schedule_name);

CREATE INDEX working_hours_user_active_idx
    ON working_hours (user_id, is_active)
    WHERE is_active;

CREATE TRIGGER working_hours_updated_at BEFORE UPDATE ON working_hours
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 5. holidays — per-user blackout dates (evaluated before scheduling)
-- ============================================================================
CREATE TABLE holidays (
    holiday_id   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    holiday_date date NOT NULL,
    name         text NOT NULL,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX holidays_user_date_uidx ON holidays (user_id, holiday_date);

CREATE TRIGGER holidays_updated_at BEFORE UPDATE ON holidays
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 6. call_history — the call event system of record (ingest target)
--    dedup: event_id UNIQUE (client UUID) -> duplicate mobile submissions ignored
-- ============================================================================
CREATE TABLE call_history (
    call_id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id             uuid NOT NULL UNIQUE,
    user_id              uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    device_id            uuid REFERENCES devices (device_id) ON DELETE SET NULL,
    caller_number_e164   citext,
    caller_number_hash   bytea,
    caller_name          text,
    name_source          text CHECK (name_source IN ('directory','contacts','telecom','none')),
    sim_label            text,
    direction            text NOT NULL DEFAULT 'incoming' CHECK (direction IN ('incoming','outgoing')),
    status               text NOT NULL
                         CHECK (status IN ('ringing','answered','not_answered','missed',
                                           'rejected','ended','cancelled','withheld')),
    event_time           timestamptz NOT NULL,
    answered_at          timestamptz,
    ended_at             timestamptz,
    duration_sec         integer CHECK (duration_sec IS NULL OR duration_sec BETWEEN 0 AND 86399),
    client_monotonic_seq bigint NOT NULL,
    privacy_flags        jsonb NOT NULL DEFAULT '{}'::jsonb,
    received_at          timestamptz NOT NULL DEFAULT now(),
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    -- lifecycle monotonicity (SRS §16: never downgrade a settled state)
    CONSTRAINT call_history_answered_after_ring CHECK (answered_at IS NULL OR answered_at >= event_time),
    CONSTRAINT call_history_ended_after_answ CHECK (ended_at IS NULL OR answered_at IS NULL OR ended_at >= answered_at),
    CONSTRAINT call_history_ended_after_ring CHECK (ended_at IS NULL OR ended_at >= event_time),
    CONSTRAINT call_history_duration_matches CHECK (
        duration_sec IS NULL OR
        (answered_at IS NOT NULL AND ended_at IS NOT NULL)
    )
);

-- primary trail + keyset pagination: (user_id, event_time DESC, call_id DESC)
CREATE INDEX call_history_user_time_idx
    ON call_history (user_id, event_time DESC, call_id DESC);

-- caller-number lookups (repeat-caller analytics, auto-response dedupe)
CREATE INDEX call_history_number_time_idx
    ON call_history (caller_number_e164, event_time DESC)
    WHERE caller_number_e164 IS NOT NULL;

-- unresolved-outcomes worker scan
CREATE INDEX call_history_pending_status_idx
    ON call_history (user_id, event_time DESC)
    WHERE status IN ('ringing','not_answered');

-- retention sweep candidate set (SRS DB-6)
CREATE INDEX call_history_received_idx ON call_history (received_at);

CREATE UNIQUE INDEX call_history_device_seq_uidx
    ON call_history (device_id, client_monotonic_seq)
    WHERE device_id IS NOT NULL;

CREATE TRIGGER call_history_updated_at BEFORE UPDATE ON call_history
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 7. auto_response_messages — employee SMS reply templates (SRS §19 Path B)
-- ============================================================================
CREATE TABLE auto_response_messages (
    message_id    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    template_text text NOT NULL,
    is_active     boolean NOT NULL DEFAULT true,
    priority      smallint NOT NULL DEFAULT 0,
    created_at    timestamptz NOT NULL DEFAULT now(),
    updated_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT auto_response_messages_len CHECK (char_length(template_text) BETWEEN 1 AND 480)
);

CREATE INDEX auto_response_messages_user_active_idx
    ON auto_response_messages (user_id, is_active)
    WHERE is_active;

CREATE TRIGGER auto_response_messages_updated_at BEFORE UPDATE ON auto_response_messages
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 8. auto_response_history — one immutable send log per dispatched SMS
-- ============================================================================
CREATE TABLE auto_response_history (
    history_id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id         uuid REFERENCES auto_response_messages (message_id) ON DELETE SET NULL,
    call_id            uuid NOT NULL REFERENCES call_history (call_id) ON DELETE CASCADE,
    sent_to_e164       citext NOT NULL,
    rendered_text      text NOT NULL,
    gateway_message_id text,
    status             text NOT NULL DEFAULT 'queued'
                       CHECK (status IN ('queued','sent','delivered','failed','opt_out')),
    sent_at            timestamptz,
    delivered_at       timestamptz,
    failure_reason     text,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT auto_response_history_delivered_after_sent CHECK (
        delivered_at IS NULL OR (sent_at IS NOT NULL AND delivered_at >= sent_at)
    ),
    CONSTRAINT auto_response_history_sent_after_creation CHECK (sent_at IS NULL OR sent_at >= created_at)
);

CREATE UNIQUE INDEX auto_response_history_gateway_uidx
    ON auto_response_history (gateway_message_id)
    WHERE gateway_message_id IS NOT NULL;

-- one terminal response per call (failed attempts may be retried)
CREATE UNIQUE INDEX auto_response_history_call_terminal_uidx
    ON auto_response_history (call_id)
    WHERE status IN ('queued','sent','delivered');

CREATE INDEX auto_response_history_call_idx ON auto_response_history (call_id, created_at DESC);
CREATE INDEX auto_response_history_recent_idx ON auto_response_history (created_at DESC);

CREATE TRIGGER auto_response_history_updated_at BEFORE UPDATE ON auto_response_history
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 9. notifications — transactional outbox + delivery ledger (SRS BE-2/BE-6)
-- ============================================================================
CREATE TABLE notifications (
    notification_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    call_id         uuid NOT NULL REFERENCES call_history (call_id) ON DELETE CASCADE,
    user_id         uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    channel         text NOT NULL CHECK (channel IN ('hub','email')),
    delivery_state  text NOT NULL DEFAULT 'pending'
                    CHECK (delivery_state IN ('pending','delivered','acknowledged','superseded','failed')),
    publish_attempts integer NOT NULL DEFAULT 0 CHECK (publish_attempts >= 0),
    next_attempt_at timestamptz NOT NULL DEFAULT now(),
    published_at    timestamptz,
    acknowledged_at timestamptz,
    payload         jsonb NOT NULL,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT notifications_ack_after_publish CHECK (
        acknowledged_at IS NULL OR (published_at IS NOT NULL AND acknowledged_at >= published_at)
    )
);

-- outbox dispatcher poll (pending, retry-order)
CREATE INDEX notifications_outbox_idx
    ON notifications (next_attempt_at, notification_id)
    WHERE delivery_state IN ('pending','delivered');

-- replay endpoint: "give me what I missed since cursor"
CREATE INDEX notifications_user_created_idx
    ON notifications (user_id, created_at DESC, notification_id DESC);

CREATE TRIGGER notifications_updated_at BEFORE UPDATE ON notifications
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- ============================================================================
-- 10. refresh_tokens — rotating family w/ device binding + reuse detection
-- ============================================================================
CREATE TABLE refresh_tokens (
    token_id       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        uuid NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    device_id      uuid REFERENCES devices (device_id) ON DELETE CASCADE,
    token_hash     bytea NOT NULL UNIQUE,
    rotated_from   uuid REFERENCES refresh_tokens (token_id) ON DELETE SET NULL,
    issued_at      timestamptz NOT NULL DEFAULT now(),
    expires_at     timestamptz NOT NULL,
    revoked_at     timestamptz,
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT refresh_tokens_expiry CHECK (expires_at > issued_at),
    CONSTRAINT refresh_tokens_revoked_after_issue CHECK (revoked_at IS NULL OR revoked_at >= issued_at)
);

CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);
CREATE INDEX refresh_tokens_device_idx ON refresh_tokens (device_id) WHERE device_id IS NOT NULL;

-- auth middleware hot path: "is this hash live?"
CREATE INDEX refresh_tokens_live_hash_idx
    ON refresh_tokens (token_hash)
    WHERE revoked_at IS NULL;

-- family audit chain for reuse detection (AUTH-2)
CREATE INDEX refresh_tokens_rotated_from_idx
    ON refresh_tokens (rotated_from)
    WHERE rotated_from IS NOT NULL;

-- cleanup worker (BE-7)
CREATE INDEX refresh_tokens_expiry_idx ON refresh_tokens (expires_at);

CREATE TRIGGER refresh_tokens_updated_at BEFORE UPDATE ON refresh_tokens
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

COMMIT;

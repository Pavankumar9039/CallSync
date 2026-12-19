CREATE TABLE IF NOT EXISTS "__EFMigrationsHistory" (
    "MigrationId" character varying(150) NOT NULL,
    "ProductVersion" character varying(32) NOT NULL,
    CONSTRAINT "PK___EFMigrationsHistory" PRIMARY KEY ("MigrationId")
);

START TRANSACTION;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE EXTENSION IF NOT EXISTS citext;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE users (
        user_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        email citext NOT NULL,
        display_name text NOT NULL,
        phone_number_e164 text,
        password_hash text NOT NULL,
        mfa_secret_enc bytea,
        role text NOT NULL DEFAULT 'employee',
        status text NOT NULL DEFAULT 'active',
        locale text NOT NULL DEFAULT 'en',
        timezone text NOT NULL DEFAULT 'UTC',
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT users_pkey PRIMARY KEY (user_id),
        CONSTRAINT users_email_format CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$')
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE auto_response_messages (
        message_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        user_id uuid NOT NULL,
        template_text text NOT NULL,
        is_active boolean NOT NULL DEFAULT TRUE,
        priority smallint NOT NULL DEFAULT 0,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT auto_response_messages_pkey PRIMARY KEY (message_id),
        CONSTRAINT auto_response_messages_len CHECK (char_length(template_text) BETWEEN 1 AND 480),
        CONSTRAINT "FK_auto_response_messages_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE devices (
        device_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        user_id uuid NOT NULL,
        device_label text NOT NULL,
        manufacturer text,
        model text,
        os_version text,
        app_version text,
        install_serial text,
        is_primary_detector boolean NOT NULL DEFAULT FALSE,
        state text NOT NULL DEFAULT 'pending_pairing',
        last_heartbeat_at timestamp with time zone,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT devices_pkey PRIMARY KEY (device_id),
        CONSTRAINT devices_heartbeat_order CHECK (last_heartbeat_at IS NULL OR last_heartbeat_at >= created_at),
        CONSTRAINT "FK_devices_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE holidays (
        holiday_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        user_id uuid NOT NULL,
        holiday_date date NOT NULL,
        name text NOT NULL,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT holidays_pkey PRIMARY KEY (holiday_id),
        CONSTRAINT "FK_holidays_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE user_settings (
        user_id uuid NOT NULL,
        privacy_mode boolean NOT NULL DEFAULT FALSE,
        contact_matching_enabled boolean NOT NULL DEFAULT FALSE,
        notify_outside_working_hours boolean NOT NULL DEFAULT FALSE,
        email_digest_enabled boolean NOT NULL DEFAULT FALSE,
        digest_after_minutes integer NOT NULL DEFAULT 30,
        sms_auto_reply_enabled boolean NOT NULL DEFAULT FALSE,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT user_settings_pkey PRIMARY KEY (user_id),
        CONSTRAINT "FK_user_settings_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE working_hours (
        schedule_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        user_id uuid NOT NULL,
        schedule_name text NOT NULL,
        days smallint[] NOT NULL DEFAULT ('{1,2,3,4,5}'),
        start_time_local time without time zone NOT NULL,
        end_time_local time without time zone NOT NULL,
        timezone text NOT NULL,
        is_active boolean NOT NULL DEFAULT TRUE,
        valid_from date,
        valid_to date,
        emergency_bypass boolean NOT NULL DEFAULT TRUE,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT working_hours_pkey PRIMARY KEY (schedule_id),
        CONSTRAINT working_hours_tz_iana CHECK (timezone <> ''),
        CONSTRAINT working_hours_valid_window CHECK (valid_to IS NULL OR valid_from IS NULL OR valid_to >= valid_from),
        CONSTRAINT working_hours_window CHECK (start_time_local < end_time_local),
        CONSTRAINT "FK_working_hours_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE call_history (
        call_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        event_id uuid NOT NULL,
        user_id uuid NOT NULL,
        device_id uuid,
        caller_number_e164 citext,
        caller_number_hash bytea,
        caller_name text,
        name_source text,
        sim_label text,
        direction text NOT NULL DEFAULT 'incoming',
        status text NOT NULL,
        event_time timestamp with time zone NOT NULL,
        answered_at timestamp with time zone,
        ended_at timestamp with time zone,
        duration_sec integer,
        client_monotonic_seq bigint NOT NULL,
        privacy_flags jsonb NOT NULL,
        received_at timestamp with time zone NOT NULL DEFAULT (now()),
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT call_history_pkey PRIMARY KEY (call_id),
        CONSTRAINT call_history_answered_after_ring CHECK (answered_at IS NULL OR answered_at >= event_time),
        CONSTRAINT call_history_duration_matches CHECK (duration_sec IS NULL OR (answered_at IS NOT NULL AND ended_at IS NOT NULL)),
        CONSTRAINT call_history_ended_after_answ CHECK (ended_at IS NULL OR answered_at IS NULL OR ended_at >= answered_at),
        CONSTRAINT call_history_ended_after_ring CHECK (ended_at IS NULL OR ended_at >= event_time),
        CONSTRAINT "FK_call_history_devices_device_id" FOREIGN KEY (device_id) REFERENCES devices (device_id) ON DELETE SET NULL,
        CONSTRAINT "FK_call_history_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE refresh_tokens (
        token_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        user_id uuid NOT NULL,
        device_id uuid,
        token_hash bytea NOT NULL,
        rotated_from uuid,
        issued_at timestamp with time zone NOT NULL DEFAULT (now()),
        expires_at timestamp with time zone NOT NULL,
        revoked_at timestamp with time zone,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT refresh_tokens_pkey PRIMARY KEY (token_id),
        CONSTRAINT refresh_tokens_expiry CHECK (expires_at > issued_at),
        CONSTRAINT refresh_tokens_revoked_after_issue CHECK (revoked_at IS NULL OR revoked_at >= issued_at),
        CONSTRAINT "FK_refresh_tokens_devices_device_id" FOREIGN KEY (device_id) REFERENCES devices (device_id) ON DELETE CASCADE,
        CONSTRAINT "FK_refresh_tokens_refresh_tokens_rotated_from" FOREIGN KEY (rotated_from) REFERENCES refresh_tokens (token_id) ON DELETE SET NULL,
        CONSTRAINT "FK_refresh_tokens_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE auto_response_history (
        history_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        message_id uuid,
        call_id uuid NOT NULL,
        sent_to_e164 citext NOT NULL,
        rendered_text text NOT NULL,
        gateway_message_id text,
        status text NOT NULL DEFAULT 'queued',
        sent_at timestamp with time zone,
        delivered_at timestamp with time zone,
        failure_reason text,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT auto_response_history_pkey PRIMARY KEY (history_id),
        CONSTRAINT auto_response_history_delivered_after_sent CHECK (delivered_at IS NULL OR (sent_at IS NOT NULL AND delivered_at >= sent_at)),
        CONSTRAINT auto_response_history_sent_after_creation CHECK (sent_at IS NULL OR sent_at >= created_at),
        CONSTRAINT "FK_auto_response_history_auto_response_messages_message_id" FOREIGN KEY (message_id) REFERENCES auto_response_messages (message_id) ON DELETE SET NULL,
        CONSTRAINT "FK_auto_response_history_call_history_call_id" FOREIGN KEY (call_id) REFERENCES call_history (call_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE TABLE notifications (
        notification_id uuid NOT NULL DEFAULT (gen_random_uuid()),
        call_id uuid NOT NULL,
        user_id uuid NOT NULL,
        channel text NOT NULL,
        delivery_state text NOT NULL DEFAULT 'pending',
        publish_attempts integer NOT NULL DEFAULT 0,
        next_attempt_at timestamp with time zone NOT NULL DEFAULT (now()),
        published_at timestamp with time zone,
        acknowledged_at timestamp with time zone,
        payload jsonb NOT NULL,
        created_at timestamp with time zone NOT NULL DEFAULT (now()),
        updated_at timestamp with time zone NOT NULL DEFAULT (now()),
        CONSTRAINT notifications_pkey PRIMARY KEY (notification_id),
        CONSTRAINT notifications_ack_after_publish CHECK (acknowledged_at IS NULL OR (published_at IS NOT NULL AND acknowledged_at >= published_at)),
        CONSTRAINT "FK_notifications_call_history_call_id" FOREIGN KEY (call_id) REFERENCES call_history (call_id) ON DELETE CASCADE,
        CONSTRAINT "FK_notifications_users_user_id" FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE
    );
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX auto_response_history_call_idx ON auto_response_history (call_id, created_at DESC);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX auto_response_history_call_terminal_uidx ON auto_response_history (call_id) WHERE status IN ('queued', 'sent', 'delivered');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX auto_response_history_gateway_uidx ON auto_response_history (gateway_message_id) WHERE gateway_message_id IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX auto_response_history_recent_idx ON auto_response_history (created_at DESC);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX "IX_auto_response_history_message_id" ON auto_response_history (message_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX auto_response_messages_user_active_idx ON auto_response_messages (user_id, is_active) WHERE is_active;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX call_history_device_seq_uidx ON call_history (device_id, client_monotonic_seq) WHERE device_id IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX call_history_event_id_key ON call_history (event_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX call_history_number_time_idx ON call_history (caller_number_e164, event_time DESC) WHERE caller_number_e164 IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX call_history_pending_status_idx ON call_history (user_id, event_time DESC) WHERE status IN ('ringing', 'not_answered');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX call_history_received_idx ON call_history (received_at);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX call_history_user_time_idx ON call_history (user_id, event_time DESC, call_id DESC);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX devices_one_primary_detector_uidx ON devices (user_id) WHERE is_primary_detector AND state IN ('paired', 'active', 'stale');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX devices_stale_idx ON devices (last_heartbeat_at) WHERE state IN ('active', 'stale');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX devices_user_idx ON devices (user_id, created_at);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX devices_user_install_uidx ON devices (user_id, install_serial) WHERE install_serial IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX holidays_user_date_uidx ON holidays (user_id, holiday_date);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX "IX_notifications_call_id" ON notifications (call_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX notifications_outbox_idx ON notifications (next_attempt_at, notification_id) WHERE delivery_state IN ('pending', 'delivered');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX notifications_user_created_idx ON notifications (user_id, created_at DESC, notification_id DESC);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX refresh_tokens_device_idx ON refresh_tokens (device_id) WHERE device_id IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX refresh_tokens_expiry_idx ON refresh_tokens (expires_at);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX refresh_tokens_live_hash_idx ON refresh_tokens (token_hash) WHERE revoked_at IS NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX refresh_tokens_rotated_from_idx ON refresh_tokens (rotated_from) WHERE rotated_from IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX users_email_key ON users (email);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX users_phone_e164_uidx ON users (phone_number_e164) WHERE phone_number_e164 IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX users_role_status_idx ON users (role, status) WHERE status = 'active';
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE INDEX working_hours_user_active_idx ON working_hours (user_id, is_active) WHERE is_active;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    CREATE UNIQUE INDEX working_hours_user_name_uidx ON working_hours (user_id, schedule_name);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219064938_Init_CallBridgeSchema') THEN
    INSERT INTO "__EFMigrationsHistory" ("MigrationId", "ProductVersion")
    VALUES ('20261219064938_Init_CallBridgeSchema', '10.0.0');
    END IF;
END $EF$;
COMMIT;

START TRANSACTION;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    DROP INDEX "IX_notifications_call_id";
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history DROP CONSTRAINT call_history_answered_after_ring;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history DROP CONSTRAINT call_history_ended_after_answ;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history DROP CONSTRAINT call_history_ended_after_ring;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE refresh_tokens ALTER COLUMN token_id SET DEFAULT (uuidv7());
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE notifications ALTER COLUMN notification_id SET DEFAULT (uuidv7());
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history ALTER COLUMN call_id SET DEFAULT (uuidv7());
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history ADD CONSTRAINT call_history_call_user_uidx UNIQUE (call_id, user_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    CREATE INDEX refresh_tokens_revoked_idx ON refresh_tokens (revoked_at) WHERE revoked_at IS NOT NULL;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    CREATE INDEX "IX_notifications_call_id_user_id" ON notifications (call_id, user_id);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    CREATE UNIQUE INDEX notifications_call_channel_uidx ON notifications (call_id, channel) WHERE delivery_state IN ('pending', 'delivered');
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE call_history ADD CONSTRAINT call_history_lifecycle CHECK ((status = 'ringing' AND answered_at IS NULL AND ended_at IS NULL) OR (status = 'answered' AND answered_at IS NOT NULL AND ended_at IS NULL) OR (status = 'ended' AND answered_at IS NOT NULL AND ended_at IS NOT NULL) OR (status IN ('not_answered','missed','rejected','cancelled','withheld') AND answered_at IS NULL AND ended_at IS NULL));
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    CREATE INDEX auto_response_history_sent_to_idx ON auto_response_history (sent_to_e164, created_at DESC);
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    ALTER TABLE notifications ADD CONSTRAINT notifications_call_user_fkey FOREIGN KEY (call_id, user_id) REFERENCES call_history (call_id, user_id) ON DELETE CASCADE;
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    CREATE OR REPLACE FUNCTION validate_working_hours_days() RETURNS trigger AS $days_trigger$
    BEGIN
        IF NEW.days IS NOT NULL
           AND cardinality(NEW.days) <> (SELECT count(DISTINCT d) FROM unnest(NEW.days) d) THEN
            RAISE EXCEPTION 'working_hours.days must not contain duplicate weekday entries';
        END IF;
        RETURN NEW;
    END;
    $days_trigger$ LANGUAGE plpgsql;
    CREATE TRIGGER working_hours_days_validate
        BEFORE INSERT OR UPDATE OF days ON working_hours
        FOR EACH ROW EXECUTE FUNCTION validate_working_hours_days();
    END IF;
END $EF$;

DO $EF$
BEGIN
    IF NOT EXISTS(SELECT 1 FROM "__EFMigrationsHistory" WHERE "MigrationId" = '20261219070946_ReviewFixes') THEN
    INSERT INTO "__EFMigrationsHistory" ("MigrationId", "ProductVersion")
    VALUES ('20261219070946_ReviewFixes', '10.0.0');
    END IF;
END $EF$;
COMMIT;


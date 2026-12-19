-- ============================================================================
-- CallBridge review fixes — 2026-12-19 (schema/REVIEW-2026-12-19.md F-1..F-12)
-- Applied to: Neon production branch + EF mirror (migrations/002_ef_review_fixes.sql)
-- F-1 lifecycle state-machine CHECK · F-2 composite ownership FK · F-3 duplicate
-- notification guard · F-4 cooldown index · F-5 days-dedupe trigger ·
-- F-9 uuidv7() defaults (PG18) · F-12 revoked-token sweep index
-- F-6 (overnight shifts) intentionally NOT shipped — pending PO decision.
-- ============================================================================

BEGIN;

-- F-1: bind lifecycle timestamps to status (replaces 3 ordering-only CHECKs)
ALTER TABLE call_history
    DROP CONSTRAINT call_history_answered_after_ring,
    DROP CONSTRAINT call_history_ended_after_answ,
    DROP CONSTRAINT call_history_ended_after_ring,
    ADD CONSTRAINT call_history_lifecycle CHECK (
        (status = 'ringing'         AND answered_at IS NULL     AND ended_at IS NULL) OR
        (status = 'answered'        AND answered_at IS NOT NULL AND ended_at IS NULL) OR
        (status = 'ended'           AND answered_at IS NOT NULL AND ended_at IS NOT NULL) OR
        (status IN ('not_answered','missed','rejected','cancelled','withheld')
                                    AND answered_at IS NULL     AND ended_at IS NULL)
    );

-- F-2: composite ownership guard (call notification must match call owner)
ALTER TABLE call_history
    ADD CONSTRAINT call_history_call_user_uidx UNIQUE (call_id, user_id);

ALTER TABLE notifications
    ADD CONSTRAINT notifications_call_user_fkey
    FOREIGN KEY (call_id, user_id) REFERENCES call_history (call_id, user_id)
    ON DELETE CASCADE;

-- F-3: one live delivery per (call, channel); superseded/failed exempt
CREATE UNIQUE INDEX notifications_call_channel_uidx
    ON notifications (call_id, channel)
    WHERE delivery_state IN ('pending', 'delivered');

-- F-4: auto-response cooldown lookup path
CREATE INDEX auto_response_history_sent_to_idx
    ON auto_response_history (sent_to_e164, created_at DESC);

-- F-5: working_hours.days must not contain duplicate weekday entries
CREATE OR REPLACE FUNCTION validate_working_hours_days() RETURNS trigger AS $$
BEGIN
    IF NEW.days IS NOT NULL
       AND cardinality(NEW.days) <> (SELECT count(DISTINCT d) FROM unnest(NEW.days) d) THEN
        RAISE EXCEPTION 'working_hours.days must not contain duplicate weekday entries';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER working_hours_days_validate
    BEFORE INSERT OR UPDATE OF days ON working_hours
    FOR EACH ROW EXECUTE FUNCTION validate_working_hours_days();

-- F-9: time-ordered UUIDs on hot-ingest tables (PG18 built-in uuidv7)
ALTER TABLE call_history   ALTER COLUMN call_id         SET DEFAULT uuidv7();
ALTER TABLE notifications  ALTER COLUMN notification_id SET DEFAULT uuidv7();
ALTER TABLE refresh_tokens ALTER COLUMN token_id        SET DEFAULT uuidv7();

-- F-12: revoked/rotated token sweep support
CREATE INDEX refresh_tokens_revoked_idx
    ON refresh_tokens (revoked_at)
    WHERE revoked_at IS NOT NULL;

COMMIT;

-- Verification notes (run after apply):
--   SELECT uuidv7();                                  -- 1 row
--   SELECT conname FROM pg_constraint WHERE conrelid='call_history'::regclass AND contype='c';  -- includes call_history_lifecycle
--   SELECT tgname FROM pg_trigger WHERE tgrelid='working_hours'::regclass;                       -- includes days validator

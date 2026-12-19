-- ============================================================================
-- CallBridge sample data — file: 002_sample_data.sql
-- Fixed UUIDs so foreign keys stay stable across environments.
-- ============================================================================

BEGIN;

-- ---------------------------------------------------------------- users
INSERT INTO users (user_id, email, display_name, phone_number_e164, password_hash, role, timezone) VALUES
    ('11111111-1111-4111-8111-111111111111', 'pavan@coffeeweb.com', 'Pavan Kumar', '+919876543210',
     '$argon2id$REPLACE_ME', 'admin', 'Asia/Kolkata'),
    ('22222222-2222-4222-8222-222222222222', 'rahul@coffeeweb.com', 'Rahul Sharma', '+919876543211',
     '$argon2id$REPLACE_ME', 'employee', 'Asia/Kolkata')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- user_settings (1:1)
INSERT INTO user_settings (user_id, privacy_mode, contact_matching_enabled, email_digest_enabled, digest_after_minutes, sms_auto_reply_enabled) VALUES
    ('11111111-1111-4111-8111-111111111111', false, false, false, 30, false),
    ('22222222-2222-4222-8222-222222222222', true, true, true, 15, false)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- devices (multiple per user; one primary)
INSERT INTO devices (device_id, user_id, device_label, manufacturer, model, os_version, app_version, install_serial, is_primary_detector, state, last_heartbeat_at, created_at) VALUES
    ('33333333-3333-4333-8333-333333333331', '11111111-1111-4111-8111-111111111111',
     'Pixel 7 · Personal', 'Google', 'Pixel 7', 'Android 16', '0.1.0', 'install-pavan-001',
     true, 'active', now() - interval '5 minutes', now() - interval '3 days'),
    ('33333333-3333-4333-8333-333333333332', '11111111-1111-4111-8111-111111111111',
     'Spare handset', 'Samsung', 'A54', 'Android 15', '0.1.0', 'install-pavan-002',
     false, 'pending_pairing', NULL, now() - interval '1 day')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- working_hours (multiple schedules)
INSERT INTO working_hours (schedule_id, user_id, schedule_name, days, start_time_local, end_time_local, timezone, is_active, valid_from, valid_to, emergency_bypass) VALUES
    ('44444441-4444-4441-8441-444444444441', '11111111-1111-4111-8111-111111111111',
     'Standard office', '{1,2,3,4,5}', '09:00', '18:00', 'Asia/Kolkata', true, DATE '2026-01-01', NULL, true),
    ('44444442-4444-4442-8442-444444444442', '11111111-1111-4111-8111-111111111111',
     'Saturday support', '{6}', '10:00', '14:00', 'Asia/Kolkata', true, DATE '2026-06-01', DATE '2026-12-31', true)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- holidays (per user)
INSERT INTO holidays (holiday_id, user_id, holiday_date, name) VALUES
    ('55555551-5555-4551-8551-555555555551', '11111111-1111-4111-8111-111111111111', DATE '2027-01-26', 'Republic Day'),
    ('55555552-5555-4552-8552-555555555552', '11111111-1111-4111-8111-111111111111', DATE '2027-08-15', 'Independence Day')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- call_history
INSERT INTO call_history
    (call_id, event_id, user_id, device_id, caller_number_e164, caller_name, name_source, sim_label, direction, status, event_time, answered_at, ended_at, duration_sec, client_monotonic_seq, privacy_flags) VALUES
    ('aaaaaaaa-0001-4a01-8001-000000000001', '00000000-0000-4000-8000-000000000001',
     '11111111-1111-4111-8111-111111111111', '33333333-3333-4333-8333-333333333331',
     '+919876543211', 'Rahul Sharma', 'directory', 'SIM 1', 'incoming', 'ended',
     now() - interval '1 hour', now() - interval '58 minutes', now() - interval '40 minutes', 1140, 1, '{}'::jsonb),
    ('aaaaaaaa-0002-4a02-8002-000000000002', '00000000-0000-4000-8000-000000000002',
     '11111111-1111-4111-8111-111111111111', '33333333-3333-4333-8333-333333333331',
     '+441632960961', 'Unknown', 'none', 'SIM 1', 'incoming', 'missed',
     now() - interval '3 hours', NULL, NULL, NULL, 2, '{"withheld": false}'::jsonb),
    ('aaaaaaaa-0003-4a03-8003-000000000003', '00000000-0000-4000-8000-000000000003',
     '11111111-1111-4111-8111-111111111111', '33333333-3333-4333-8333-333333333331',
     NULL, 'Unknown', 'none', 'SIM 2', 'incoming', 'withheld',
     now() - interval '6 hours', NULL, NULL, NULL, 3, '{"withheld": true}'::jsonb)
ON CONFLICT DO NOTHING;

-- duplicate submission guard (SRS DB requirement 5): same EventId replayed -> no-op
INSERT INTO call_history (event_id, user_id, caller_number_e164, caller_name, status, event_time, client_monotonic_seq)
VALUES ('00000000-0000-4000-8000-000000000002',
        '11111111-1111-4111-8111-111111111111', '+441632960961', 'Unknown', 'missed',
        now() - interval '3 hours', 2)
ON CONFLICT (event_id) DO NOTHING;

-- ---------------------------------------------------------------- auto_response_messages
INSERT INTO auto_response_messages (message_id, user_id, template_text, is_active, priority) VALUES
    ('66666661-6666-4661-8661-666666666661', '11111111-1111-4111-8111-111111111111',
     'Hi {{caller_name}}, Pavan is in a meeting till 18:00 IST. Please call after 18:00.', true, 10),
    ('66666662-6666-4662-8662-666666666662', '11111111-1111-4111-8111-111111111111',
     'Will call you back within 30 minutes.', false, 5)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- auto_response_history
INSERT INTO auto_response_history (history_id, message_id, call_id, sent_to_e164, rendered_text, gateway_message_id, status, sent_at, delivered_at, created_at) VALUES
    ('77777771-7777-4771-8771-777777777771',
     '66666661-6666-4661-8661-666666666661',
     'aaaaaaaa-0002-4a02-8002-000000000002',
     '+919876543211',
     'Hi there, Pavan is in a meeting till 18:00 IST. Please call after 18:00.',
     'gw-msg-0000ff01', 'delivered',
     now() - interval '2 hours 55 minutes', now() - interval '2 hours 54 minutes',
     now() - interval '3 hours')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- notifications (outbox)
INSERT INTO notifications (notification_id, call_id, user_id, channel, delivery_state, publish_attempts, payload, published_at, acknowledged_at) VALUES
    ('88888881-8888-4881-8881-888888888881',
     'aaaaaaaa-0001-4a01-8001-000000000001',
     '11111111-1111-4111-8111-111111111111',
     'hub', 'acknowledged', 1,
     '{"displayName":"Rahul","status":"ended","durationSec":1140}'::jsonb,
     now() - interval '59 minutes', now() - interval '39 minutes'),
    ('88888882-8888-4882-8882-888888888882',
     'aaaaaaaa-0003-4a03-8003-000000000003',
     '11111111-1111-4111-8111-111111111111',
     'email', 'pending', 0,
     '{"displayName":"Withheld number","status":"withheld"}'::jsonb,
     NULL, NULL)
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- refresh_tokens (rotation + device binding)
INSERT INTO refresh_tokens (token_id, user_id, device_id, token_hash, rotated_from, issued_at, expires_at, revoked_at) VALUES
    ('99999991-9999-4991-8991-999999999991',
     '11111111-1111-4111-8111-111111111111', NULL,
     sha256('web-refresh-orig'::bytea), NULL,
     now() - interval '2 days', now() + interval '28 days',
     now() - interval '1 day'),
    ('99999992-9999-4992-8992-999999999992',
     '11111111-1111-4111-8111-111111111111', NULL,
     sha256('web-refresh-rotated'::bytea),
     '99999991-9999-4991-8991-999999999991',
     now() - interval '1 day', now() + interval '29 days', NULL),
    ('99999993-9999-4993-8993-999999999993',
     '11111111-1111-4111-8111-111111111111', '33333333-3333-4333-8333-333333333331',
     sha256('device-refresh-live'::bytea), NULL,
     now() - interval '3 hours', now() + interval '27 days', NULL)
ON CONFLICT DO NOTHING;

COMMIT;

-- ---------------------------------------------------------------------------
-- Keyset pagination (SRS DB requirement 6/7) — newest-first trail for a user:
--
--   SELECT call_id, caller_number_e164, caller_name, status, event_time, duration_sec
--   FROM call_history
--   WHERE user_id = :user_id
--   ORDER BY event_time DESC, call_id DESC
--   LIMIT 50;
--
-- Next page uses the last row's tuple:
--   WHERE user_id = :user_id
--     AND (event_time, call_id) < (:last_event_time, :last_call_id)
--   ORDER BY event_time DESC, call_id DESC LIMIT 50;
--
-- Served by call_history_user_time_idx (user_id, event_time DESC, call_id DESC).
-- ---------------------------------------------------------------------------

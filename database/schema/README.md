# CallBridge database schema (Neon PostgreSQL)

Canonical DDL ahead of EF migrations. Files:

| File | Purpose | Proof |
|---|---|---|
| `001_create_tables.sql` | 10 tables, all constraints, indexes, `updated_at` triggers | applied clean on PostgreSQL 18 (verify command below) |
| `002_sample_data.sql` | Fixed-UUID fixtures + duplicate-EventId replay demo + keyset pagination template | counts + `dup_rejected = 1` verified |

Verify locally (sudo-free scratch cluster):

```bash
# scratch cluster (port 5433, trust auth — /tmp/opencode/pgdata)
pg_ctl -D /tmp/opencode/pgdata -l /tmp/opencode/pg.log -o "-p 5433 -k /tmp/opencode" start
psql -h /tmp/opencode -p 5433 -U scratch -d postgres \
  -v ON_ERROR_STOP=1 -f database/schema/001_create_tables.sql
psql -h /tmp/opencode -p 5433 -U scratch -d postgres \
  -v ON_ERROR_STOP=1 -f database/schema/002_sample_data.sql
```

Against Neon:

```bash
psql "$NEON_POOLED_URL" -v ON_ERROR_STOP=1 -f database/schema/001_create_tables.sql
psql "$NEON_POOLED_URL" -v ON_ERROR_STOP=1 -f database/schema/002_sample_data.sql   # dev/staging branches only
```

## ER diagram

```mermaid
erDiagram
    USERS ||--|| USER_SETTINGS : "1:1 preferences"
    USERS ||--o{ DEVICES : "registers many phones"
    USERS ||--o{ WORKING_HOURS : "may hold several schedules"
    USERS ||--o{ HOLIDAYS : "blackout dates"
    USERS ||--o{ CALL_HISTORY : "owns trailing data"
    USERS ||--o{ AUTO_RESPONSE_MESSAGES : "authors templates"
    USERS ||--o{ NOTIFICATIONS : "delivery ledger (denormalized)"
    USERS ||--o{ REFRESH_TOKENS : "token families"

    DEVICES |o..o{ CALL_HISTORY : "reported by (SET NULL on revoke)"
    DEVICES |o--o{ REFRESH_TOKENS : "device-scoped sessions"

    CALL_HISTORY ||--o{ NOTIFICATIONS : "one event -> one or more deliveries"
    CALL_HISTORY ||--o{ AUTO_RESPONSE_HISTORY : "missed call -> SMS log"
    AUTO_RESPONSE_MESSAGES |o..o{ AUTO_RESPONSE_HISTORY : "template ref (SET NULL)"
    REFRESH_TOKENS |o--o| REFRESH_TOKENS : "rotated_from (family chain)"
```

## Relationships

| Relationship | Cardinality | FK behavior | Why |
|---|---|---|---|
| `users → user_settings` | 1:1 (PK = FK) | CASCADE | Kill account, kill prefs |
| `users → devices` | 1:N | CASCADE | Devices are user-provisioned (PAIR-4) |
| `devices → call_history` | 0..1 | **SET NULL** | Trail survives device revocation (audit) |
| `call_history → notifications` | 1..N | CASCADE | No notification without its event |
| `auto_response_messages → auto_response_history` | 0..1 ref | **SET NULL** | Send log immutable even if template deleted |
| `call_history → auto_response_history` | 0..1 terminal | CASCADE | Erasure consistency with the call |
| `refresh_tokens.rotated_from` self-FK | chain | SET NULL | Reuse detection walks the family (AUTH-2); deleting an old link must not cascade-destroy current tokens |
| `devices → refresh_tokens` | 0..N | CASCADE | Revoking a phone kills its sessions (PAIR-4) |

## Decision notes

- **IDs**: UUID (`gen_random_uuid()`, PG13+ built-in) on all surrogate keys; `event_id` = client-generated mobile UUID — ingestion is `ON CONFLICT (event_id) DO NOTHING`, giving idempotent replay (mobile retry storms, offline backfill).
- **Timestamps**: `TIMESTAMPTZ` everywhere; wall-clock fields (`start/end_time_local`) use `time` because working hours are tz-scoped by the `timezone` column (DST handled by the engine evaluating per instant, SRS §18).
- **Phone/email as `citext`**: case-insensitive matching for caller resolution and login without extra normalizer functions.
- **Number dedupe vs privacy**: `caller_number_e164` readable + `caller_number_hash bytea` (blind-index slot, SRS DB-8 defense-in-depth) — app-layer keyed hashing arrives with SEC-4; the column exists so the index can be backfilled without a migration rewrite.
- **Monotonic ingestion**: `call_history(device_id, client_monotonic_seq)` unique (partial — device may be null) guards out-of-order uploads; lifecycle `CHECK`s (E.g. `ended_at >= answered_at >= event_time`) encode the SRS §16 monotonic status rules at the storage layer.
- **Keyset pagination**: `(user_id, event_time DESC, call_id DESC)` — index-only scan path for the trail API; tuple-comparison cursor documented in `002_sample_data.sql`; offset pagination intentionally avoided.
- **Outbox**: `notifications` = transactional outbox (`pending → delivered → acknowledged/superseded/failed`) with partial `(next_attempt_at, notification_id)` dispatcher index; `payload jsonb` keeps SignalR shape evolvable.
- **Terminal SMS**: partial unique index — one live response per `call_id` (failed send may retry without violating "one reply per missed call").
- **Cross-user protection** (requirement 10): every per-user table carries `user_id`; app layer enforces scope (EF global query filters, SRS AUTH-5). Optional defense-in-depth RLS (documented, not enabled by default):

```sql
ALTER TABLE call_history ENABLE ROW LEVEL SECURITY;
CREATE POLICY call_history_scoped ON call_history
    USING (user_id = current_setting('app.user_id')::uuid);
-- Set per-request via SET LOCAL app.user_id = '<uuid>' inside the transaction.
```

- **Neon specifics**: `citext` extension used (supported on Neon); pooled connection strings (DB-1); tables only — **no** `organisations`/`directory_entries`/`audit_log` in this pass: those arrive when SRS GAP-1 / FR-12 land, per "do not create unnecessary tables".
- **Deviation log**: SRS §11 also listed `pairing_codes`, `directory_entries`, `feature_flags`, etc. Deferred to their owning build tasks; this file covers the requested 10 exactly.

## Index roster (beyond PK/unique)

| Index | Serves |
|---|---|
| `users_role_status_idx` (partial active) | Admin directory queries |
| `devices_user_idx`, `devices_stale_idx` (partial) | Device page; stale sweep worker (BE-7) |
| `working_hours_user_active_idx` (partial) | Working-hours evaluation hot path |
| `call_history_user_time_idx` | Trail API + keyset pagination |
| `call_history_number_time_idx` (partial) | Repeat-caller / auto-response checks |
| `call_history_pending_status_idx` (partial) | Outcome reconciliation scan |
| `call_history_received_idx` | Retention sweep (DB-6) |
| `auto_response_messages_user_active_idx` (partial) | Template selection |
| `auto_response_history_call_idx`, `..._recent_idx` | Call detail enrichment; SMS ops board |
| `notifications_outbox_idx` (partial pending) | Dispatcher poll |
| `notifications_user_created_idx` | Replay endpoint (`?since=`) (BE-6) |
| `refresh_tokens_*` | Auth hot path, family audit, expiry cleanup |

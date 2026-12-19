# Software Requirements Specification — CallBridge

| Field | Value |
|---|---|
| Document ID | SRS-CB-001 |
| Version | 1.0.0 (Draft for Review) |
| Date | 2026-12-19 |
| Status | Draft — pending stakeholder approval |
| Product | CallBridge |
| Repo working name | CallSync (align naming before implementation) |
| Prepared by | Software Architecture / Business Analysis |
| Related documents | Vision brief (chat), this SRS |

> **Legend**
> - Requirement priority: **P0** = must-have for v1, **P1** = should-have for v1, **P2** = nice-to-have / deferred.
> - Android capability tags: **[CONFIRMED]** = publicly documented platform API, stable behavior. **[VALIDATION REQUIRED]** = behavior varies or cannot be assumed; must be proven on target devices/OS builds before v1 design is locked. **[NOT FEASIBLE]** = not reliably achievable via public APIs.
> - Every requirement has an ID. Acceptance criteria (AC) are numbered `AC-<reqId>-<n>`.

---

## 1. Project Overview

CallBridge bridges the physical gap created by a corporate policy: employees lock their personal mobile phones in office lockers during working hours and therefore cannot see who is calling.

The system consists of:

1. **Android mobile application** (Kotlin) — installed on the employee's personal phone. It runs a privileged call-detection component (Telecom `CallScreeningService`, backed by `TelephonyManager` state detection) that detects an incoming call, extracts available caller information, and uploads a **call event** to the backend. It also classifies the call outcome (answered / not answered, and — where platform policy permits — rejected vs. missed) and synchronises with the backend using Room + WorkManager.
2. **ASP.NET Core backend** (Web API + SignalR) — ingests call events, normalises phone numbers, resolves the number against the corporate caller directory and employee contact entries, evaluates per-employee working hours / availability rules, and publishes the notification.
3. **React web application** (TypeScript) — the employee **laptop client**. It authenticates as the employee, maintains a SignalR connection, and surfaces real-time toast + native browser notifications for incoming calls, including live status updates (ringing → answered/ended) and call duration.
4. **Neon PostgreSQL** database — system of record for users, organisations, devices, call events, working hours, caller directory, notifications and audit data, accessed via Entity Framework Core (Npgsql).
5. **Admin console** (React, role-gated) — user management, device management, working-hours defaults, caller directory management, notification configuration, and audit viewing.

The v1 target platform is **Android only**. iOS is out of scope (see §4, §28).

```
          ┌──────────────────────── Android (Kotlin) ────────────────────────┐
          │  CallScreeningService ─┐                                         │
          │  TelephonyManager ─────┼─► Call Event Detector ─► Room (local)   │
          │  (call-state events)   │         │               ▲   │ outbox  │
          │  CallLog (status,      │         ▼               │   ▼         │
          │   gated permission) ───┘   HTTPS/REST + JWT ◄──── WorkManager   │
          └────────────────────────────────┬────────────────────────────────┘
                                           │ (call events, status updates)
                                           ▼
        ┌──────────────────────── ASP.NET Core 10 (LTS) ─────────────────────┐
        │  REST API (ingest, query, admin)   SignalR Hub (real-time push)   │
        │  Auth: JWT + rotating refresh      EF Core / Npgsql               │
        │  Directory resolver · Working-hours engine · Notification outbox  │
        └───────────────────┬───────────────────────────────┬───────────────┘
                            │ SignalR (WSS)                 │
                            ▼                               ▼
                ┌────────────────────────┐        ┌─────────────────┐
                │ React laptop client    │        │ Neon PostgreSQL │
                │ (toast + browser notif)│        │ (system of rec.)│
                └────────────────────────┘        └─────────────────┘
```

---

## 2. Problem Statement

Corporate employees are required to store personal mobile phones in lockers during office hours to protect customer data and maintain focus. Consequences today:

- A customer, client, or family member calling an employee's **personal mobile number** reaches an unanswered call. The employee cannot see who is calling (name, relationship, urgency).
- The call may be **business-critical** (customer escalation) or **personal** (family emergency); in both cases the employee loses the context to decide on response.
- Existing workarounds (call forwarding to desk lines, dual-SIM work phones) fail because employees increasingly have **one personal phone and one personal number**, and desk lines do not expose caller identity from personal contacts.
- There is **no record** of who called while the phone was stored, so the employee cannot triage returning calls efficiently.

CallBridge must, without requiring the employee to handle the phone during office hours, make the employee aware on their **office laptop** that an incoming call is arriving on their mobile, show who is calling, show how the call ended (answered/missed/rejected), and record the call for follow-up.

**Explicit product boundary discovered during analysis:** CallBridge is a *notification and metadata* product, not a call-handling product. It does not answer, forward, record, or transfer calls, and it never processes call audio or message content.

---

## 3. Project Objectives

| ID | Objective | Measure |
|---|---|---|
| OBJ-1 | Surface incoming personal-mobile calls on the office laptop in real time during working hours | ≥ 95% of calls detected while the phone has network connectivity are visible on the laptop within 3 s (p95) |
| OBJ-2 | Show useful caller context | Caller display name from corporate directory and/or device contacts; number always shown |
| OBJ-3 | Record complete call trails | Every detected call has a lifecycled record: detected → ringing → (answered \| not answered) → (duration) → notification delivered |
| OBJ-4 | Respect privacy, policy and platform constraints | No call audio/content access; explicit consent; platform-permission usage justified per Play policy; DPA/GDPR controls |
| OBJ-5 | Operate reliably in a hostile mobile background execution environment | Survives Doze/App Standby/OEM app killers on target pilot devices; recovers missed events after reconnect |
| OBJ-6 | Be administrable at organisational scale | IT admin can provision a user + device in < 5 minutes; org-wide defaults for working hours and privacy |
| OBJ-7 | Contain costs | No uncontrolled SMS or API spend; automatic responses are budgeted and opt-in |

---

## 4. Scope of the Application

### 4.1 In scope (v1)

- Android (API 29+ / Android 10 and newer) app for employee personal phones.
- Incoming-call detection (single active incoming call per SIM; multi-SIM supported).
- Call metadata capture: caller number, caller display name (device contacts and/or backend directory), SIM/subscription, timestamps.
- Call event upload, storage, deduplication and lifecycle management.
- Real-time desktop notification via SignalR with reconnect/outbox replay.
- Call status lifecycle: ringing → answered / not answered → ended (+duration); missed vs. rejected classification where platform permissions allow (§16).
- Working-hours engine (org defaults + per-employee overrides + holidays + availability status).
- Device registration and QR-code pairing; device revocation and limits.
- JWT access tokens + rotating refresh tokens; employee identity (laptop) distinct from device identity (phone).
- Offline queueing and sync on the mobile app.
- Admin console: users, devices, working hours, directory, settings, audit log.
- Basic metrics: notification delivery, latency, error rates.
- Optional (P1): automatic response — backend SMS gateway reply templates (§19).
- Optional (P1): email digest fallback when the laptop is offline.

### 4.2 Out of scope (v1)

- **iOS / desktop-native clients** (macOS/Windows apps) — Android + browser only.
- Call forwarding, answering, call transfer, conference integration.
- **Recording, transcription, or processing of call audio or SMS content** in any form (permanent product boundary).
- Voicemail detection (§16, §25 — not reliably feasible via public API).
- WhatsApp/Telegram/IM call detection.
- Outgoing call tracking (only needed to suppress the detector's sensitivity to outgoing-call state transitions).
- Call-to-ticket/CRM workflow integration (future).
- Employee self-service on personal laptops (the React client targets office laptops; BYO-home usage is a policy decision, §28).
- Custom in-house SMS sending from the mobile (v1 uses the backend gateway path if automatic responses are enabled).

### 4.3 Assumptions

| ID | Assumption | Impact if wrong |
|---|---|---|
| A-1 | Employees own Android 10+ personal phones and carry them to the office | Pilot cohort shrinks; iOS or locker-dock alternative needed |
| A-2 | Office laptops have internet access, a modern Chromium-based or Firefox browser, and the corporate network permits persistent secure WebSockets to the backend | If WSS is blocked, real-time fails (§27 R-4); fallback is polling with reduced latency targets |
| A-3 | A corporate caller directory (employee phone numbers, and optionally client/vendor numbers) can be sourced or imported as CSV/API | Caller names degrade to device-contact-only resolution or bare numbers |
| A-4 | Pilot size ≈ up to 5,000 employees; design headroom 50,000 | Scale-out architecture unchanged |
| A-5 | Single organisation initially; schema keeps `organisation_id` for SaaS multi-tenancy later | No impact on v1 |
| A-6 | IT can deploy to phones via MDM (e.g., Intune/Knox) **or** employees sideload the internal APK; Play Store distribution is a secondary channel (§24, §27 R-1) | Distribution friction |
| A-7 | Phones remain powered on with network connectivity in lockers (Wi-Fi or cellular) | Detection fails; needs locker-area network assessment |

---

## 5. User Roles

| Role | Who | Key capabilities | Laptop client | Phone app |
|---|---|---|---|---|
| **Employee** | Office staff | Own dashboard (call trail, today's calls), manage own working-hours profile, pair/own devices, view own devices, configure own optional auto-reply templates (if enabled by org), consent management | ✔ (primary) | ✔ (device owner) |
| **Manager** *(P2, optional)* | Team leads | View call-activity summary for *team members who have opted in*, in aggregate only (counts, responsiveness) — **never** call metadata unless the member has explicitly opted in | ✔ | — |
| **IT Admin** | IT/ops staff | Org settings, working-hours defaults & holidays, caller directory CRUD (import), user lifecycle (create/suspend/offboard), device approval/revocation, feature flags (auto-response, email fallback), audit log, metrics dashboards | ✔ | — (may pair test devices) |
| **System admin (Super Admin)** | Platform owner | Tenant/org management, SMS gateway account config, quotas, security configuration, data retention policy, background job monitoring | ✔ | — |

Authorization rule of thumb (enforced by policies, not role checks alone): **an employee may ever only see call metadata whose number they own or numbers explicitly shared with them by policy**. Managers and admins see aggregate/audit data, not personal call metadata (except IT Admin for support, with audit logging).

---

## 6. Functional Requirements (top-level)

These are the behavioural headline requirements; component detail is in §8–§21.

| ID | Requirement | Priority |
|---|---|---|
| FR-01 | The system shall detect incoming calls on the employee's Android phone while the phone is unattended, and create a durable call event | P0 |
| FR-02 | The system shall transmit available caller information (number, contact/directory name, SIM, timestamps) to the backend without user interaction | P0 |
| FR-03 | The system shall display a real-time notification on the employee's office laptop for qualifying call events while the employee is signed in | P0 |
| FR-04 | The system shall track call outcome (answered / not answered, duration, and rejected vs. missed where platform permissions permit) and update the laptop notification live | P0 |
| FR-05 | The system shall notify only within configured working hours and availability rules, except for whitelisted emergency callers | P0 |
| FR-06 | The system shall queue call events when offline (phone has no connectivity) and synchronise without loss or duplication when back online | P0 |
| FR-07 | The system shall associate each employee with one or more registered phone (mobile) devices via a secure pairing flow | P0 |
| FR-08 | The system shall support employee self-service and IT-admin operations: pair/revoke devices, configure working hours, manage the caller directory, browse own call history | P0 |
| FR-09 | The system shall support opt-in automatic responses for calls missed during working hours via a backend SMS gateway with budgets and consent controls | P1 |
| FR-10 | The system shall fall back to an email digest when the laptop has been offline and notifications were missed | P1 |
| FR-11 | The system shall provide an admin console with org configuration, user/device management, and audit log | P0 |
| FR-12 | The system shall record audit entries for all security-sensitive actions (login, pairing, revocation, settings changes, admin directory edits) | P0 |

**AC-FR-01**
- AC-FR-01-1: Given a pilot Android 10+ phone with the role granted and screen locked, when a call arrives from a known number, then a call event is persisted locally within 2 s of ringing.
- AC-FR-01-2: Given the detector is unavailable (role revoked, OEM kill), when a call arrives and the app later runs, then TelephonyManager fallback detection + call-log backfill recover the event without duplicates (§20).
- AC-FR-01-3: Verified on the device matrix in §23 (Pixel, Samsung, Xiaomi-class OEM ROMs).

**AC-FR-03**
- AC-FR-03-1: Given the laptop tab is open and authenticated, when the backend receives a qualifying call event, then a toast + native browser notification appear within 3 s (p95).
- AC-FR-03-2: Given the browser tab is closed but the browser is running, then a native notification still appears (service/worker registration, §9).

**AC-FR-05 / FR-08 / FR-12** — verified through the component ACs in §14, §17, §18, §22.

---

## 7. Non-Functional Requirements

| ID | Category | Requirement | Priority |
|---|---|---|---|
| NFR-1 | Latency | Detect→laptop notification p95 ≤ 3 s, p99 ≤ 6 s (phone online, laptop connected) | P0 |
| NFR-2 | Availability | Backend 99.9% monthly during business hours; SignalR delivery success ≥ 99.5% for connected clients | P0 |
| NFR-3 | Scale | 5,000 employees, 50 calls/s peak ingest (lunch-hour burst), 50,000 orgs headroom; SignalR scale-out design required (§10) | P0 |
| NFR-4 | Mobile battery | ≤ 2%/day attributable overhead on a Pixel 7-class device (measured with battery-historian) | P0 |
| NFR-5 | Mobile data | ≤ 5 MB/day average per device (call events are < 2 KB each) | P1 |
| NFR-6 | Security | OWASP ASVS L2; TLS 1.2+ (1.3 preferred); ASVS mapping in test plan; no secrets in client bundles | P0 |
| NFR-7 | Privacy | DPDP Act (India) + GDPR-aligned: consent, minimisation, retention, right-to-erasure (§22) | P0 |
| NFR-8 | Accessibility | Web client WCAG 2.1 AA; notifications have non-audio cues (visual + optional sound) | P1 |
| NFR-9 | i18n | English (en) fully supported; architecture ready for additional locales; dates/times per user timezone | P1 |
| NFR-10 | Maintainability | .NET 10 (LTS) + React 19 + Kotlin 2.x on pinned toolchains; CI enforces build, test, lint, SCA on every PR | P0 |
| NFR-11 | Observability | Structured logs (Serilog), OpenTelemetry traces, App Insights dashboards; correlation ID on 100% of API calls | P0 |
| NFR-12 | Compatibility | Browsers: Chromium last 2 versions + Firefox ESR; Android 10 (API 29)–latest; screen readers on web | P1 |
| NFR-13 | Data durability | Call event writes durable before laptop notification is emitted (write-ahead via outbox, §10) | P0 |

---

## 8. Android Mobile Application Requirements

**Stack (confirmed):** Kotlin 2.x, minSdk 29, targetSdk latest stable (35/36), Room, WorkManager, `com.microsoft.signalr:signalr` (WebSocket transport), Retrofit/OkHttp or Ktor client, MVVM.

| ID | Requirement | Capability tag | Priority |
|---|---|---|---|
| CDD-1 | The app **detects incoming calls** via Telecom `CallScreeningService` (API 26+, role-gated `ROLE_CALL_SCREENING` on API 29+). `onScreenCall(Call.Details)` extracts number, `Call.Details.getDisplayName()`, caller-id verification status, and subscription. The service must call `respondToCall(...)` (ALLOW) **immediately** so screening never delays or blocks ring behaviour | [CONFIRMED] | P0 |
| CDD-2 | The app **does not assume** `CallScreeningService` reveals the call outcome. Screening events are start-of-call only (§16) | [CONFIRMED — documented limitation] | P0 |
| CDD-3 | A **TelephonyManager state detector** (`TelephonyCallback.CallStateListener` on API 31+, `PhoneStateListener` on 29/30; `READ_PHONE_STATE`) runs as the fallback and cross-check detector, observing `CALL_STATE_RINGING / OFFHOOK / IDLE` per subscription | [CONFIRMED] | P0 |
| CDD-4 | Detector **deduplication**: screening event + telephony event for the same ring are fused into one call session keyed by (SIM, number, time window ≤ 8 s). Exactly one call event is created per ring | [CONFIRMED — app logic] | P0 |
| CDD-5 | **Call outcome classification** (§16): RINGING→OFFHOOK = answered; RINGING→IDLE = not answered. Rejected vs missed requires `READ_CALL_LOG` (CallLog `TYPE = REJECTED` vs `MISSED`) via a `ContentObserver` or WorkManager backfill. Without call-log access the record remains `not_answered` | Classification via log: [CONFIRMED API]; permission is policy-restricted: [VALIDATION REQUIRED] | P0 |
| CDD-6 | The app shall **not** claim or require `InCallService`/default-dialer in v1 (answer/hold/respond-via-text capabilities are unnecessary for v1 and carry heavy platform-policy burden) | [CONFIRMED decision] | P0 |
| CDD-7 | **Foreground reliability**: the app uses `FOREGROUND_SERVICE` with `phoneCall` type (API 34+) while a call session is active; a persistent lightweight notification shows detector status; battery-optimisation exemption is requested with an in-app rationale screen | FGS: [CONFIRMED]; OEM kill behaviour: [VALIDATION REQUIRED] | P0 |
| CDD-8 | **Permissions**: `READ_PHONE_STATE` (P0), `ROLE_CALL_SCREENING` (P0), `CALL_PHONE`/companion roles as platform requires for the role grant, `READ_CALL_LOG` (P1, conditional feature), `READ_CONTACTS` (P1, **optional** — directory resolution is backend-first, §22), `POST_NOTIFICATIONS` (P0, API 33+). All dangerous permissions requested contextually with rationale | [CONFIRMED] | P0 |
| CDD-9 | Contacts lookup is disabled by default; when the user enables it, names are matched locally by normalized number and only the *matched name + whether the number is in contacts* is sent, or (preferred) only the number is sent and the backend resolves against the org directory. Full address-book upload is prohibited (§22) | [CONFIRMED design] | P0 |
| CDD-10 | **Private/withheld numbers**: screening may deliver calls with no number; the app records `number: null, withheld: true` and still shows a laptop notification ("Withheld number") | [VALIDATION REQUIRED — varies by carrier/device] | P1 |
| CDD-11 | **Local database (Room)**: tables `call_events`, `outbox`, `pending_status_updates`, `app_config`, `contact_cache` (optional). Event writes are transactional with outbox inserts | [CONFIRMED] | P0 |
| CDD-12 | **WorkManager**: (a) expedited upload job per event (network constraint), (b) periodic reconciliation (≤ 15 min) for status backfill/config sync, (c) call-log observer-triggered one-shot job (P1). All network work is idempotent with client-generated UUID keys | [CONFIRMED] | P0 |
| CDD-13 | The app establishes a **SignalR connection only in foreground or briefly around call sessions**; it does **not** maintain a permanent background socket (unreliable, §27 R-7). Upload path is HTTP, not socket-dependent | [CONFIRMED design] | P0 |
| CDD-14 | **Pairing** via QR code containing server URL, org ID and single-use pairing code (§14). Tokens stored in `EncryptedSharedPreferences` backed by Android Keystore; refresh token rotation on every refresh; biometric/device-credential gate optional | [CONFIRMED] | P0 |
| CDD-15 | **Self-service UI**: pairing, detector status (role granted/fallback active/permission missing), battery-optimisation state, connectivity, sync status, own working-hours profile, call history (read-only from server), auto-reply settings (P1) | [CONFIRMED] | P0 |
| CDD-16 | On **role/permission revocation**, the app degrades gracefully: shows status banner, keeps telephony fallback if `READ_PHONE_STATE` remains, and logs a device-health event | [CONFIRMED] | P0 |
| CDD-17 | The app handles **multi-SIM**: detectors run per `SubscriptionInfo`; events carry `subscriptionId`→SIM label (e.g., "SIM 2 — Personal") | [CONFIRMED]; concurrent-call edge cases: [VALIDATION REQUIRED] | P0 |
| CDD-18 | **Clock discipline**: event timestamps use `System.currentTimeMillis()` with server-time offset applied from `/api/v1/system/time` sync (≤ 2 s skew required for duration accuracy) | [CONFIRMED] | P1 |
| CDD-19 | **App uninstalled / phone reset**: devices show "stale" after 72 h without heartbeat; IT can revoke; missed-call backfill is impossible without the app (documented limitation) | [CONFIRMED] | P1 |
| CDD-20 | **Distribution**: MDM (Intune) managed install is the primary channel; APK sideload supported; Play Store route requires policy declarations for restricted permissions (§24, §27 R-1) | [CONFIRMED strategy] | P0 |

**AC-CDD-1**: Given ROLE_CALL_SCREENING granted, when a call arrives on the default SIM, then `onScreenCall` fires before answer and the app responds ALLOW within the platform budget and inserts a `call_events` row ≤ 2 s.
**AC-CDD-3**: Given `READ_PHONE_STATE` and the role revoked, when a call arrives, then the state detector alone records ringing and (within 120 s) the outcome.
**AC-CDD-4**: Given screening + telephony both fire for the same ring, then exactly one call event exists locally and server-side (idempotency key reused).
**AC-CDD-5**: Given call-log access granted, when a RINGING→IDLE session ends, then within 60 s the event status is refined to `missed` or `rejected` matching the CallLog row; without call-log access the status remains `not_answered`.
**AC-CDD-7**: Verified per device matrix (§23) that detection survives 8 h of Doze with the app in background and screen locked.
**AC-CDD-11**: Airplane-mode drill: 5 calls detected offline → 5 events in outbox; re-enable network → 5 events, 0 duplicates, 0 losses uploaded ≤ 2 min.
**AC-CDD-14**: Pairing code reuse or expiry → clear failure; used code cannot pair a second device.
**AC-CDD-17**: Dual-SIM simultaneous rings produce two independent, correctly-labelled events.

---

## 9. React Web Application Requirements

**Stack:** React 19 + TypeScript 5.x, Vite, TanStack Query, `@microsoft/signalr` client, ESLint + type-safe API clients generated from OpenAPI.

| ID | Requirement | Priority |
|---|---|---|
| WEB-1 | Employee sign-in (email + password SSO-ready), session restore, silent refresh (§13) | P0 |
| WEB-2 | **Live call notifications**: SignalR connects with access token (`accessTokenFactory`); toast + native **Notification API** pop-up with caller name/number, SIM label, time; distinct sound; notification click focuses dashboard call detail | P0 |
| WEB-3 | **Live status updates**: notification updates in place: "Ringing…" → "Answered (12:35)" → "Ended · 4m 12s"; updates also apply to the trail view | P0 |
| WEB-4 | **Call trail / history**: filterable list (today, date range, number, status, missed only), detail view with full lifecycle timeline; CSV export (P1) | P0 |
| WEB-5 | **Device management**: pair new phone (QR), list devices (last seen, app version), rename, revoke | P0 |
| WEB-6 | **Working-hours profile**: own schedule, timezone, temporary status (Available/DND/Out), override list | P0 |
| WEB-7 | **Admin console** (role-gated routes): users CRUD + lifecycle, org defaults, holidays, directory import (CSV/API), settings & feature flags, audit log | P0 |
| WEB-8 | **Multi-tab correctness**: only one tab owns the SignalR connection + native notifications (`BroadcastChannel`/`SharedWorker`); toasts appear even when the tab is unfocused (title flashes + favicon badge) | P0 |
| WEB-9 | **Missed-notification replay**: on reconnect, client fetches `GET /notifications/replay?since=` and reconciles (§17); missed items older than 24 h surfaced via email digest if enabled (FR-10) | P0 |
| WEB-10 | **Offline/error states**: connection banner (live/reconnecting/offline), retry affordance, never silently swallowed errors (§21) | P0 |
| WEB-11 | **Privacy mode** (org-controlled): option to blur/mask caller names on idle screens and to disable previews on lock screens of office machines | P1 |
| WEB-12 | Auto-reply templates (P1) with budget indicator when FR-09 is enabled | P1 |
| WEB-13 | Accessibility WCAG 2.1 AA; keyboard-operable toasts; screen-reader announcements via `aria-live` | P1 |

**AC-WEB-2**: Notification appears within 3 s of hub delivery (p95); works with tab focused, unfocused, and browser running with app tab closed (native notification).
**AC-WEB-3**: Status transitions render ≤ 1 s of hub update receipt; final state includes duration when available.
**AC-WEB-8**: Two tabs open → exactly one SignalR connection; notifications not duplicated; closing owning tab transfers ownership within 5 s.
**AC-WEB-9**: Kill SignalR for 10 min during test → on reconnect, all missed events appear with correct statuses; none lost, none duplicated.
**AC-WEB-7**: Non-admin user receives `403` on admin routes and links are hidden; admin action is fully audited.

---

## 10. Backend Requirements

**Stack:** .NET 10 (LTS) — ASP.NET Core Web API + SignalR; EF Core 10 + Npgsql; Serilog; OpenTelemetry; OpenAPI/Swagger; FluentValidation; `Microsoft.AspNetCore.Authentication.JwtBearer`; background workers as `IHostedService`; Polly for resilience; rate limiting middleware.

Architecture: modular monolith — `Api` (REST), `Realtime` (SignalR hub), `Workers` (outbox dispatcher, cleanup, device-health, digests), `Domain` (call lifecycle, working-hours engine, directory resolver), `Infrastructure` (EF, Redis optional, email, SMS gateway). Feature flags via config. One codebase, Clean-Architecture-ish layering; no premature microservices.

| ID | Requirement | Priority |
|---|---|---|
| BE-1 | **Call event ingestion** (§15–§16): validate, normalize (E.164), de-duplicate by idempotency key, resolve caller name, evaluate working hours, create notification, persist, publish | P0 |
| BE-2 | **Transactional outbox**: call events and notifications are committed to tables first; a dispatcher publishes to SignalR; guarantees NFR-13; publishes are retried until ACKed or TTL | P0 |
| BE-3 | **SignalR hub** with per-user groups; desktop clients join `user-{id}` group; server tracks connection presence; `OnDisconnected` marks laptop offline; supports scale-out (Azure SignalR Service or Redis backplane with sticky sessions) | P0 |
| BE-4 | **Calling-name resolution order**: (1) explicit org directory entry, (2) employee's own previous-number aliases, (3) device-provided contact name (P1, only if the user enabled contact matching), else bare number privacy-formatted; resolution auditable; PII never logged at full precision (§22) | P0 |
| BE-5 | **Working-hours engine** (§18): org defaults → employee overrides → temp status → holiday calendar → emergency whitelist; evaluation < 10 ms, unit-tested including DST transitions | P0 |
| BE-6 | **Notification lifecycle**: states `pending → delivered → acknowledged → superseded` with per-destination delivery log; replay endpoint serves outbox with `since` cursor | P0 |
| BE-7 | **Device health worker**: heartbeat TTLs, stale marking, pairing-code GC, refresh-token pruning | P0 |
| BE-8 | **Retention/erasure workers**: enforce retention (default 90 days call metadata), erasure requests (§22) | P0 |
| BE-9 | **Email digest worker** (FR-10): aggregates undelivered notifications when laptop offline > threshold; template; rate-limited | P1 |
| BE-10 | **Auto-response dispatcher** (§19): template render, budget check, gateway send, delivery receipt reconciliation, opt-out keyword handling | P1 |
| BE-11 | **Idempotency & ordering**: server accepts client UUID + server-side monotonic per-device sequence; final call status is server-authoritative (conflict = LWW by server-received order, but never overrides a later `ended`/`missed` classification with an earlier `ringing`) | P0 |
| BE-12 | **Ops**: `/health/live`, `/health/ready` (DB + hub), metrics endpoint, structured logging with org/user/device correlation, error budget alerts | P0 |
| BE-13 | **Rate limiting**: per-device ingest (default 60 events/min, burst 120), per-user admin mutation, auth endpoints strict (§13); `429` with `Retry-After` | P0 |

**AC-BE-1**: Inject 1,000 events (5% duplicates, 2% out-of-order) → 1,000 unique records; duplicates dropped; out-of-order status resolution per BE-11; ingestion p95 < 150 ms.
**AC-BE-3**: Laptop opens 3 tabs → 1 logical client, N sockets tolerated; laptop closes → presence offline ≤ 5 s; hub survives backend instance restart (reconnect + replay).
**AC-BE-6**: Kill SignalR publish between commit and push → after restart, outbox dispatcher delivers; `replay?since` returns exactly the missed set.

---

## 11. Database Requirements

**Platform:** Neon PostgreSQL (serverless), EF Core 10 (Npgsql driver) — code-first migrations.

| ID | Requirement | Priority |
|---|---|---|
| DB-1 | Neon **pooling endpoint** (PgBouncer-compatible) for all app connections; `EnableRetryOnFailure` execution strategy; no idle long connections (respects Neon autosuspend); command timeout 30 s | P0 |
| DB-2 | Core schema (single DB, org-scoped rows): `organisations`, `users`, `user_roles`, `devices`, `pairing_codes`, `refresh_tokens` (hashed), `call_events`, `call_status_updates`, `notifications`, `delivery_log`, `directory_entries`, `working_hours`, `work_overrides`, `holidays`, `availability_status`, `auto_response_templates`, `sms_budget`, `audit_log`, `feature_flags`, `mobile_config` | P0 |
| DB-3 | Key columns & constraints (summary): `call_events`: `id uuid PK`, `organisation_id`, `user_id`, `device_id`, `client_uuid` unique per device, `number_e164 citext`, `display_name`, `name_source enum`, `subscription_label`, `direction`, `detected_at timestamptz`, `answered_at`, `ended_at`, `duration_sec`, `status enum(ringing, answered, not_answered, missed, rejected, ended, cancelled, withheld)`, `privacy_flags jsonb`; `notifications`: outbox with `publish_state`, `attempts`, `next_attempt_at` | P0 |
| DB-4 | Indexes: call events `(user_id, detected_at desc)`, `(number_e164, detected_at desc)`, partial index on `status in (missed, not_answered)`; outbox `(publish_state, next_attempt_at)`; FK cascade only user→devices (events retained with tombstoned device) | P0 |
| DB-5 | **Migrations**: EF forward-only, no destructive auto-migrations in prod pipeline; `Neon branching` used for staging/preview environments | P0 |
| DB-6 | **Retention**: call metadata 90 days default (org-configurable 30–365); notifications 30 days; audit 1 year; erasure job satisfies right-to-erasure while preserving aggregate stats | P0 |
| DB-7 | **Backup/DR**: rely on Neon PITR; quarterly restore drill documented | P0 |
| DB-8 | **Data protection**: PII columns (`number_e164`, `display_name`) encrypted at rest by storage layer (Neon default) + application-level defense-in-depth option (deterministic keyed encryption for number equality index + non-reversible hash index for lookups) — see §22 | P1 |
| DB-9 | Neon-specific constraints: no cross-database links; connection string vault-managed; branch names `main`(prod), `staging`, `dev-*`; autosuspend-safe (no server-held cursors) | P0 |

**AC-DB-4**: Query "user's last 30 days calls" uses index (verify with `EXPLAIN`); p95 < 50 ms at 10M rows.
**AC-DB-9**: Serverless suspend/resume: first request after idle completes with ≤ 1 retry and p95 ≤ 2 s overhead documented.

---

## 12. API Requirements

**Style:** REST, JSON, `/api/v1`, OpenAPI 3.1 spec generated (`Swashbuckle`), errors RFC 9457 ProblemDetails, correlation id `X-Correlation-Id`, optimistic ETags on mutable resources, pagination cursor-based.

| ID | Requirement | Priority |
|---|---|---|
| API-1 | Auth endpoints | P0 |
| API-2 | Device/pairing endpoints | P0 |
| API-3 | Call endpoints (mobile + web) | P0 |
| API-4 | Notification endpoints | P0 |
| API-5 | Working hours endpoints | P0 |
| API-6 | Directory endpoints | P0 |
| API-7 | Admin endpoints | P0 |
| API-8 | System endpoints | P0 |
| API-9 | SignalR hub contract | P0 |
| API-10 | Machine clients (mobile) must never receive human-only payloads; web must never receive device secrets | P0 |

Representative surface:

| Method & Path | Purpose | Auth | Notes |
|---|---|---|---|
| `POST /api/v1/auth/token` | employee login → JWT + refresh cookie | anon (rate-limited) | §13 |
| `POST /api/v1/auth/refresh` | rotate refresh, new access token | refresh cookie | reuse detection 401 + audit |
| `POST /api/v1/auth/revoke` | logout all sessions | user | |
| `POST /api/v1/auth/device/pair` | exchange pairing code | device (code + attested info) | returns device-scoped tokens |
| `POST /api/v1/auth/device/refresh` | device token rotation | device | |
| `GET/POST/DELETE /api/v1/devices` | list / rename / revoke own devices | user | admin variants under /admin |
| `POST /api/v1/devices/{id}/heartbeat` | app health ping | device | daily |
| `POST /api/v1/calls/events` | create call event (ring start) | device | idempotency: `Idempotency-Key` header |
| `PATCH /api/v1/calls/{callId}/status` | update outcome (answered/ended/…) | device | monotonic guard BE-11 |
| `POST /api/v1/calls/backfill` | call-log backfill batch (P1) | device | ≤ 100 items |
| `GET /api/v1/calls` `GET /api/v1/calls/{id}` | trail/history | user | self only |
| `GET /api/v1/notifications/replay?since=` | missed-notification recovery | user | outbox cursor |
| `PUT /api/v1/me/working-hours` | own schedule | user | |
| `PUT /api/v1/me/availability` | temp status | user | |
| `GET/POST/PUT/DELETE /api/v1/directory` | directory entries | admin | CSV import `POST /directory/import` |
| `GET/PUT /api/v1/admin/settings` | org defaults/flags | admin | |
| `GET /api/v1/admin/audit` | audit trail | admin | filterable |
| `GET /api/v1/system/time`, `/health/*`, `/api/v1/mobile/config` | infra/config | anon/device/public | mobile config versioned |

**SignalR hub `hubs/calls`**

| Kind | Name | Payload (abridged) |
|---|---|---|
| Client→Server | `RegisterDesktopClient` | `{deviceId? , capabilities}` → joins `user-{id}` group, marks desktop presence |
| Client→Server | `AcknowledgeNotification` | `{notificationId}` |
| Client→Server | `SetAvailability` | `{available}` (laptop lock/unlock hook, P2) |
| Server→Client | `ReceiveCallEvent` | `{callId, numberMasked, displayName, nameSource, subscriptionLabel, detectedAt, status, privacy?}` |
| Server→Client | `ReceiveCallStatusUpdate` | `{callId, status, answeredAt?, endedAt?, durationSec?}` |
| Server→Client | `PresenceBroadcast` | `{deviceId, state}` (device health, web visibility) |

Transport: WebSockets only (mobile client limitation) with SSE fallback **disallowed** on mobile; hub auth = JWT via `access_token` query (short-lived, dedicated realtime scope claim) to avoid long-lived credentials in URLs; token TTL 10 min auto-renewed by client factory.

**AC-API-1**: OpenAPI build gate fails on undocumented endpoint; contract tests validate the table above.
**AC-API-3**: `POST /calls/events` replayed 3× with same `Idempotency-Key` → single event, identical response body, audit shows 1 ingest + 2 idempotent rejections (dedup log, not 409 noise).
**AC-API-9**: Unauthorized hub invoke is rejected before group join; access-token-only group membership; connection without valid realtime-scope token closes with 401.

---

## 13. Authentication and Authorization

Two distinct identities (critical design point):

1. **Employee identity** — human, laptop/browser + employee mobile app settings screens.
2. **Device identity** — the paired phone executing detectors; least-privilege scope: *post call events, status updates, heartbeat, fetch own device config*.

| ID | Requirement | Priority |
|---|---|---|
| AUTH-1 | **JWT access tokens**: RS256/ES256 (asymmetric, keys in Key Vault; JWKS endpoint), TTL 10 min (realtime scope) / 15 min (API scope); claims: `sub` (user id), `org`, `roles`, `did` (device id when device-scoped), `scope` (`api` / `realtime` / `device`), `jti` | P0 |
| AUTH-2 | **Refresh tokens**: opaque, server-side hashed (SHA-256) with `expires`, `device_id`, `rotated_from`, `revoked_at`; **rotation on every use**; reuse of a rotated token ⇒ revoke entire device token family + audit + notify user (token-theft heuristic) | P0 |
| AUTH-3 | **Employee login**: email + password (Argon2id hashing), lockout after 5 failures/15 min (audit), MFA TOTP (P1), SSO SAML/OIDC adapter (P2). Refresh delivered as `HttpOnly; Secure; SameSite=Strict` cookie (web) or secure storage (mobile settings flow) | P0 |
| AUTH-4 | **Device pairing** credentials (§14): one-time code → device-scoped refresh (30-day sliding, org-capped) with `did` claim; device access tokens carry only `device` scope; device cannot read other users' data, cannot query directory lists (only its resolution results within call events), cannot manage devices | P0 |
| AUTH-5 | **Authorization model**: policy-based (`Employee`, `ItAdmin`, `SuperAdmin`) + resource checks (`UserId == subject` for self endpoints; org-scope enforcement via global query filters in EF); ABAC not required v1 | P0 |
| AUTH-6 | **Clock skew** ≤ 60 s tolerated on validation; `nbf`/`exp` enforced; token invalidation list per-org revocation epoch (password change / device revoke bumps `org` claim epoch) | P0 |
| AUTH-7 | All auth events (login, failure, pair, refresh, revoke, reuse-detect) → `audit_log` | P0 |
| AUTH-8 | Secrets, keys: Azure Key Vault (or equivalent) references in config; no secrets in repo/bundles; automated secret scanning in CI | P0 |

**AC-AUTH-2**: Replay a rotated refresh token → `401`, *all* tokens for that device revoked, audit entry, device shows "re-pair required".
**AC-AUTH-4**: Device-scoped token used against `GET /api/v1/calls` (another user's data) → `403`; device token missing from directory read → `403`.
**AC-AUTH-6**: Rotating employee password invalidates outstanding access tokens ≤ 60 s (epoch bump verified).

---

## 14. Device Registration and Pairing

| ID | Requirement | Priority |
|---|---|---|
| PAIR-1 | Desktop flow: `Devices → Pair phone` generates a single-use pairing code: 8-char crypto-random, TTL 10 min, bound to employee + org; rendered as QR (payload: `{serverUrl, orgId, code}` signed JWS to prevent tampering) | P0 |
| PAIR-2 | Mobile flow: scan QR (in-app scanner; manual fallback) → confirm device name → `POST /auth/device/pair` → server validates TTL/use-count/employee match → registers device (`model, os, appVersion, manufacturer`) → issues device credentials | P0 |
| PAIR-3 | `devices` one *primary detector device per employee* by default (org policy may allow 2, e.g., dual phones); secondary devices are detector-quiet (configurable) to prevent duplicate notifications | P0 |
| PAIR-4 | Device limits & controls: org max devices/user (default 1 primary + 1 spare), admin force-revoke, employee self-revoke; revocation deletes refresh family, bumps epoch, closes SignalR device connections | P0 |
| PAIR-5 | **Pairing states**: `pending_code → paired → active → stale(72h) → revoked`; heartbeat transitions active↔stale; stale devices flagged in web UI | P0 |
| PAIR-6 | Re-pairing same phone updates record (by hardware-attested install id) instead of duplicating | P0 |
| PAIR-7 | Pairing audit trail: who generated, when consumed, device fingerprint, IP | P0 |
| PAIR-8 | Lost/replaced phone runbook: employee requests re-pair (admin approval when org policy `adminApprovalRequired=true` — default ON) | P0 |

**AC-PAIR-1**: QR accepted only within TTL; expired/used QR yields explicit error states (`code_expired`, `code_used`).
**AC-PAIR-3**: Second phone paired as spare with `detectorEnabled=false` → its call events are accepted but marked `ignore-for-notification` under primary-active policy (still stored).
**AC-PAIR-8**: Revoked device sending events → `401` + audit; web device list shows `revoked` instantly (SignalR `PresenceBroadcast`).

---

## 15. Call Detection Workflow

**Two-tier detection (the core design decision):**

- **Tier 1 — Telecom screening (API 29+, recommended):** `CallScreeningService.onScreenCall` fires *at ring start with caller details*. The service responds `ALLOW` immediately (never blocks/disallows for v1) and emits: number (may be null), name (may be null), verification status, subscription, `detectedAt`.
- **Tier 2 — Telephony state (baseline, guaranteed):** `READ_PHONE_STATE` state callbacks mark `RINGING`. Works even if the screening role is unavailable; provides state transitions for §16.

Fusion into one **call session** (per device, per SIM):

```
RINGING(begin) ──► event created (status=ringing, idempotencyKey=uuid)
      │
      ├─► OFFHOOK ──► status=answered, answeredAt
      │       └─► IDLE ──► status=ended, endedAt, durationSec (server recomputes)
      └─► IDLE (never OFFHOOK) ──► status=not_answered  ──► [READ_CALL_LOG]  ──► missed | rejected
                                                     └─► [no call log] stays not_answered
```

Pipeline (both tiers feed the same path):

1. Mobile inserts to Room (`status=ringing`, outbox entry, UUID key) — transactional.
2. Expedited `POST /calls/events` (retry: exponential backoff 5s→32s, max 6, jitter, network constraint).
3. Backend: validate → normalize E.164 (org default region for local formats) → dedupe by `client_uuid` → resolve name (BE-4) → working-hours eval (§18) → create `notifications` row (outbox) → commit → publish.
4. Dispatcher pushes `ReceiveCallEvent` to `user-{id}` group → laptop toast/notification → `AcknowledgeNotification`.
5. Status updates flow through the same pipeline as `PATCH` → `ReceiveCallStatusUpdate` (supersedes earlier states per BE-11 monotonic rules).
6. Offline path: events queue; ordering guaranteed by per-device monotonic sequence; server replays in order on upload.

Explicit **non-goals recorded here per analysis direction**: the screening event carries *no* outcome; no component may assume otherwise; outcome always comes from state transitions (Tier 2) or call-log reconciliation.

**AC-15-1**: Ring → laptop notification (phone online, laptop connected): p95 ≤ 3 s over 100 runs.
**AC-15-2**: Tier-1 disabled → Tier-2-only end-to-end still meets p95 ≤ 4 s.
**AC-15-3**: Screening + telephony race (both fire) → 1 event, key stable across app restarts (dedupe window test).
**AC-15-4**: Airplane-mode ring drill (§8 AC-CDD-11) → eventual consistency, ordered upload, zero loss/dupes.

---

## 16. Call Status Identification

Mandated by the analysis constraints:

| Status | Derivation | API | Confidence |
|---|---|---|---|
| `ringing` | screening event or RINGING state | [CONFIRMED] | Deterministic |
| `answered` | RINGING→OFFHOOK, `answeredAt=transition time` | [CONFIRMED] | Deterministic* |
| `ended` (duration) | OFFHOOK→IDLE; `durationSec = endedAt - answeredAt` recomputed server-side from server-normalized timestamps (±2 s accuracy) | [CONFIRMED] | Deterministic* * |
| `not_answered` | RINGING→IDLE without OFFHOOK | [CONFIRMED] | Deterministic |
| `missed` | `not_answered` + CallLog `TYPE=MISSED` | [CONFIRMED w/ READ_CALL_LOG — permission-restricted [VALIDATION REQUIRED] on Play builds] | High (log-based) |
| `rejected` | `not_answered` + CallLog `TYPE=REJECTED` | same | High (log-based) |
| `withheld` | screening event with null number | [VALIDATION REQUIRED — carrier/device variance] | — |
| `cancelled`* caller gave up while device offline | Cannot be detected as distinct from `missed` unless call log present | see above | — |
| `voicemail` | **Not feasible** — no public API to confirm carrier voicemail; optional heuristic (MISSED + duration 0 + carrier voicemail number pattern) is unreliable and explicitly out of v1 | [NOT FEASIBLE reliably] | — |

\* Edge cases needing validation: concurrent/second incoming call during an active call (screening generally not invoked; telephony states ambiguous), call waiting pickup, conference merge. Mitigation: only the *first* active call session per SIM is tracked precisely; overlapping states are recorded as `ambiguous: true` in `privacy_flags` and surfaced honestly (never mislabeled).

\** Duration from state transitions is approximate (±2 s); the call-log row (when permitted) is authoritative and used to correct the record on backfill.

**Status update rules** (server-enforced monotonicity): `ringing → {answered | not_answered}`; `{answered} → ended`; `{not_answered} → {missed|rejected|cancelled}` (only allowed additions, never downgrades); late backfill corrections append a correction event, never overwrite silently (audit preserved).

**AC-16-1**: Test harness scenarios (10 cases: answered, missed, rejected after 1 ring, rejected after 5 rings, caller-cancel, withheld, dual-SIM, call-waiting, log-disabled, log-enabled) produce exactly the statuses above on the device matrix; no scenario yields a wrong `answered` vs `not_answered`.
**AC-16-2**: With call-log permission: within 60 s of a missed call the status refines from `not_answered` to `missed`; laptop notification updates to reflect it.
**AC-16-3**: Without call-log permission: records remain `not_answered`; UI explains "missed/rejected detail unavailable (permission)".
**AC-16-4**: A late backfill correction never resurrects an `ended` record into `missed` (monotonic guard test).

---

## 17. Real-Time Notification Workflow

1. **Connect**: laptop client authenticates → `RegisterDesktopClient` → hub joins `user-{id}`, marks desktop presence (multiple browsers tolerated via client-id).
2. **Qualification**: on call event commit, backend evaluates: working hours/availability (§18), org feature flags, per-employee mute windows, emergency whitelist override (§18). Result: `notify_now` / `notify_quiet` (logged-only, P1 digest) / `ignore`.
3. **Delivery**: outbox dispatcher → hub `ReceiveCallEvent` → client renders: in-app toast + native Notification API (works when tab unfocused/closed-within-browser) + optional sound + title/favicon badge.
4. **Live update**: status events stream to the same `callId` → toast/badge update in place ("Answered", "Missed", "Ended · 4m 12s").
5. **ACK**: browser posts `AcknowledgeNotification` (delivery log records acknowledged_at; un-ACKed after 5 min visible in trail state — used for ops metrics).
6. **Recovery**: disconnect (network, laptop sleep): on reconnect hub re-handshake → client calls `/notifications/replay?since=` → backend replays committed-but-undelivered (outbox) events with correct *current* statuses; duplicates suppressed client-side by `notificationId`.
7. **Laptop-offline escalation** (FR-10): presence offline > `digestAfterMinutes` (default 30) during working hours → email digest worker sends summary of missed notifications (P1).
8. **Ordering & dedupe**: outbox `next_attempt_at` ordered by per-user sequence; client enforces `callId` uniqueness; stale toast updates dropped if superseded.

Scalability: single-instance pilot (Redis-free), scale-out path = Redis backplane or Azure SignalR Service + sticky sessions; documented in deployment (§24).

**AC-17-3**: 3 sequential calls → 3 toasts with correctly sequenced updates; ACKs recorded.
**AC-17-6**: SignalR drop mid-delivery → after 30 s outage, replay delivers missed set, statuses current, no dup toasts.
**AC-17-7**: Laptop offline 45 min with 1 missed call during working hours → 1 digest email (if FR-10 enabled), notification state `delivered_by_email`.
**AC-17-8**: Notification delivered only once per notificationId even with hub re-connect storms (chaos test: 20 reconnects/min for 5 min).

---

## 18. Working Hours Management

Model (evaluated for every notification candidate):

1. **Org defaults**: weekly template (default Mon–Fri 09:00–18:00, org timezone), holiday calendar (importable), lunch windows optional.
2. **Employee overrides**: personal weekly schedule, personal timezone (roaming/remote), override dates (shift/OOO), personal timezone wins for *their device events*; laptop display times use employee timezone.
3. **Availability status**: `Available | DoNotDisturb | Out | OnLeave` with auto-expiry; DND/OnLeave suppress toast but still log events (configurable: DND may allow *emergency whitelist only*).
4. **Emergency whitelist**: org-level list of numbers (board, family-emergency pattern, on-call bridge) that bypass hours/status with a distinct "URGENT" notification style; changes admin-only + audited.
5. **Pause/resume**: employee can pause their own laptop notifications for N hours (self-service).
6. **DST correctness**: engine is timezone-database driven (IANA via .NET); unit tests cover DST spring-forward/gap and fall-back/overlap scenarios.
7. Outside hours: events still recorded (FR-01 pipeline intact) but suppressed from toast; visible in trail ("Recorded outside working hours").

**AC-18-1**: Call at 19:05 outside hours → no toast; trail shows the call; at 19:05 from whitelist number → URGENT toast regardless.
**AC-18-2**: DND 10:00–10:30 overlapping 10:15 call → no toast, event status logged `quiet_log_only`.
**AC-18-3**: DST: schedule 09:00 America/New_York across March time change → engine emits correct evaluations (table-driven tests prove both gap/overlap).
**AC-18-5**: Pause 2 h → toasts suppressed ≤ 2 h, auto-resumed, audit recorded.

---

## 19. Automatic Response Requirements

Framing from analysis: on-device SMS auto-send is **not unrestricted and not free** — it requires `SEND_SMS` (a *restricted* permission on Play Store: distribution is effectively limited to default SMS-handler apps), incurs carrier charges, is subject to sender-side DLT/telemarketing registration rules (India) and consent law, and has abuse potential. Therefore:

| Path | Description | Verdict |
|---|---|---|
| A. On-device `SmsManager` auto-send | App sends SMS on missed call without user tap | **Rejected for v1** — Play distribution barrier + uncontrolled cost; revisit only for MDM-only (non-Play) builds on explicit org opt-in |
| B. Backend **SMS gateway** (Twilio/Vonage/Gupshup etc.) | Missed call event → server renders employee-chosen template → gateway SMS from **org number** → recipient sees org ID, not personal number | **Recommended (P1)** — consent-gated, budgeted, logged, no device permission |
| C. `respondViaText` (InCallService/default dialer) | Not usable without default-dialer role | **Rejected** (CDD-6) |
| D. No automatic response | v1 default | **Enabled** |

**Requirements (for Path B / FR-09):**

| ID | Requirement | Priority |
|---|---|---|
| AR-1 | Opt-in chain required: employee enables + org admin enables feature flag + DPA/compliance sign-off recorded; consent receipt stored | P1 |
| AR-2 | Templates: per-employee (up to 3), org-approved variable set (`{caller_name?}`, `{employee_name}`, `{callback_hint}`); org can pin templates; max length per gateway rules | P1 |
| AR-3 | **Budget & anti-abuse**: org daily SMS cap + per-employee daily cap (default 10) + cooldown per caller+employee pair (default 30 min) + global stop-switch; `sms_budget` ledger table with atomic decrement (row-level lock) | P1 |
| AR-4 | Trigger: only `missed`/`not_answered` calls **within working hours**, only once per call id; dedupe by (caller, employee, cooldown); explicit exclusion for emergency whitelist (caller gets human, not bot) | P1 |
| AR-5 | Sender identity: org-owned gateway number/SenderID; employee personal number **never** disclosed; replies to gateway do not reach the employee (documented limitation) | P1 |
| AR-6 | Delivery tracking: gateway status webhooks → `sms_budget` + call event annotation; failures retried ≤ 2× then logged | P1 |
| AR-7 | Opt-out: caller replies STOP (gateway handles) → suppress future templates for that caller-employee pair; audit; employee notified | P1 |
| AR-8 | Cost transparency: monthly SMS spend visible in admin console; alert at 80% budget | P1 |

**AC-AR-3**: Simulated burst 15 calls in 5 min from same caller → exactly 1 SMS in first window; remaining suppressed by cooldown; ledger shows 1 debit.
**AC-AR-6**: Gateway `delivered` webhook flips state; `failed(number_invalid)` logs without retry.
**AC-AR-4**: Emergency whitelist call missed → no SMS (explicitly asserted).

---

## 20. Offline Synchronization

**Mobile (primary concern):**

| ID | Requirement | Priority |
|---|---|---|
| OFF-1 | Every detector action writes to Room first (event + outbox atomically); network is never on the critical path of capture | P0 |
| OFF-2 | Outbox upload: expedited WorkManager per event; batch endpoint accepts ≤ 200; ordering by per-device monotonic sequence; exponential backoff + jitter; constraints: network-connected; retries survive app/process death and device reboot | P0 |
| OFF-3 | Idempotency: client UUID (`call_id` generated at capture); server dedupes by `(device_id, client_uuid)` unique index; replays return the original response | P0 |
| OFF-4 | Status backfill: reconcile pending status transitions and call-log-derived classifications after reconnect; late corrections appended per §16 rules | P0 |
| OFF-5 | Clock skew handling: server assigns `received_at`; `detected_at` trusted within ±10 min then clamped with flag; server recomputes duration from server-normalized times when both transitions present in one batch | P0 |
| OFF-6 | Config sync (`/mobile/config`): detector flags, working-hours snapshot, emergency whitelist hash, template versions — pulled on app start + daily + on push flag `configVersion` bump; phone acts on its cached copy when offline | P0 |
| OFF-7 | Conflict policy: call events immutable; status updates additive; server authoritative; client never overwrites server state except by correction append | P0 |
| OFF-8 | Storage bounds: outbox capped (default 5,000 events); oldest dropped only after `received`-confirmed; local purge on sync ACK; logs rotated | P1 |

**Laptop/server (secondary):** browser cache-busting `since` cursor; server outbox TTL 24 h; digest email covers beyond-TTL gaps (FR-10).

**AC-OFF-1**: Capture with airplane mode on → capture latency unchanged (≤ 2 s local), zero network calls.
**AC-OFF-2**: 50 queued events → uploaded in ≤ 2 batches, ordered, ≤ 2 min after reconnect (test at throttled 128 kbps).
**AC-OFF-5**: Device clock 5 min fast → server clamps and flags; duration computed from server-normalized pair; drift report in device health.
**AC-OFF-7**: Duplicate + out-of-order replay of full batch → dataset identical (checksum) to single clean upload.

---

## 21. Error Handling

| ID | Requirement | Priority |
|---|---|---|
| ERR-1 | **Mobile**: detector exceptions isolated (crash of detector ≠ crash of app); watchdog re-binds service after reboot (`BOOT_COMPLETED`); failed uploads re-enqueued; permission loss surfaces in-app status card and device-health event; no silent failure — every degradations visible in app UI | P0 |
| ERR-2 | **Backend**: RFC 9457 ProblemDetails with stable `type` URIs (`/errors/validation`, `/errors/idempotency-conflict`, `/errors/rate-limited`…); correlation id echo; Serilog sinks; Polly retry on transient Npgsql/publish faults; circuit breaker on SMS gateway and email provider | P0 |
| ERR-3 | **Rate limit/abuse**: `429` + `Retry-After`; ingest throttle per device (BE-13); abusive duplicate storm → device flagged, alert | P0 |
| ERR-4 | **Web**: global error boundary; toast taxonomy (recoverable/fatal); SignalR auto-reconnect with capped backoff (0s,2s,10s,30s loop) + status banner; failed replay → "Retry" affordance; no data-loss states | P0 |
| ERR-5 | **Poison-handling**: malformed events quarantined (`dead_letter` table) with alert; never break the pipeline for one bad event | P0 |
| ERR-6 | **Data integrity alerts**: ingest error rate > 1% for 5 min, hub delivery failure > 5%, Neon connection failures → on-call alert (§24 monitoring) | P0 |
| ERR-7 | **User-facing honesty**: UI never invents statuses; unresolved states render explicitly ("Outcome pending (device offline)") | P0 |

**AC-ERR-2**: Inject Npgsql transient fault → visible retry, no dropped event; sustained fault → breaker opens, health endpoint reports degraded.
**AC-ERR-5**: Send 1 malformed payload in batch of 100 → 99 accepted, 1 quarantined, alert fired, API still returns 207-style per-item result.

---

## 22. Security and Privacy

| ID | Requirement | Priority |
|---|---|---|
| SEC-1 | **Data minimisation**: only call metadata (number, name, timestamps, status). Never: audio, recordings, transcripts, SMS bodies, location, photos. Enforced by schema (no audio columns) and code review checklist | P0 |
| SEC-2 | **Consent**: onboarding consent screens (employee): purpose, data scope, retention, auto-reply (if enabled), contact matching (optional, default off); consent receipts stored with versions; withdrawal possible (degrades service, documented) | P0 |
| SEC-3 | **Contact matching default-off**; when enabled, server receives only matched name + number (CDD-9). Bulk contact export blocked client-side and (defense) server-side via ingest shape validation | P0 |
| SEC-4 | **Encryption**: TLS 1.2+ (HSTS preload), WSS only; Neon storage encryption at rest (platform) + optional app-layer field encryption for `number_e164` with deterministic keyed encryption enabling equality search + blind index (DB-8); keys in KMS, 90-day rotation | P0 |
| SEC-5 | **PII display rules**: full numbers visible only to the number's owner (employee) and audited admin access (support flow); all other surfaces masked (`+91 ••• ••• 4321`); managers see aggregates only (§5); directory entries are org data (visible to admins) | P0 |
| SEC-6 | **Audit log** (append-only): auth events, pairing, revocations, admin settings, directory edits, erasure runs, high-risk reads; exportable; tamper-evident (hash chain, P1) | P0 |
| SEC-7 | **Retention/erasure**: retention per DB-6; self-service + admin data-erasure flow honoring legal holds; erasure cascades to derived data; audit of erasure run | P0 |
| SEC-8 | **OWASP ASVS L2** target: input validation, output encoding, rate limiting, CSRF (web, cookie-based refresh), security headers (CSP, X-Frame-Options DENY, Referrer-Policy), dependency scanning (Dependabot + SCA gate), SAST gate; pen test before launch | P0 |
| SEC-9 | **API abuse controls**: ingest idempotency + rate limits; anomaly detection on impossible volumes (> 10× baseline per device); directory enumeration protection | P0 |
| SEC-10 | **Mobile hardening**: no sensitive data in logs; tokens in Keystore-backed storage; TLS certificate pinning optional (org flag), release-only, with kill-switch via config; debug build disables data path to staging by default | P1 |
| SEC-11 | **Privacy on shared screens** (org-physical-risk): WEB-11 privacy mode (blur on idle), notification body hides name when locked (`visibility: private` on Notification; content via click-through only) | P1 |
| SEC-12 | **Regulatory mapping**: DPDP Act 2023 (India) + GDPR-aligned controls matrix maintained in appendix of Security Plan (consent, purpose limitation, DSR/erasure, transfer, breach notification ≤ 72 h runbook) | P0 |

**AC-SEC-4**: Pen test scope includes: JWT forgery/replay, refresh reuse, IDOR on `callId` across users/orgs, directory enumeration, hub authorization bypass, replay storm. Zero criticals, ≤ 5 highs pre-launch.
**AC-SEC-5**: Masking verified in every surface (web list, toast body, logs, audit, CSV export, digest email) — no raw number outside the owner path (automated PII sweep on logs included).
**AC-SEC-12**: Erasure drill: request erasure → within 30 days: call events gone/anonymized, audit shows run, backups policy documented (PITR window-limited residual handled per policy).

---

## 23. Testing Requirements

| ID | Requirement | Priority |
|---|---|---|
| TST-1 | **Unit**: backend ≥ 80% line on Domain/workers (working-hours engine 100% branch incl. DST); Kotlin modules ≥ 70%; React hooks/services ≥ 70% (Vitest) | P0 |
| TST-2 | **Integration**: API contract tests (OpenAPI schema + per-endpoint harness against Neon staging branch); EF + Npgsql on Neon branch; outbox dispatcher fault-injection tests | P0 |
| TST-3 | **Android instrumented**: Espresso UI flows (pairing, settings), Robolectric for state machine; detector harness simulating ring/offhook/idle sequences and screening events | P0 |
| TST-4 | **Real-device matrix** (required, not emulator-only): Pixel (stock, API 29 & latest), Samsung OneUI flagship, Xiaomi-class MIUI/HyperOS device, one low-RAM Go-style device. Scenarios §16 AC-16-1 + 8h Doze test + OEM reboot/reinstall drills | P0 |
| TST-5 | **Realtime**: SignalR contract tests (client/server method & payload), reconnect chaos, scale-out smoke (2 instances, Azure SignalR Service or Redis) before scale milestone | P0 |
| TST-6 | **Performance/load**: k6 ingest load (50 events/s, 5k users) mixed with hub fan-out; SLO proofs NFR-1/2; soak test 24 h (leak checks — .NET GC, mobile memory, browser tab) | P0 |
| TST-7 | **E2E suites**: Playwright (web: pair, notify, trail, admin) against staging; Appium optional (P2) for mobile flows | P0 |
| TST-8 | **Security tests**: OWASP ZAP baseline in CI, auth test pack (§13 ACs), PII-log sweep automatable | P0 |
| TST-9 | **UAT**: pilot cohort 20 employees + 2 admins, scripted scenarios + 2-week shadow period, sign-off criteria: detection accuracy ≥ 98% (vs. ground truth log), zero privacy incidents | P0 |
| TST-10 | **Release gates**: green CI (build, tests, lint, SAST, SCA, coverage), no open critical vulnerabilities, contract tests green against staging DB, manual QA sign-off recorded | P0 |

**AC-TST-4**: Matrix run archived (videos + logs); any OEM where Tier 1 fails must produce a documented Tier-2 fallback result with latency numbers.

---

## 24. Deployment Requirements

| ID | Requirement | Priority |
|---|---|---|
| DEP-1 | **Environments**: dev / staging / prod. Neon branches mapped (`main`=prod, `staging`, ephemeral `dev-*` per PR preview where budgeted). Backend containerized (Linux image), IaC via Bicep/Terraform | P0 |
| DEP-2 | **Hosting**: Azure Container Apps or App Service (Linux) — 2+ instances in prod; SignalR scale-out: Azure SignalR Service (preferred) or Redis backplane with sticky sessions documented; WebSocket upgrade allowed at ingress | P0 |
| DEP-3 | **CI/CD** (GitHub Actions): PR gates (§23 TST-10) → staging auto-deploy on merge → prod deploy with environment approval; DB migrations forward-only, applied as separate step with backup/branch snapshot; rollback = previous image + migrations designed backward-compatible (expand/contract) | P0 |
| DEP-4 | **Feature flags**: auto-response, digest email, privacy mode, emergency whitelist behavior toggled without deploy; kill switches for SMS spend and ingest (freeze) | P0 |
| DEP-5 | **Monitoring/observability**: App Insights (traces, metrics) + OpenTelemetry; alert rules: latency SLO breach, ingest error rate, hub delivery failures, Neon pool exhaustion, SMS budget, auth anomaly; dashboards: detect→notify latency funnel, device health, notification funnel (§17 states) | P0 |
| DEP-6 | **Android distribution**: primary MDM (Intune/Wave) managed install + app-config (endpoint, org id, flags); sideload runbook (signed release APK, install guide); Play Store only if org chooses the policy route with declarations for restricted permissions and full prominent-disclosure copy (approval risk acknowledged §27 R-1) | P0 |
| DEP-7 | **Versioning/compat**: API v1 pinned; web client and backend compatibility window (N-1); mobile app must tolerate server config-flagged deprecations; min app version enforcement via mobile config | P0 |
| DEP-8 | **Secrets & certificates**: Key Vault references; signing keys (Android upload key kept secure, Play App Signing if Play route); TLS cert automation; JWKS rotation runbook | P0 |
| DEP-9 | **DR**: Neon PITR restore drill quarterly (TST); backend region-down runbook; RTO 4 h / RPO 15 min (within Neon PITR window) stated as objectives | P0 |
| DEP-10 | **Onboarding runbook**: employee guide (permissions, battery optimization, locker-area connectivity verification steps), admin provisioning checklist, support triage levels | P0 |

**AC-DEP-3**: Deploy drill: green main → staging in ≤ 15 min including migrations; simulated failed migration → pipeline halts before prod; rollback drill ≤ 10 min with zero data loss.
**AC-DEP-6**: MDM install on 5 test devices completes pairing via app-config without manual URL entry.

---

## 25. Android Capability Validation Matrix

Consolidated view (referenced from §8, §16):

| # | Capability | Platform mechanism | Status | Validation plan |
|---|---|---|---|---|
| V-1 | Detect ring at start w/ caller number & name | `CallScreeningService` + `ROLE_CALL_SCREENING` | **[CONFIRMED]** for API 29+; role not auto-granted on all OEMs | Device matrix; fallback CDD-3 always shipped |
| V-2 | Ring state transitions | `TelephonyManager` + `READ_PHONE_STATE` | **[CONFIRMED]** | Baseline, all devices |
| V-3 | answered vs. not answered | State machine (RINGING→OFFHOOK vs RINGING→IDLE) | **[CONFIRMED]**, edge: concurrent calls ambiguous | §16 AC-16-1 scenarios; `ambiguous` flag on overlap |
| V-4 | missed vs. rejected | `CallLog` TYPE via `READ_CALL_LOG` | **[CONFIRMED API]; permission policy-restricted** | P1 feature; MDM/enterprise builds first-class; Play builds feature-gated off |
| V-5 | precise duration | Call log authoritative; transitions approximate ±2 s | **[CONFIRMED]** with log; approximate otherwise | Backfill correction tests |
| V-6 | voicemail detection | None public | **[NOT FEASIBLE reliably]** | Out of v1 (documented) |
| V-7 | withheld/private numbers through screening | Screening may deliver no number | **[VALIDATION REQUIRED]** (carrier/device) | Pilot capture; UI handles null |
| V-8 | background survival (Doze/OEM kill) | FGS `phoneCall`, battery-optimization exemption, BOOT receiver | **[CONFIRMED mechanisms]; unreliable per-OEM in practice** | 8 h locked-screen soak per device; app-kill drill |
| V-9 | persistent SignalR in background | Not reliable in Doze; sockets die | **[CONFIRMED unreliable] — by design not used** | Upload path is HTTP; no persistence needed |
| V-10 | auto-SMS on device | `SEND_SMS`; Play-restricted; carrier cost; DLT implications | **[CONFIRMED technically; rejected for v1]** | §19 Path A rejected; Path B backend gateway instead |
| V-11 | QR pairing, Room, WorkManager sync | Standard components | **[CONFIRMED]** | Unit/instrumented tests |
| V-12 | multi-SIM simultaneous rings | `SubscriptionManager` per-SIM detectors | **[VALIDATION REQUIRED]** (interplay with V-3 edges) | Dual-SIM matrix scenarios |
| V-13 | screening invoked during concurrent calls | Telecom excludes second call screening in many cases | **[VALIDATION REQUIRED]** | Scenario in §16; `ambiguous` handling regardless |

---

## 26. Missing Requirements / Gaps Identified (BA Findings)

Raised during analysis; require owner decisions before/at build start. Owners: **PO** (product), **Org** (customer org), **Arch** (architecture).

| ID | Gap | Impact | Recommendation | Owner |
|---|---|---|---|---|
| GAP-1 | **Corporate caller directory source** undefined (no CSV format, owner, freshness, client/vendor numbers) | Name resolution quality (core value prop) | Define import schema + refresh process in Phase 0; fallback = number-only display | Org + PO |
| GAP-2 | **Employee consent & works-council policy** for monitoring call metadata on personal devices | Legal blocker if absent | Compliance sign-off + consent flow (SEC-2) before pilot | Org |
| GAP-3 | **Multi-device policy** (1 primary vs. 2 phones) | Duplicate notifications | Default 1 primary; spare device configured detector-quiet (PAIR-3) | PO |
| GAP-4 | **Notification actions** scope (view-only vs. ack/snooze/"remind me after hours") | Ambiguity in UX | v1 view-only + ack; actions P2 | PO |
| GAP-5 | **Laptop-off expectations** (sleep? hibernate? locked with browser open?) | Missed notifications perceived as bug | Define digest email fallback policy (FR-10) + educate users; capture presence metrics in pilot | PO + Org |
| GAP-6 | **Emergency whitelist governance** (who decides entries, change control) | Abuse/harassment risk | Admin-only + audit + period review (§18) | Org |
| GAP-7 | **International/cross-region numbers** (org default region, travel scenario) | Wrong E.164 normalization | Org region setting + per-device roaming timezone handling (§18) | Arch |
| GAP-8 | **Data retention business rule** undefined (90-day default is an assumption) | Compliance/perception | Confirm with legal (30–365 range) | Org |
| GAP-9 | **Manager visibility expectations** (§5 keeps it aggregate-only) — confirm no call-metadata appetite | Scope creep risk | Freeze per §5; revisit P2 with opt-in aggregation only | PO + Org |
| GAP-10 | **Locker-area network assessment** (Wi-Fi/cell coverage, Wi-Fi captive portals, enterprise WPA) | Entire feature fails in dead zones | Site survey checklist in onboarding runbook (DEP-10) | Org |
| GAP-11 | **SMS budget ownership** if FR-09 enabled (who pays, limits, provider account) | Cost overrun | Pre-approve budget + caps (AR-3) | PO + Org |
| GAP-12 | **Play vs MDM distribution decision** affects CDD-5/CDD-6 feature gates (call-log, battery exemption UX) | Feature matrix fork | Decide by Phase 0 (§24 DEP-6); MDM recommended | PO + IT |
| GAP-13 | **Shared/laptop privacy policy** (hot-desk: is the employee's browser profile private?) | PII exposure to shoulder-surfers | WEB-11 privacy mode default org decision | Org |
| GAP-14 | **Offboarding SLA** (leave → revoke devices, purge trail?) | Data hygiene | Auto-suspend + retention policy on `offboarded` status | PO |
| GAP-15 | **Success metrics definition** (OBJ-1..7 not yet baselined) | Can't prove value | Instrument funnel (§24) and define pilot KPI dashboard before UAT | PO + Arch |
| GAP-16 | **Repo name mismatch** (CallSync vs CallBridge) | Confusion | Align naming before scaffold | PO |
| GAP-17 | **Timezone source of truth for "working hours" of a roaming employee** | Wrong gating default | Employee timezone wins on their device events (§18.2) — confirm acceptable | PO |

---

## 27. Technical Risks and Mitigations

| ID | Risk | Severity | Likelihood | Mitigation |
|---|---|---|---|---|
| R-1 | **Play Store rejection** for restricted permissions (`READ_CALL_LOG`, `SEND_SMS`) and battery-optimization exemption | High | High (if Play route) | MDM/enterprise distribution primary (DEP-6); call-log-dependent features auto-disabled on Play builds; prominent-disclosure copy prepared |
| R-2 | **CallScreeningService OEM variance** (role prompt UX, screening skip during concurrent calls, power management) | High | Medium | Tier-2 telephony fallback always active; detect degraded mode & surface in app UI; device matrix gates release |
| R-3 | **Outcome misclassification** (call-waiting, conference, dual-SIM races) | Medium | Medium | Honest-state model: `ambiguous` flag; never guess; first-call-per-SIM precision policy (§16) |
| R-4 | **Corporate network blocks WSS** (proxy/firewall) → real-time degraded | High | Medium | Site survey pre-pilot; fallback = REST polling on laptop (degraded SLO documented); request network exception list |
| R-5 | **SignalR scale-out complexity** (WebSocket affinity, backplane) | Medium | Low (pilot) / Medium (scale) | Azure SignalR Service or Redis backplane; scale milestone gate (TST-5) |
| R-6 | **Neon cold starts / pooling edge cases** (autosuspend, PgBouncer transaction pooling vs prepared statements) | Medium | Medium | Pooling endpoint; `EnableRetryOnFailure`; disable server-side prepared statements for pgBouncer transaction mode as needed; soak + resume tests (DB-9) |
| R-7 | **Background battery/kill trade-off** (aggressive OEM managers vs detection reliability) | High | High | FGS `phoneCall` during sessions only; battery-optimization exemption with rationale; watchdog + BOOT receiver; kill-switch metrics alerting |
| R-8 | **Auto-SMS compliance/cost** | High | Conditional (feature) | §19 budget + consent + caps + kill switch; Path B only |
| R-9 | **PII/privacy perception** ("company sees my personal calls") | High | Medium | Default-off contact matching; masking; consent UX; org-level transparency doc; aggregate-only manager reporting |
| R-10 | **Clock skew on device** corrupts duration/ordering | Low–Med | Medium | Server-authoritative time + clamping (OFF-5) |
| R-11 | **Event storm** (telemarketing bursts) spamming laptops | Medium | Medium | Per-caller cooldown on notifications, ingest rate limits, DND windows |
| R-12 | **SignalR token in query string** risk (realtime auth) | Low | — | 10-min TTL + realtime-scope-only tokens; never API-scope reuse; log-scrubbing for URLs |
| R-13 | **Laptop browser notifications disabled by policy** (enterprise Chrome management) | Medium | Medium | Pre-flight check in web app + IT checklist (DEP-10); in-tab toasts remain functional |
| R-14 | **Mobile data consumption on personal plan** | Low | Medium | Event payloads tiny (NFR-5); Wi-Fi-first upload preference; data usage meter in app |

---

## 28. Open Questions (to resolve before implementation)

| ID | Question | Proposed default | Owner |
|---|---|---|---|
| OQ-1 | Which distribution channel for v1 (MDM-managed vs sideload vs Play)? | MDM primary + sideload runbook | PO/IT |
| OQ-2 | Enable `READ_CALL_LOG` in v1? (missed vs rejected fidelity) | MDM builds yes (P1), Play builds off | PO/Legal |
| OQ-3 | Automatic responses in initial org rollout, or defer to v1.1? | Defer; ship flag-off (Path B scaffold only) | PO/Org |
| OQ-4 | Org SSO (O365/Azure AD) in v1 instead of password auth? | Password + TOTP-MFA; SSO adapter P2 | PO/IT |
| OQ-5 | Confirm retention period (default 90 days proposed) | 90 days pending legal | Org/Legal |
| OQ-6 | Confirm working-hours default template + holiday calendar source | Mon–Fri 09:00–18:00 org-tz; CSV import | Org |
| OQ-7 | Emergency whitelist contents + governance owner | Org IT admin, admin-only edits | Org |
| OQ-8 | Manager role: confirm exclusion from v1 scope | Excluded (aggregate-only P2) | PO |
| OQ-9 | Does org require on-prem/VNET deployment constraints affecting Azure SignalR choice? | Assume cloud | Arch/IT |
| OQ-10 | Laptop client browsers in use (enterprise Chrome policy? Firefox ESR only?) | Chromium + Firefox ESR supported | IT |
| OQ-11 | Confirm app/product brand name (CallBridge vs CallSync repo name) | CallBridge | PO |
| OQ-12 | Are employee personal-phone numbers allowed to be uploaded to the corporate directory (directory contains personal numbers?) | Yes, with directory-entry consent flag | Org/Legal |

---

## 29. Glossary

| Term | Definition |
|---|---|
| Call event | A durable record of one detected incoming call with lifecycle fields (status, timestamps, caller info). |
| Call session | Mobile-side state machine tracking one ring (screening + telephony events fused). |
| CallScreeningService | Android Telecom API (API 26+/29+ role) invoked when a call arrives; reports caller details at ring start; provides no post-call outcome. |
| TelephonyManager | Android API exposing call state (RINGING/OFFHOOK/IDLE); requires READ_PHONE_STATE. |
| CallLog | Android content provider of call history; requires READ_CALL_LOG (Play-restricted). |
| Outbox pattern | Transactional persist-then-publish design guaranteeing notification delivery after commit. |
| Idempotency key | Client-generated unique key ensuring an operation executes at-most-once server-side. |
| Pairing code | Single-use, short-TTL credential binding a phone to an employee. |
| Epoch | Monotonic tenant value bumping access-token validation to force re-auth on revocation events. |
| Neon | Serverless PostgreSQL provider; supports branching, pooled connection endpoint (PgBouncer), PITR. |
| MDM | Mobile Device Management (e.g., Intune) for managed app distribution and policy. |
| DND | Do Not Disturb — employee availability status suppressing toasts. |
| FGS | Foreground Service (Android), typed (e.g., `phoneCall`). |
| DPDP | Digital Personal Data Protection Act, 2023 (India). |
| DLT | Distributed Ledger Technology registration regime for SMS senders (India telecom regulation). |

---

## 30. Document History

| Version | Date | Author | Change |
|---|---|---|---|
| 1.0.0 | 2026-12-19 | Architecture/BA | Initial SRS draft covering all requested sections, validation matrix, gaps, risks, open questions |

---

### Approval

| Role | Name | Status | Date |
|---|---|---|---|
| Product Owner | | Pending | |
| Technical Architect | | Pending | |
| Org/IT Security & Compliance | | Pending | |

**Implementation must not begin until:** OQ-1..OQ-12 are answered, GAP-1/GAP-2/GAP-10 have owners, and this document is approved per the sign-off table.

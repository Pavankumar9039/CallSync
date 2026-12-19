# CallBridge

Real-time incoming-call awareness for office laptops. Employees store personal phones in lockers during working hours; CallBridge detects incoming calls on the Android phone, uploads caller metadata to the ASP.NET Core backend, and pushes live notifications (toasts + browser notifications) to the employee's React laptop client.

> Note: repository directory was bootstrapped as `CallSync` (GAP-16 in Documentation/Requirements.md §26); rename to `callbridge` before publishing.

## Stack

| Layer | Tech |
|---|---|
| Mobile | Kotlin (Android 10+ / API 29+), SignalR client |
| Frontend | React 19 + TypeScript + Vite 8 |
| Backend | .NET 10 (LTS) — ASP.NET Core Web API + SignalR |
| Database | Neon PostgreSQL + EF Core 10 (Npgsql) |

## Monorepo layout

```
backend/        .NET solution — Clean Architecture (Domain, Application, Infrastructure, Api, Workers) + unit/integration tests
frontend/       React/TS/Vite laptop client + vitest units + Playwright e2e
mobile/         Android Gradle project (Kotlin) — phone client
database/       SQL migration exports + seeds (reviewed separately from code)
Documentation/  SRS (Requirements.md), architecture docs, ADRs, runbooks
scripts/        dev helpers, env templates
.github/        path-scoped CI workflows (backend / frontend / mobile)
```

## Prerequisites

- .NET SDK 10.x
- Node.js 22+ (24 recommended)
- JDK 17 + Android SDK 35 (for mobile)
- Neon account (serverless PostgreSQL)

## Local run

| App | Command | URL |
|---|---|---|
| Backend | `dotnet run --project backend/src/CallBridge.Api` | http://localhost:5000 (SwiftOpenAPI: `/openapi/v1.json`) |
| Frontend | `cd frontend && npm run dev` | http://localhost:5173 (proxies `/api`, `/hubs`, `/health` → :5000) |
| Mobile | `cd mobile && ./gradlew :app:installDebug` (or open in Android Studio) | points to `http://10.0.2.2:5000` (emulator) / LAN IP (device) |

One-shot: `./scripts/dev.sh` (backend + frontend).

### Database setup

1. Create a Neon project; copy the **pooled** connection string.
2. Backend secrets: `cd backend/src/CallBridge.Api && dotnet user-secrets set "ConnectionStrings:CallBridgeDb" "<neon-pooled-conn>"`.
3. Schema: migrations are generated with EF (`dotnet ef` is installed globally) and exported as reviewable SQL to `database/migrations/` before `dotnet ef database update`. See `database/README.md`.

## Tests

| Scope | Command |
|---|---|
| Backend unit + integration | `dotnet test backend/CallBridge.slnx` |
| Frontend unit (vitest) | `cd frontend && npm test` |
| Frontend e2e (Playwright) | `cd frontend && npm run e2e` |
| Mobile build | `cd mobile && ./gradlew :app:assembleDebug` |

## Documentation

- [Documentation/Requirements.md](Documentation/Requirements.md) — SRS v1.0.0 (requirements, Android capability validation matrix, gaps, risks, open questions)
- [Documentation/adr/](Documentation/adr/) — architecture decision records
- [Documentation/runbook/local-dev.md](Documentation/runbook/local-dev.md) — full local bring-up guide

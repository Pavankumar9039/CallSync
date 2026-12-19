# ADR-0001 — Monorepo for Android, React and ASP.NET Core

- Status: Accepted
- Date: 2026-12-19
- Context: Single product, 3 apps, one team (SRS §1). Cross-cutting contract drift (SignalR payload shapes, API status enums) is the main operational risk.

## Decision

One repository, path-scoped slices: `backend/`, `frontend/`, `mobile/`, `database/`, `Documentation/`. Per-app toolchains isolated (each app builds/runs independently: `dotnet run`, `npm run dev`, `gradlew`). CI jobs trigger only on their slice paths.

Alternatives: three repos (contract drift, no atomic SignalR-payload changes); single-app-per-repo with shared contracts package (over-engineering at current scale).

Consequences: atomic cross-app change sets; single PR review surface; monorepo tooling (CI caching) needed; release versioning tracked per app, not repo-wide.

Related: SRS §26 GAP-16 (repo naming).

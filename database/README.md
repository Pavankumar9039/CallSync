# Neon-backed SQL artifacts

`schema/` — reviewed canonical DDL (`schema/001_create_tables.sql`, `schema/002_sample_data.sql`, ERD + decision notes in `schema/README.md`). Proven on PostgreSQL 18 scratch cluster; apply to a Neon **dev** branch first, then migrate upward.

## Branch mapping (Neon)

| Neon branch | Use | Config |
|---|---|---|
| `main` | production | prod secrets only |
| `staging` | QA/CI | staging secrets |
| `dev-*` | feature work | per-developer (ephemeral, budgeted) |

## Migration workflow

1. Model changes go to `backend/src/CallBridge.Infrastructure/Persistence` (EF code-first).
2. Create the migration: from `backend/src/CallBridge.Infrastructure`,
   `dotnet ef migrations add <Name> --startup-project ../CallBridge.Api` (connection string is read from design-time factory / `CALLBRIDGE_DB`).
3. Export reviewable SQL: `dotnet ef migrations script --idempotent -o ../../database/migrations/<ordinal>_<name>.sql`.
4. Apply: `dotnet ef database update --startup-project ../CallBridge.Api`.
   (Production applies the exported SQL through the deploy pipeline — never auto-migrate.)
5. This folder is DBA/peer-reviewed; migrations are forward-only (expand/contract) per SRS DEP-3.

## Seeds (`seeds/`)

Org defaults, working-hours templates, holiday calendar fixtures. Keep idempotent (upsert by stable key). Placeholder until first schema lands.

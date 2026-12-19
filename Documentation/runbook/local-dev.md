# Local development — bring-up guide

Ports are fixed: backend `5000` (HTTP), frontend `5173`.

## 1. Prerequisites
- .NET 10 SDK, Node 22+, (Android: JDK 17 + SDK 35 — optional during scaffold)
- Neon account

## 2. Backend
```bash
cd backend/src/CallBridge.Api
dotnet user-secrets set "ConnectionStrings:CallBridgeDb" "<neon-pooled-conn>"
dotnet ef migrations add Init_Users_Devices_Calls --startup-project . --output-dir ../CallBridge.Infrastructure/Migrations
dotnet ef migrations script --idempotent -o ../../database/migrations/001_init.sql
dotnet ef database update
dotnet run
```
Verify: `curl http://localhost:5000/health/live` → 200; `/health/ready` reports database up/down honestly (503 when down).

## 3. Frontend
```bash
cd frontend
npm install
npm run dev
```
Vite proxies `/api`, `/hubs` (WebSocket) and `/health` to :5000. Open http://localhost:5173 — "Backend health: up" confirms the proxy path.

## 4. Mobile
Emulator: API base resolves to `http://10.0.2.2:5000` (BuildConfig, debug). Physical device: set LAN IP of dev machine and enable cleartext only in debug (future release build work, see SRS SEC-10).

## 5. Both at once
```bash
./scripts/dev.sh
```

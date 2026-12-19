#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

(cd backend && dotnet run --project src/CallBridge.Api) &
(cd frontend && npm run dev) &

wait

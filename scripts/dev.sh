#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
npm run backend:run &
backend_pid=$!
npm run frontend:serve &
frontend_pid=$!

trap 'kill "$backend_pid" "$frontend_pid" 2>/dev/null || true' EXIT
wait

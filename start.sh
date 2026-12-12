#!/usr/bin/env bash
# Starts both the Shatayu backend (Spring Boot) and frontend (Vite) together.
# Logs go to logs/backend.log and logs/frontend.log. Ctrl+C stops both.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$ROOT_DIR/shatayu-backend"
FRONTEND_DIR="$ROOT_DIR/shatayu-frontend"
LOG_DIR="$ROOT_DIR/logs"

mkdir -p "$LOG_DIR"

pids=()

cleanup() {
  echo ""
  echo "Stopping backend and frontend..."
  for pid in "${pids[@]}"; do
    kill "$pid" 2>/dev/null || true
  done
  wait 2>/dev/null || true
}
trap cleanup EXIT INT TERM

echo "Starting backend (Spring Boot) on http://localhost:54321 ..."
(cd "$BACKEND_DIR" && ./mvnw spring-boot:run) > "$LOG_DIR/backend.log" 2>&1 &
pids+=("$!")

echo "Starting frontend (Vite) on http://localhost:5173 ..."
(cd "$FRONTEND_DIR" && npm run dev) > "$LOG_DIR/frontend.log" 2>&1 &
pids+=("$!")

echo ""
echo "Backend log:  $LOG_DIR/backend.log"
echo "Frontend log: $LOG_DIR/frontend.log"
echo "Press Ctrl+C to stop both."

wait

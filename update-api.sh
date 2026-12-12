#!/usr/bin/env bash
# Regenerates shatayu-frontend/src/api/api.ts from the backend's live OpenAPI spec.
#
# Why this exists: the backend only needs to be RUNNING to serve /v3/api-docs
# (springdoc-openapi-starter-webmvc-ui). Running `mvn clean install` was overkill —
# it just rebuilt/tested/packaged the whole app in order to trigger the
# springdoc-openapi-maven-plugin, which hits that same live endpoint and writes
# the spec to ~/Desktop, which then had to be copied by hand.
#
# This script fetches /v3/api-docs directly into shatayu-frontend/openapi.json and
# runs `npm run sta`, which already writes straight into src/api/ (no manual copy).
# If the backend isn't already up, it's started just for this and stopped after.

set -euo pipefail
set -m # background jobs get their own process group, so we can clean up fully

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$ROOT_DIR/shatayu-backend"
FRONTEND_DIR="$ROOT_DIR/shatayu-frontend"
LOG_DIR="$ROOT_DIR/logs"
API_DOCS_URL="http://localhost:54321/v3/api-docs"

mkdir -p "$LOG_DIR"

started_backend=false
backend_pid=""

is_backend_up() {
  curl -sf -o /dev/null "$API_DOCS_URL"
}

cleanup() {
  if [ "$started_backend" = true ] && [ -n "$backend_pid" ]; then
    echo "Stopping backend we started (pid $backend_pid)..."
    kill -TERM -- "-$backend_pid" 2>/dev/null || true
    wait "$backend_pid" 2>/dev/null || true
  fi
}
trap cleanup EXIT

if is_backend_up; then
  echo "Backend already running at localhost:54321 — using it as-is."
else
  echo "Backend not running. Starting it temporarily (./mvnw spring-boot:run)..."
  (cd "$BACKEND_DIR" && exec ./mvnw -q spring-boot:run) > "$LOG_DIR/backend.log" 2>&1 &
  backend_pid=$!
  started_backend=true

  echo "Waiting for backend to become ready (this can take ~30-60s)..."
  ready=false
  for _ in $(seq 1 60); do
    if is_backend_up; then
      ready=true
      break
    fi
    if ! kill -0 "$backend_pid" 2>/dev/null; then
      echo "Backend process exited unexpectedly. Check $LOG_DIR/backend.log" >&2
      exit 1
    fi
    sleep 2
  done

  if [ "$ready" != true ]; then
    echo "Backend did not become ready in time. Check $LOG_DIR/backend.log" >&2
    exit 1
  fi
  echo "Backend is up."
fi

echo "Fetching OpenAPI spec from $API_DOCS_URL ..."
curl -sf "$API_DOCS_URL" -o "$FRONTEND_DIR/openapi.json"

echo "Regenerating API client (npm run sta)..."
(cd "$FRONTEND_DIR" && npm run sta)

echo "Done — shatayu-frontend/src/api/api.ts is up to date."

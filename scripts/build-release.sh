#!/usr/bin/env bash
# Assembles everything the desktop app needs into shatayu-desktop/resources:
#   1. Builds the Vue frontend and copies it into the backend's static resources,
#      so the single Spring Boot jar serves both the UI and the API on one port.
#   2. Packages the backend jar.
#   3. Copies the jar into shatayu-desktop/resources/app.jar for electron-builder.
#
# This script never touches MySQL or any existing database - it only builds
# application artifacts.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FRONTEND_DIR="$ROOT_DIR/shatayu-frontend"
BACKEND_DIR="$ROOT_DIR/shatayu-backend"
DESKTOP_DIR="$ROOT_DIR/shatayu-desktop"
STATIC_DIR="$BACKEND_DIR/src/main/resources/static"

echo "==> Building frontend (npm run build)..."
(cd "$FRONTEND_DIR" && npm run build)

echo "==> Copying frontend build into backend static resources..."
rm -rf "$STATIC_DIR"
mkdir -p "$STATIC_DIR"
cp -R "$FRONTEND_DIR/dist/." "$STATIC_DIR/"

echo "==> Packaging backend (./mvnw clean package -DskipTests)..."
(cd "$BACKEND_DIR" && ./mvnw -q clean package -DskipTests)

JAR_PATH="$(find "$BACKEND_DIR/target" -maxdepth 1 -name "*.jar" ! -name "*.original" | head -n1)"
if [ -z "$JAR_PATH" ]; then
  echo "Could not find built jar in $BACKEND_DIR/target" >&2
  exit 1
fi

echo "==> Copying $JAR_PATH into shatayu-desktop/resources/app.jar..."
mkdir -p "$DESKTOP_DIR/resources"
cp "$JAR_PATH" "$DESKTOP_DIR/resources/app.jar"

echo ""
echo "Done. Next: run a JRE fetch script (scripts/fetch-jre.sh) once per platform,"
echo "then from shatayu-desktop/: npm run dist:mac  (or dist:win on/for Windows)."

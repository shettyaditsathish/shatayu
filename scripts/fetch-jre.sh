#!/usr/bin/env bash
# Downloads a minimal Eclipse Temurin JRE (matching the backend's Java 17) and
# unpacks it into shatayu-desktop/resources/jre-<target>, where electron-builder
# picks it up as bundled runtime. Run once per target platform you intend to
# produce an installer for.
#
# Usage: scripts/fetch-jre.sh <mac-arm64|mac-x64|win-x64|win-x86>
#
# NOTE: win-x64 and win-x86 both land in resources/jre-win (same slot
# electron-builder reads for every Windows arch), so fetching one
# overwrites the other. Re-run this for whichever arch you're about to
# `electron-builder --win` next.

set -euo pipefail

TARGET="${1:-}"
if [ -z "$TARGET" ]; then
  echo "Usage: $0 <mac-arm64|mac-x64|win-x64|win-x86>" >&2
  exit 1
fi

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DESKTOP_DIR="$ROOT_DIR/shatayu-desktop"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "$WORK_DIR"' EXIT

case "$TARGET" in
  mac-arm64) OS=mac; ARCH=aarch64; DEST="$DESKTOP_DIR/resources/jre-mac"; EXT=tar.gz ;;
  mac-x64)   OS=mac; ARCH=x64;     DEST="$DESKTOP_DIR/resources/jre-mac"; EXT=tar.gz ;;
  win-x64)   OS=windows; ARCH=x64; DEST="$DESKTOP_DIR/resources/jre-win"; EXT=zip ;;
  win-x86)   OS=windows; ARCH=x86; DEST="$DESKTOP_DIR/resources/jre-win"; EXT=zip ;;
  *) echo "Unknown target: $TARGET" >&2; exit 1 ;;
esac

URL="https://api.adoptium.net/v3/binary/latest/17/ga/${OS}/${ARCH}/jre/hotspot/normal/eclipse"
echo "==> Fetching Temurin 17 JRE for ${OS}/${ARCH}..."
curl -fL "$URL" -o "$WORK_DIR/jre.$EXT"

rm -rf "$DEST"
mkdir -p "$DEST"

if [ "$EXT" = "tar.gz" ]; then
  tar -xzf "$WORK_DIR/jre.$EXT" -C "$WORK_DIR"
else
  unzip -q "$WORK_DIR/jre.$EXT" -d "$WORK_DIR"
fi

# The archive contains a single top-level jdk/jre folder (e.g. jdk-17.0.x+y-jre);
# flatten it so $DEST/bin/java exists directly.
EXTRACTED_DIR="$(find "$WORK_DIR" -maxdepth 1 -mindepth 1 -type d | head -n1)"
if [ "$OS" = "mac" ]; then
  # Mac Temurin archives nest Contents/Home.
  cp -R "$EXTRACTED_DIR/Contents/Home/." "$DEST/"
else
  cp -R "$EXTRACTED_DIR/." "$DEST/"
fi

echo "Done. JRE installed at: $DEST"
